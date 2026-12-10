package dev.materialshare.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.materialshare.common.WebReport;
import dev.materialshare.common.WebTokens;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The read-only progress page for browsers ({@code web} in the server settings, off by default). It uses the small HTTP
 * server that comes with Java (no extra library) and loads nothing from other sites. Every player has a private link
 * ({@link WebTokens}); the key travels in the part of the address after {@code #}, which the browser does not send, and
 * the page sends it back in a header. The game data is read on the server thread.
 */
public final class WebServer {
    private static final Logger LOG = LoggerFactory.getLogger("MaterialShare web");
    private static final String RES = "/assets/litematica_materialshare/web/";
    private static final String HEADER = "X-MS-Token";
    /** Requests per address per second; a wrong key counts as five. */
    private static final int PER_SECOND = 5;
    private static final int WRONG_KEY_COST = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static HttpServer http;
    private static ExecutorService pool;
    private static MinecraftServer game;
    private static WebTokens tokens = new WebTokens();
    private static Path tokenFile;
    private static final Map<InetAddress, long[]> HITS = new HashMap<>();

    private WebServer() {
    }

    public static void register() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(WebServer::start);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> stop());
    }

    public static boolean running() {
        return http != null;
    }

    static synchronized void start(MinecraftServer server) {
        stop();
        game = server;
        tokenFile = server.getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve("data").resolve("materialshare_web.json");
        try {
            tokens = Files.isRegularFile(tokenFile)
                    ? WebTokens.fromJson(Files.readString(tokenFile, StandardCharsets.UTF_8)) : new WebTokens();
        } catch (IOException e) {
            tokens = new WebTokens();
        }
        ServerConfig config = ServerConfig.get();
        if (!config.webEnabled()) {
            return;
        }
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress(InetAddress.getByName(config.webBind()), config.webPort()), 16);
            pool = Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "MaterialShare web");
                t.setDaemon(true);
                return t;
            });
            s.setExecutor(pool);
            s.createContext("/", WebServer::handle);
            s.start();
            http = s;
            LOG.info("The progress page is on at http://{}:{}/ (read only; each player gets a private link with /materialshare web)",
                    config.webBind(), config.webPort());
        } catch (IOException | RuntimeException e) {
            LOG.warn("The progress page could not start on {}:{}: {}", config.webBind(), config.webPort(), e.toString());
            stop();
        }
    }

    static synchronized void stop() {
        if (http != null) {
            http.stop(0);
            http = null;
        }
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
        synchronized (HITS) {
            HITS.clear();
        }
    }

    /** The key of the player's link (a new one with {@code reset}); empty when no more keys can be made. */
    public static Optional<String> tokenFor(UUID player, boolean reset) {
        Optional<String> t = reset ? Optional.of(tokens.reset(player, RANDOM)) : tokens.tokenFor(player, RANDOM);
        save();
        return t;
    }

    private static void save() {
        if (tokenFile == null) {
            return;
        }
        try {
            Files.createDirectories(tokenFile.getParent());
            Files.writeString(tokenFile, tokens.toJson(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Could not save the web page keys: {}", e.toString());
        }
    }

    private static void handle(HttpExchange ex) throws IOException {
        try (ex) {
            if (!"GET".equals(ex.getRequestMethod())) {
                reply(ex, 405, "text/plain", "GET only");
                return;
            }
            InetAddress from = ex.getRemoteAddress().getAddress();
            if (!allow(from, 1)) {
                reply(ex, 429, "text/plain", "Too many requests");
                return;
            }
            String path = ex.getRequestURI().getPath();
            switch (path) {
                case "/", "/index.html" -> resource(ex, "index.html", "text/html; charset=utf-8");
                case "/app.js" -> resource(ex, "app.js", "text/javascript; charset=utf-8");
                case "/app.css" -> resource(ex, "app.css", "text/css; charset=utf-8");
                case "/api/data" -> data(ex, from);
                default -> reply(ex, 404, "text/plain", "Not found");
            }
        } catch (RuntimeException e) {
            LOG.debug("web request failed", e);
        }
    }

    private static void data(HttpExchange ex, InetAddress from) throws IOException {
        String key = ex.getRequestHeaders().getFirst(HEADER);
        Optional<UUID> who = tokens.find(key);
        if (who.isEmpty()) {
            allow(from, WRONG_KEY_COST);
            reply(ex, 401, "application/json", "{\"error\":\"key\"}");
            return;
        }
        MinecraftServer server = game;
        if (server == null) {
            reply(ex, 503, "application/json", "{\"error\":\"stopped\"}");
            return;
        }
        UUID viewer = who.get();
        String json;
        try {
            // supplyAsync on the server (an Executor) is what server.submit does; submit(Supplier) is missing before 1.17
            json = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                String name = state.names().getOrDefault(viewer, "");
                boolean admin = dev.materialshare.McCompat.isOperator(server, viewer, name);
                return WebReport.json(state.registry().all(), viewer, admin, state.names(),
                        dev.materialshare.McCompat::itemName, System.currentTimeMillis(), ServerNet::etaOf);
            }, server).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            if (!(e instanceof java.util.concurrent.TimeoutException)) {
                LOG.warn("the report could not be made", e);
            }
            reply(ex, 503, "application/json", "{\"error\":\"busy\"}");
            return;
        }
        reply(ex, 200, "application/json; charset=utf-8", json);
    }

    /** True while the address stays under the limit; {@code cost} is added to its count of this second. */
    static boolean allow(InetAddress from, int cost) {
        long second = System.currentTimeMillis() / 1000;
        synchronized (HITS) {
            if (HITS.size() > 1000) {
                HITS.values().removeIf(h -> h[0] < second - 60);
            }
            long[] h = HITS.computeIfAbsent(from, k -> new long[2]);
            if (h[0] != second) {
                // carry over what was above the limit, so wrong keys keep an address waiting for a while
                long over = Math.max(0, h[1] - PER_SECOND);
                h[1] = Math.max(0, over - PER_SECOND * (second - h[0]));
                h[0] = second;
            }
            h[1] += cost;
            return h[1] <= PER_SECOND;
        }
    }

    private static void resource(HttpExchange ex, String name, String type) throws IOException {
        try (InputStream in = WebServer.class.getResourceAsStream(RES + name)) {
            if (in == null) {
                reply(ex, 404, "text/plain", "Not found");
                return;
            }
            reply(ex, 200, type, in.readAllBytes());
        }
    }

    private static void reply(HttpExchange ex, int code, String type, String body) throws IOException {
        reply(ex, code, type, body.getBytes(StandardCharsets.UTF_8));
    }

    private static void reply(HttpExchange ex, int code, String type, byte[] body) throws IOException {
        var h = ex.getResponseHeaders();
        h.set("Content-Type", type);
        h.set("Cache-Control", "no-store");
        h.set("X-Content-Type-Options", "nosniff");
        h.set("Referrer-Policy", "no-referrer");
        h.set("X-Frame-Options", "DENY");
        h.set("Content-Security-Policy", "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self';"
                + " img-src 'self' data:; base-uri 'none'; form-action 'none'; frame-ancestors 'none'");
        ex.sendResponseHeaders(code, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }
}
