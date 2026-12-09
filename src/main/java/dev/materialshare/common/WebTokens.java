package dev.materialshare.common;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The private keys of the web page: one per player, made by {@code /materialshare web} and kept until the player makes a
 * new one ({@code /materialshare web reset}), which stops the old link from working. A key is 32 random characters
 * (URL-safe); whoever has the link sees what that player may see, so it is never written to the logs.
 */
public final class WebTokens {
    public static final int MAX_PLAYERS = 5000;
    private static final int BYTES = 24;
    private static final java.util.regex.Pattern FORMAT = java.util.regex.Pattern.compile("[A-Za-z0-9_-]{32}");

    private final Map<UUID, String> tokens = new LinkedHashMap<>();

    public static boolean isWellFormed(String token) {
        return token != null && FORMAT.matcher(token).matches();
    }

    /** The key of the player (made when there is none yet). Empty when the list is full. */
    public synchronized Optional<String> tokenFor(UUID player, SecureRandom random) {
        String t = tokens.get(player);
        if (t != null) {
            return Optional.of(t);
        }
        if (tokens.size() >= MAX_PLAYERS) {
            return Optional.empty();
        }
        t = fresh(random);
        tokens.put(player, t);
        return Optional.of(t);
    }

    /** Makes a new key for the player; the old link stops working. */
    public synchronized String reset(UUID player, SecureRandom random) {
        tokens.remove(player);
        String t = fresh(random);
        tokens.put(player, t);
        return t;
    }

    /** Whose key this is. Compares every key in constant time, so the answer time does not tell how close a guess was. */
    public synchronized Optional<UUID> find(String token) {
        if (!isWellFormed(token)) {
            return Optional.empty();
        }
        byte[] wanted = token.getBytes(StandardCharsets.US_ASCII);
        UUID found = null;
        for (Map.Entry<UUID, String> e : tokens.entrySet()) {
            if (MessageDigest.isEqual(wanted, e.getValue().getBytes(StandardCharsets.US_ASCII))) {
                found = e.getKey();
            }
        }
        return Optional.ofNullable(found);
    }

    public synchronized int size() {
        return tokens.size();
    }

    private String fresh(SecureRandom random) {
        while (true) {
            byte[] b = new byte[BYTES];
            random.nextBytes(b);
            String t = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
            if (!tokens.containsValue(t)) {
                return t;
            }
        }
    }

    public synchronized String toJson() {
        JsonObject o = new JsonObject();
        tokens.forEach((id, t) -> o.addProperty(id.toString(), t));
        return o.toString();
    }

    /** Reads the saved keys; anything broken is left out. */
    public static WebTokens fromJson(String json) {
        WebTokens w = new WebTokens();
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            for (String key : o.keySet()) {
                if (w.tokens.size() >= MAX_PLAYERS) {
                    break;
                }
                try {
                    String t = o.get(key).getAsString();
                    if (isWellFormed(t) && !w.tokens.containsValue(t)) {
                        w.tokens.put(UUID.fromString(key), t);
                    }
                } catch (RuntimeException ignored) {
                    // a broken line: skip it
                }
            }
        } catch (RuntimeException broken) {
            return new WebTokens();
        }
        return w;
    }
}
