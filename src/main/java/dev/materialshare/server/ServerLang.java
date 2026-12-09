package dev.materialshare.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.materialshare.common.Translator;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The mod's own texts on the server (for the Discord board), read from the language files inside the jar. */
final class ServerLang {
    private static final Map<String, Map<String, String>> LOADED = new HashMap<>();

    private ServerLang() {
    }

    static Translator of(String language) {
        Map<String, String> texts = LOADED.computeIfAbsent(language, ServerLang::load);
        Map<String, String> english = LOADED.computeIfAbsent("en_us", ServerLang::load);
        return (key, args) -> {
            String pattern = texts.getOrDefault(key, english.getOrDefault(key, key));
            try {
                return String.format(pattern, args);
            } catch (RuntimeException e) {
                return pattern;
            }
        };
    }

    private static Map<String, String> load(String language) {
        Map<String, String> out = new HashMap<>();
        try (InputStream in = ServerLang.class.getResourceAsStream("/assets/litematica_materialshare/lang/" + language + ".json")) {
            if (in != null) {
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                o.entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsString()));
            }
        } catch (Exception e) {
            System.err.println("[Litematica MaterialShare] Could not read the language file " + language + ": " + e);
        }
        return out;
    }
}
