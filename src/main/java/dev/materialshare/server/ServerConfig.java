package dev.materialshare.server;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * The server's settings, read from {@code config/litematica_materialshare_server.json} (written with the defaults the
 * first time). A missing or broken file means the defaults: everybody may do everything.
 */
public final class ServerConfig {
    /** The web page (progress in a browser) is off unless the owner of the server turns it on. */
    public static final int DEFAULT_WEB_PORT = 8790;
    public static final String DEFAULT_WEB_BIND = "127.0.0.1";

    private final int maxProjects;
    private final boolean webEnabled;
    private final int webPort;
    private final String webBind;

    ServerConfig(int maxProjects) {
        this(maxProjects, false, DEFAULT_WEB_PORT, DEFAULT_WEB_BIND);
    }

    ServerConfig(int maxProjects, boolean webEnabled, int webPort, String webBind) {
        this.maxProjects = maxProjects;
        this.webEnabled = webEnabled;
        this.webPort = webPort;
        this.webBind = webBind;
    }

    public static ServerConfig defaults() {
        return new ServerConfig(dev.materialshare.common.ProjectRegistry.MAX_PROJECTS);
    }

    public int maxProjects() {
        return maxProjects;
    }

    public boolean webEnabled() {
        return webEnabled;
    }

    public int webPort() {
        return webPort;
    }

    /** The address the web page listens on: 127.0.0.1 = only this computer, 0.0.0.0 = every network card. */
    public String webBind() {
        return webBind;
    }

    /** Only plain IPv4/IPv6 addresses or "localhost" (no names to look up). */
    static boolean isValidBind(String s) {
        return s != null && s.length() <= 45 && (s.equals("localhost") || s.matches("[0-9.]{7,15}") || s.matches("[0-9a-fA-F:]{2,45}"));
    }

    /** Reads the settings from JSON text; anything missing or out of range falls back to the default. */
    public static ServerConfig parse(String json) {
        ServerConfig d = defaults();
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            int max = clamp(intOf(o, "maxProjects", d.maxProjects), 1, dev.materialshare.common.ProjectRegistry.MAX_PROJECTS);
            boolean web = d.webEnabled;
            int port = d.webPort;
            String bind = d.webBind;
            if (o.has("web") && o.get("web").isJsonObject()) {
                JsonObject w = o.getAsJsonObject("web");
                web = boolOf(w, "enabled", d.webEnabled);
                port = clamp(intOf(w, "port", d.webPort), 1024, 65535);
                String b = stringOf(w, "bind", d.webBind);
                bind = isValidBind(b) ? b : d.webBind;
            }
            return new ServerConfig(max, web, port, bind);
        } catch (RuntimeException broken) {
            return d;
        }
    }

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("_help", "maxProjects: how many schematics can be shared on this server at once (1-"
                + dev.materialshare.common.ProjectRegistry.MAX_PROJECTS + ").");
        o.addProperty("maxProjects", maxProjects);
        JsonObject w = new JsonObject();
        w.addProperty("_help", "A read-only progress page for browsers (phones too). enabled: true to turn it on. port: 1024-65535."
                + " bind: 127.0.0.1 = only this computer; 0.0.0.0 = other devices on the network too. Each player gets a"
                + " private link with /materialshare web in the game. There is no HTTPS: to open it to the internet, put a"
                + " reverse proxy with HTTPS in front of it.");
        w.addProperty("enabled", webEnabled);
        w.addProperty("port", webPort);
        w.addProperty("bind", webBind);
        o.add("web", w);
        return new GsonBuilder().setPrettyPrinting().create().toJson(o);
    }

    private static int intOf(JsonObject o, String key, int fallback) {
        try {
            return o.has(key) ? o.get(key).getAsInt() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static boolean boolOf(JsonObject o, String key, boolean fallback) {
        try {
            return o.has(key) ? o.get(key).getAsBoolean() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String stringOf(JsonObject o, String key, String fallback) {
        try {
            return o.has(key) ? o.get(key).getAsString().trim() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static ServerConfig current = defaults();

    public static ServerConfig get() {
        return current;
    }

    /** Loads the file (creating it with the defaults when it is not there). */
    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("litematica_materialshare_server.json");
        try {
            if (Files.isRegularFile(file)) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                current = parse(text);
                if (!text.contains("\"web\"")) {
                    // A file from before the web page: add the (switched off) web settings so they can be found.
                    Files.writeString(file, current.toJson(), StandardCharsets.UTF_8);
                }
            } else {
                current = defaults();
                Files.createDirectories(file.getParent());
                Files.writeString(file, current.toJson(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            current = defaults();
        }
    }
}
