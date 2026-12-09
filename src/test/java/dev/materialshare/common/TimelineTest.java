package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.*;

import dev.materialshare.server.MaterialShareState;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

class TimelineTest {
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final String STONE = "minecraft:stone";
    private static final long DAY = Timeline.DAY;
    private static final long HOUR = Timeline.HOUR;

    @Test
    void onlyChangesAreWrittenDown() {
        Timeline t = new Timeline();
        assertFalse(t.record(1000, STONE, A, 0)); // nothing started yet
        assertTrue(t.record(2000, STONE, A, 5));
        assertFalse(t.record(3000, STONE, A, 5));
        assertTrue(t.record(4000, STONE, A, 9));
        assertTrue(t.record(500, STONE, B, 2)); // the clock went back: kept in order
        assertEquals(3, t.points().size());
        assertEquals(4000, t.points().get(2).time());
    }

    @Test
    void valuesAtATimeAndPerPerson() {
        Timeline t = new Timeline();
        t.record(1000, STONE, A, 5);
        t.record(2000, STONE, B, 3);
        t.record(3000, STONE, A, 8);
        t.record(3000, STONE, Timeline.PLACED, 4);
        Map<String, Map<UUID, Integer>> at = Timeline.at(t.points(), 2500);
        assertEquals(Map.of(A, 5, B, 3), at.get(STONE));
        Map<String, Map<UUID, Integer>> end = Timeline.at(t.points(), 9999);
        assertEquals(4, end.get(STONE).get(Timeline.PLACED));
        assertEquals(Map.of(A, 8L, B, 3L), Timeline.byPerson(end));
        assertTrue(Timeline.at(t.points(), 10).isEmpty());
    }

    @Test
    void oldPointsAreThinnedAndTheSizeIsCapped() {
        Timeline t = new Timeline();
        long now = 100 * DAY;
        // every minute for two hours, 40 days ago: one point per day is left
        for (int i = 1; i <= 120; i++) {
            t.record(now - 40 * DAY + i * 60_000L, STONE, A, i);
        }
        // every minute for two hours, 2 days ago: one per hour
        for (int i = 1; i <= 120; i++) {
            t.record(now - 2 * DAY + i * 60_000L, STONE, A, 1000 + i);
        }
        // the last hour stays as it is
        for (int i = 1; i <= 30; i++) {
            t.record(now - HOUR + i * 60_000L, STONE, A, 5000 + i);
        }
        t.thin(now);
        List<Timeline.Point> p = t.points();
        assertTrue(p.size() <= 1 + 3 + 30, "kept " + p.size());
        assertEquals(5030, p.get(p.size() - 1).value());
        assertEquals(120, p.get(0).value()); // the last point of that day
        for (int i = 0; i < Timeline.MAX + 10; i++) {
            t.record(now + i, STONE, B, i + 1);
        }
        assertEquals(Timeline.MAX, t.points().size());
    }

    @Test
    void sampleFollowsAProject() {
        Project p = new Project("castle");
        p.merge(Map.of(STONE, 100));
        p.setClaim(A, STONE, true);
        p.setCollected(A, STONE, 10);
        Timeline t = new Timeline();
        assertTrue(t.sample(p, 1000));
        assertFalse(t.sample(p, 2000));
        p.setPlacedChunk("overworld|0,0", Map.of(STONE, 7));
        p.setClaim(B, STONE, true);
        p.setCollected(B, STONE, 4);
        assertTrue(t.sample(p, 3000));
        Map<UUID, Integer> now = Timeline.at(t.points(), 3000).get(STONE);
        assertEquals(Map.of(A, 10, B, 4, Timeline.PLACED, 7), now);
        p.items().get(STONE).claims().remove(B); // gave it up
        assertTrue(t.sample(p, 4000));
        assertEquals(0, Timeline.at(t.points(), 4000).get(STONE).get(B));
    }

    @Test
    void packetsAndSavedDataKeepThePoints() {
        MaterialShareState.Timelines all = new MaterialShareState.Timelines();
        Timeline t = all.of("castle");
        t.record(1_700_000_000_000L, STONE, A, 5);
        t.record(1_700_000_060_000L, STONE, Timeline.PLACED, 2);
        t.record(1_700_000_120_000L, "minecraft:glass", B, 9);
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeTimeline(buf, "castle", t.points());
        Packets.TimelineData data = Packets.readTimeline(buf);
        assertEquals("castle", data.project());
        assertEquals(t.points(), data.points());
        assertEquals(0, buf.readableBytes());

        MaterialShareState.Timelines back = MaterialShareState.Timelines.fromNbt(all.writeNbt(new NbtCompound()));
        assertEquals(t.points(), back.find("castle").orElseThrow().points());
        assertFalse(back.of("castle").record(1_700_000_130_000L, "minecraft:glass", B, 9)); // the last values came back too
    }
}
