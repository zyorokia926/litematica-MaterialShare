package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;

/** The Excel export and the shulker box packing. */
class ExtrasATest {
    private static final Translator TR = (key, args) -> key.substring(key.lastIndexOf('.') + 1);

    @Test
    void packsBiggestFirstAndSpillsIntoTheNextBox() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("minecraft:stone", 64 * 30); // 30 stacks: one full box and 3 slots of the next
        counts.put("minecraft:ender_pearl", 20); // 16 per stack: 2 slots
        counts.put("minecraft:air_nothing", 0);
        List<ShulkerPack.Box> boxes = ShulkerPack.pack(counts, id -> id.contains("pearl") ? 16 : 64);
        assertEquals(2, boxes.size());
        assertEquals(64 * 27, boxes.get(0).items().get("minecraft:stone"));
        assertEquals(27, boxes.get(0).slots());
        assertEquals(64 * 3, boxes.get(1).items().get("minecraft:stone"));
        assertEquals(20, boxes.get(1).items().get("minecraft:ender_pearl"));
        assertEquals(5, boxes.get(1).slots());
        assertTrue(ShulkerPack.pack(Map.of(), id -> 64).isEmpty());
    }

    @Test
    void workbookHasTheSheetsTheRowsAndAStateDropDown() throws Exception {
        Project p = new Project("Castle <1>");
        p.merge(Map.of("minecraft:stone", 100, "minecraft:glass", 10));
        UUID alice = UUID.randomUUID();
        p.setClaim(alice, "minecraft:stone", true);
        p.setCollected(alice, "minecraft:stone", 40);
        byte[] file = Xlsx.project(p, id -> "Alice & co", id -> id, TR, Map.of("minecraft:stone", 5));
        Map<String, String> parts = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                parts.put(e.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        assertTrue(parts.containsKey("[Content_Types].xml"));
        assertTrue(parts.get("xl/workbook.xml").contains("name=\"items\""));
        String items = parts.get("xl/worksheets/sheet1.xml");
        assertTrue(items.contains("Alice &amp; co (40)"), items);
        assertTrue(items.contains("<v>60</v>"), "left of stone");
        assertTrue(items.contains("dataValidation type=\"list\""));
        assertTrue(items.contains("collecting,done,nobody"));
        assertTrue(parts.get("xl/worksheets/sheet2.xml").contains("<v>40</v>"));
    }

    @Test
    void sheetNamesAndColumnsFollowExcelRules() {
        var used = new java.util.HashSet<String>();
        assertEquals("a_b", Xlsx.sheetName("a/b", 1, used));
        assertEquals("A_B_2", Xlsx.sheetName("A/B", 2, used));
        assertEquals(31, Xlsx.sheetName("x".repeat(40), 3, used).length());
        assertEquals("A", Xlsx.column(0));
        assertEquals("Z", Xlsx.column(25));
        assertEquals("AA", Xlsx.column(26));
        assertEquals("a&lt;b", Xlsx.esc("a<b\u0001"));
    }
}
