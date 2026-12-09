package dev.materialshare.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.materialshare.common.BreakdownOptions;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The breakdown options of each project, in materialshare/breakdown.json on this computer. */
final class BreakdownPrefs {
    private record Saved(List<String> ignored, Map<String, String> choices, int times) {
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, BreakdownOptions> byProject;

    private BreakdownPrefs() {
    }

    private static Path file() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("materialshare").resolve("breakdown.json");
    }

    static BreakdownOptions of(String project) {
        load();
        return byProject.computeIfAbsent(project, k -> new BreakdownOptions());
    }

    private static void load() {
        if (byProject != null) {
            return;
        }
        byProject = new LinkedHashMap<>();
        try {
            if (Files.isRegularFile(file())) {
                Map<String, Saved> saved = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8),
                        new TypeToken<Map<String, Saved>>() { }.getType());
                if (saved != null) {
                    saved.forEach((project, s) -> {
                        BreakdownOptions o = new BreakdownOptions();
                        if (s.ignored() != null) {
                            o.ignored.addAll(s.ignored());
                        }
                        if (s.choices() != null) {
                            o.choices.putAll(s.choices());
                        }
                        o.times = Math.max(1, Math.min(100, s.times()));
                        byProject.put(project, o);
                    });
                }
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("MaterialShare").warn("Could not read the breakdown options: {}", e.toString());
        }
    }

    static void save() {
        if (byProject == null) {
            return;
        }
        Map<String, Saved> out = new LinkedHashMap<>();
        byProject.forEach((project, o) -> {
            if (!o.isDefault()) {
                out.put(project, new Saved(new ArrayList<>(o.ignored), o.choices, o.times));
            }
        });
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(out), StandardCharsets.UTF_8);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("MaterialShare").warn("Could not save the breakdown options: {}", e.toString());
        }
    }
}
