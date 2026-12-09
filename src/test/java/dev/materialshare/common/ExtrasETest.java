package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The breakdown options and the table of where to get items. */
class ExtrasETest {
    private static final Breakdown.Recipes RECIPES = id -> switch (id) {
        case "minecraft:chest" -> List.of(new Breakdown.Recipe(1, Map.of("minecraft:oak_planks", 8)));
        case "minecraft:oak_planks" -> List.of(new Breakdown.Recipe(4, Map.of("minecraft:oak_log", 1)));
        default -> List.of();
    };

    @Test
    void leftOutItemsEndTheChainAndCopiesMultiply() {
        BreakdownOptions o = new BreakdownOptions();
        Map<String, Integer> wanted = Map.of("minecraft:chest", 2, "minecraft:glass", 5);
        assertEquals(4, Breakdown.expand(o.scale(wanted), o.wrap(RECIPES)).get("minecraft:oak_log"));
        o.times = o.nextTimes();
        assertEquals(2, o.times);
        assertEquals(10, o.scale(wanted).get("minecraft:glass"));
        o.ignored.add("minecraft:oak_planks");
        Map<String, Integer> raw = o.strip(Breakdown.expand(o.scale(wanted), o.wrap(RECIPES)));
        assertFalse(raw.containsKey("minecraft:oak_log"), "planks are not broken down");
        assertFalse(raw.containsKey("minecraft:oak_planks"), "and not counted");
        o.ignored.add("minecraft:glass");
        assertFalse(o.scale(wanted).containsKey("minecraft:glass"));
        o.times = 100;
        assertEquals(1, o.nextTimes());
    }

    @Test
    void choiceOfAnyItemCyclesBackToAutomatic() {
        BreakdownOptions o = new BreakdownOptions();
        List<String> planks = List.of("minecraft:oak_planks", "minecraft:spruce_planks", "minecraft:birch_planks");
        assertEquals("minecraft:spruce_planks", o.pick(planks, Set.of("minecraft:spruce_planks")), "the build's own kind first");
        o.cycle(planks);
        assertEquals("minecraft:oak_planks", o.pick(planks, Set.of("minecraft:spruce_planks")));
        o.cycle(planks);
        o.cycle(planks);
        assertEquals("minecraft:birch_planks", o.pick(planks, Set.of()));
        o.cycle(planks);
        assertTrue(o.choices.isEmpty(), "after the last: automatic again");
    }

    @Test
    void acquireTableIsBigAndEveryTextExists() throws Exception {
        assertTrue(Acquire.size() >= 150, "size " + Acquire.size());
        Path dir = Path.of("src/main/resources/assets/litematica_materialshare/lang");
        for (String lang : List.of("ja_jp.json", "en_us.json")) {
            JsonObject o = JsonParser.parseString(Files.readString(dir.resolve(lang), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : Acquire.ownKeys()) {
                assertTrue(o.has(key), lang + " lacks " + key);
            }
        }
        Set<String> kinds = Set.of("pick", "axe", "shovel", "hoe", "shear", "silk", "y", "b", "s", "m", "t", "smelt", "nether", "end",
                "trader", "fish", "farm", "barter", "chest", "bucket");
        for (String item : List.of("minecraft:diamond", "minecraft:obsidian", "minecraft:glass", "minecraft:echo_shard")) {
            assertTrue(Acquire.known(item), item);
        }
        Translator echo = (key, args) -> key + (args.length > 0 ? java.util.Arrays.toString(args) : "");
        assertEquals(List.of("litematica_materialshare.acquire.pick.tier[litematica_materialshare.acquire.tier.iron]",
                "litematica_materialshare.acquire.y[-64, 16]", "litematica_materialshare.acquire.chest"),
                Acquire.texts("minecraft:diamond", echo, id -> id));
        for (String code : allCodes()) {
            String kind = code.contains(":") ? code.substring(0, code.indexOf(':')) : code;
            assertTrue(kinds.contains(kind), "unknown code " + code);
            if (kind.equals("s")) {
                assertTrue(Acquire.STRUCTURES.contains(code.substring(2)), "structure without a text: " + code);
            }
            if (kind.equals("pick") && code.contains(":")) {
                assertTrue(List.of("stone", "iron", "diamond").contains(code.substring(5)), code);
            }
        }
    }

    private static List<String> allCodes() throws Exception {
        java.lang.reflect.Field f = Acquire.class.getDeclaredField("WAYS");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, List<String>> ways = (Map<String, List<String>>) f.get(null);
        return ways.values().stream().flatMap(List::stream).toList();
    }
}
