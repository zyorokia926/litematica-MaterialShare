package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

/** The schematic update preview and who places each zone. */
class ExtrasBTest {
    @Test
    void diffListsNewChangedAndGoneItems() {
        Project p = new Project("p");
        p.merge(Map.of("minecraft:stone", 100, "minecraft:glass", 10, "minecraft:dirt", 5));
        Map<String, Integer> wanted = new LinkedHashMap<>();
        wanted.put("minecraft:stone", 40);
        wanted.put("minecraft:glass", 10);
        wanted.put("minecraft:gold_block", 3);
        List<SchematicDiff.Change> changes = SchematicDiff.of(p, wanted);
        assertEquals(3, changes.size());
        assertEquals(SchematicDiff.Kind.ADDED, changes.get(0).kind());
        assertEquals("minecraft:gold_block", changes.get(0).itemId());
        assertEquals(new SchematicDiff.Change(SchematicDiff.Kind.LESS, "minecraft:stone", 100, 40), changes.get(1));
        assertEquals(new SchematicDiff.Change(SchematicDiff.Kind.GONE, "minecraft:dirt", 5, 0), changes.get(2));
    }

    @Test
    void buildersBelongToExistingZonesAndTravelWithThem() {
        Project p = new Project("p");
        p.merge(Map.of("minecraft:stone", 100));
        UUID alice = UUID.randomUUID();
        assertFalse(p.setBuilder("Walls", alice, true), "no such zone yet");
        assertTrue(p.putZone(Zone.of("Walls", 1, 10, Map.of("minecraft:stone", 60))));
        assertTrue(p.setBuilder("Walls", alice, true));
        assertFalse(p.setBuilder("Walls", alice, true), "already on");
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeZones(buf, p);
        Packets.ZoneList read = Packets.readZones(buf);
        assertEquals(1, read.zones().size());
        assertEquals(java.util.Set.of(alice), read.builders().get("Walls"));
        assertTrue(p.setBuilder("Walls", alice, false));
        assertTrue(p.buildersOf("Walls").isEmpty());
        p.setBuilder("Walls", alice, true);
        p.removeZone("Walls");
        assertTrue(p.zoneBuilders().isEmpty(), "a removed zone takes its builders along");
    }

    @Test
    void chestItemsOnlyInsideTheBoxesAndTravelWithTheStorage() {
        Project p = new Project("p");
        assertTrue(p.storage().add(Area.between("hall", "minecraft:overworld", 0, 60, 0, 10, 70, 10)));
        String inside = Storage.chestKey("minecraft:overworld", 5, 64, 5);
        String outside = Storage.chestKey("minecraft:overworld", 50, 64, 5);
        assertTrue(p.storage().setChestItems(inside, List.of("minecraft:stone", "minecraft:stone", "bad id!", "minecraft:dirt")));
        assertEquals(List.of("minecraft:stone", "minecraft:dirt"), p.storage().chestItemsAt(inside));
        assertFalse(p.storage().setChestItems(outside, List.of("minecraft:stone")));
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeStorage(buf, p);
        assertEquals(List.of("minecraft:stone", "minecraft:dirt"), Packets.readStorage(buf).chestItems().get(inside));
        assertEquals(List.of("minecraft:stone", "minecraft:dirt"), p.storage().copy().chestItemsAt(inside));
        p.storage().remove(0);
        assertTrue(p.storage().chestItems().isEmpty(), "a removed box forgets its chests");
        assertTrue(p.storage().add(Area.between("hall", "minecraft:overworld", 0, 60, 0, 10, 70, 10)));
        p.storage().setChestItems(inside, List.of("minecraft:stone"));
        assertTrue(p.storage().setChestItems(inside, List.of()), "an empty list forgets the chest");
        assertTrue(p.storage().chestItems().isEmpty());
    }
}
