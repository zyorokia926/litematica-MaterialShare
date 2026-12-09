package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.*;

import dev.materialshare.server.MaterialShareState;
import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

class PlacedTest {
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final String STONE = "minecraft:stone";
    private static final String GLASS = "minecraft:glass";

    private static Project sample() {
        Project p = new Project("castle");
        p.merge(Map.of(STONE, 100, GLASS, 10));
        return p;
    }

    @Test
    void columnsAddUpAndReplaceThemselves() {
        Project p = sample();
        assertTrue(p.setPlacedChunk("overworld|0,0", Map.of(STONE, 30, GLASS, 4)));
        assertTrue(p.setPlacedChunk("overworld|1,0", Map.of(STONE, 50)));
        assertEquals(Map.of(STONE, 80, GLASS, 4), p.placedTotals());
        assertFalse(p.setPlacedChunk("overworld|1,0", Map.of(STONE, 50))); // nothing new
        assertTrue(p.setPlacedChunk("overworld|1,0", Map.of(STONE, 90)));
        assertEquals(120, p.placedTotals().get(STONE));
        assertEquals(100 + 4, p.totalPlaced()); // each item counts at most what it needs
        assertTrue(p.setPlacedChunk("overworld|0,0", Map.of()));
        assertEquals(Map.of(STONE, 90), p.placedTotals());
    }

    @Test
    void onlyItemsOfTheProjectCount() {
        Project p = sample();
        assertFalse(p.setPlacedChunk("overworld|0,0", Map.of("minecraft:dirt", 9)));
        assertTrue(p.placedChunks().isEmpty());
        assertFalse(p.setPlacedChunk("", Map.of(STONE, 1)));
        assertFalse(p.setPlacedChunk("x".repeat(200), Map.of(STONE, 1)));
    }

    @Test
    void packetsAndSavedDataKeepEverything() {
        Map<String, Map<String, Integer>> chunks = new LinkedHashMap<>();
        chunks.put("overworld|0,0", Map.of(STONE, 30));
        chunks.put("overworld|1,0", Map.of(GLASS, 2));
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writePlacedReport(buf, "castle", chunks);
        Packets.PlacedReport report = Packets.readPlacedReport(buf);
        assertEquals("castle", report.project());
        assertEquals(chunks, report.chunks());

        MaterialShareState state = new MaterialShareState();
        Project p = state.registry().getOrCreate("castle");
        p.merge(Map.of(STONE, 100, GLASS, 10));
        chunks.forEach(p::setPlacedChunk);
        p.setPlacedStamp(1234L, A);
        Packets.writePlaced(buf, p);
        Packets.PlacedData data = Packets.readPlaced(buf);
        assertEquals(Map.of(STONE, 30, GLASS, 2), data.totals());
        assertEquals(1234L, data.time());
        assertEquals(A, data.by());
        assertEquals(0, buf.readableBytes());

        Project back = MaterialShareState.fromNbt(state.writeNbt(new NbtCompound())).registry().get("castle").orElseThrow();
        assertEquals(p.placedChunks(), back.placedChunks());
        assertEquals(1234L, back.placedTime());
        assertEquals(A, back.placedBy());
        assertEquals(p.placedChunks(), p.copyAs("castle 2", true).placedChunks());
    }

    @Test
    void theWebPageShowsPlacedCounts() {
        Project p = sample();
        p.touch(A, 1);
        p.setPlacedChunk("overworld|0,0", Map.of(STONE, 30));
        String json = WebReport.json(java.util.List.of(p), A, false, Map.of(A, "Ann"), id -> id, 5);
        assertTrue(json.contains("\"placed\":30"), json);
    }
}
