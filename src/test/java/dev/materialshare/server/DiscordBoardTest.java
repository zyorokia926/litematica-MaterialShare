package dev.materialshare.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import dev.materialshare.common.Project;
import dev.materialshare.common.Translator;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** The Discord board against a fake webhook on this computer (nothing leaves it). */
class DiscordBoardTest {
    private static final Translator TR = (key, args) -> key;

    @Test
    void postsOnceThenEditsTheSameMessageAndAnnouncesTheEnd() throws Exception {
        List<String> calls = new ArrayList<>();
        HttpServer fake = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fake.createContext("/hook", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            synchronized (calls) {
                calls.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " + body);
            }
            byte[] answer = "{\"id\":\"1234567890\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        fake.start();
        try {
            String hook = "http://127.0.0.1:" + fake.getAddress().getPort() + "/hook";
            Map<String, String> ids = new HashMap<>();
            Set<String> announced = new HashSet<>();
            DiscordBoard board = DiscordBoard.create(ids, announced);
            Project p = new Project("castle");
            p.merge(Map.of("minecraft:stone", 10));
            UUID bob = UUID.randomUUID();
            p.setClaim(bob, "minecraft:stone", true);

            run(board, hook, p, 0, ids, 1);
            assertEquals("1234567890", ids.get("castle"), "the id of the posted board is kept");
            assertTrue(calls.get(0).startsWith("POST /hook?wait=true "), calls.get(0));
            assertTrue(calls.get(0).contains("\"allowed_mentions\":{\"parse\":[]}"), "nobody is pinged");

            run(board, hook, p, 1_000, ids, 0); // nothing changed
            p.setCollected(bob, "minecraft:stone", 4);
            run(board, hook, p, 2_000, ids, 0); // changed, but too soon after the last edit
            run(board, hook, p, 70_000, ids, 1);
            assertTrue(calls.get(1).startsWith("PATCH /hook/messages/1234567890 "), calls.get(1));

            p.setCollected(bob, "minecraft:stone", 10);
            run(board, hook, p, 140_000, ids, 1); // the edit (and the finished note, which needs no answer)
            assertTrue(announced.contains("castle"));
            for (int i = 0; i < 40 && calls.size() < 4; i++) {
                Thread.sleep(50);
            }
            assertTrue(calls.stream().anyMatch(c -> c.startsWith("POST /hook ") && c.contains("discord.finished")), calls.toString());
            run(board, hook, p, 210_000, ids, 0); // finished once only, board unchanged
        } finally {
            fake.stop(0);
        }
    }

    private static void run(DiscordBoard board, String hook, Project p, long now, Map<String, String> ids, int expected)
            throws InterruptedException {
        CountDownLatch done = new CountDownLatch(expected);
        board.update(hook, 60, List.of(p), id -> "Bob", item -> item, TR, now, command -> {
            try {
                command.run();
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
            done.countDown();
        }, () -> { });
        if (expected > 0) {
            assertTrue(done.await(10, TimeUnit.SECONDS), "the fake webhook answered");
        }
        Thread.sleep(expected == 0 ? 50 : 100);
    }
}
