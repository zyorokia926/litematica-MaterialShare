package dev.materialshare.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.materialshare.common.Project;
import dev.materialshare.common.Report;
import dev.materialshare.common.Translator;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * A progress board per project in a Discord channel, through a webhook the server's owner sets: one message per project,
 * edited in place when the project changed (at most once per {@code minSeconds}), and one message when a project is
 * finished. Nothing is sent while the webhook is empty. The requests run in the background; their answers are applied
 * on the server thread.
 */
public final class DiscordBoard {
    private final HttpClient http;
    /** project name to the id of its board message (kept in the saved extras). */
    private final Map<String, String> messageIds;
    private final Set<String> announced;
    private final Map<String, String> lastText = new HashMap<>();
    private final Map<String, Long> lastSent = new HashMap<>();
    private final Set<String> busy = new HashSet<>();

    DiscordBoard(HttpClient http, Map<String, String> messageIds, Set<String> announced) {
        this.http = http;
        this.messageIds = messageIds;
        this.announced = announced;
    }

    static DiscordBoard create(Map<String, String> messageIds, Set<String> announced) {
        return new DiscordBoard(HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10)).build(), messageIds, announced);
    }

    /** The text of a project's board. */
    static String text(Project project, Function<UUID, String> playerName, Function<String, String> itemName, Translator tr) {
        String head = "**" + project.name().replace("*", "\\*") + "**\n";
        return head + Report.format(project, playerName, itemName, tr, Report.Style.DISCORD, false, LocalDate.now());
    }

    /**
     * Sends what changed. {@code apply} runs the answers on the server thread; {@code saved} is called when the ids
     * changed (to mark the saved data dirty).
     */
    void update(String webhook, int minSeconds, Iterable<Project> projects, Function<UUID, String> playerName,
            Function<String, String> itemName, Translator tr, long now, java.util.concurrent.Executor apply, Runnable saved) {
        if (webhook == null || webhook.isEmpty()) {
            return;
        }
        for (Project p : projects) {
            String name = p.name();
            if (p.archived() || busy.contains(name)) {
                continue;
            }
            if (p.isComplete() && !p.items().isEmpty() && !announced.contains(name)) {
                announced.add(name);
                saved.run();
                post(webhook, "🎉 " + tr.tr("litematica_materialshare.discord.finished", name));
            }
            String text = text(p, playerName, itemName, tr);
            Long last = lastSent.get(name);
            if (text.equals(lastText.get(name)) || (last != null && now - last < minSeconds * 1000L)) {
                continue;
            }
            lastText.put(name, text);
            lastSent.put(name, now);
            busy.add(name);
            String id = messageIds.get(name);
            CompletableFuture<HttpResponse<String>> sent = id == null ? post(webhook + (webhook.contains("?") ? "&" : "?") + "wait=true", text)
                    : send("PATCH", webhook + "/messages/" + id, text);
            sent.whenCompleteAsync((answer, error) -> {
                busy.remove(name);
                if (error != null) {
                    System.err.println("[Litematica MaterialShare] Discord board not sent: " + error);
                }
                if (error != null || answer == null) {
                    lastText.remove(name); // try again later
                    return;
                }
                if (id != null && answer.statusCode() == 404) {
                    messageIds.remove(name); // the message was deleted: post a new one next time
                    lastText.remove(name);
                    lastSent.remove(name);
                    saved.run();
                } else if (id == null && answer.statusCode() / 100 == 2) {
                    String newId = idOf(answer.body());
                    if (newId != null) {
                        messageIds.put(name, newId);
                        saved.run();
                    }
                } else if (answer.statusCode() / 100 != 2) {
                    lastText.remove(name);
                }
            }, apply);
        }
    }

    static String idOf(String body) {
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            return o.has("id") ? o.get("id").getAsString().replaceAll("[^0-9]", "") : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private CompletableFuture<HttpResponse<String>> post(String url, String text) {
        return send("POST", url, text);
    }

    private CompletableFuture<HttpResponse<String>> send(String method, String url, String text) {
        JsonObject body = new JsonObject();
        body.addProperty("content", text);
        JsonObject mentions = new JsonObject();
        mentions.add("parse", new com.google.gson.JsonArray()); // never ping anybody
        body.add("allowed_mentions", mentions);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body.toString())).build();
            return http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
