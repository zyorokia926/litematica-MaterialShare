package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

/** The guessed day of completion and dropping stale assignments. */
class ExtrasFTest {
    private static final long DAY = Timeline.DAY;

    @Test
    void etaFollowsThePaceOfTheLastWeek() {
        UUID bob = UUID.randomUUID();
        Project p = new Project("p");
        p.merge(Map.of("minecraft:stone", 1000));
        p.setClaim(bob, "minecraft:stone", true);
        p.setCollected(bob, "minecraft:stone", 300);
        Timeline t = new Timeline();
        long now = 30 * DAY;
        t.record(now - 20 * DAY, "minecraft:stone", bob, 100); // old: before the window
        t.record(now - 7 * DAY, "minecraft:stone", bob, 160);
        t.record(now - DAY, "minecraft:stone", bob, 300);
        Eta.Guess g = Eta.of(p, t, now);
        assertTrue(g.known());
        assertEquals(20, g.perDay(), "140 pieces in 7 days");
        assertTrue(Math.abs(now + 35 * DAY - g.at()) < 1000, "700 left at 20 a day");
        assertFalse(Eta.of(p, new Timeline(), now).known(), "no record, no guess");
        p.setCollected(bob, "minecraft:stone", 1000);
        assertFalse(Eta.of(p, t, now).known(), "done: nothing to guess");
    }

    @Test
    void etaNeedsSomePace() {
        UUID bob = UUID.randomUUID();
        Project p = new Project("p");
        p.merge(Map.of("minecraft:stone", 10));
        Timeline t = new Timeline();
        t.record(1_000, "minecraft:stone", bob, 2);
        assertFalse(Eta.of(p, t, 1_000 + 60_000).known(), "a minute of record is too short");
        assertFalse(Eta.of(p, t, 1_000 + 2 * DAY).known(), "nothing collected meanwhile");
    }

    @Test
    void staleAssignmentsWithNothingCollectedAreDropped() {
        UUID idle = UUID.randomUUID();
        UUID busy = UUID.randomUUID();
        UUID started = UUID.randomUUID();
        Project p = new Project("p");
        p.merge(Map.of("minecraft:stone", 10, "minecraft:dirt", 10));
        p.setClaim(idle, "minecraft:stone", true);
        p.setClaim(busy, "minecraft:stone", true);
        p.setClaim(started, "minecraft:dirt", true);
        p.setCollected(started, "minecraft:dirt", 1);
        long now = 10 * DAY;
        p.touch(idle, now - 5 * DAY);
        p.touch(busy, now - DAY);
        p.touch(started, now - 9 * DAY);
        List<Release.Drop> drops = Release.due(p, 3, Map.of(), now);
        assertEquals(List.of(new Release.Drop("minecraft:stone", idle, 3)), drops, "only the idle one with nothing collected");
        assertTrue(Release.due(p, 0, Map.of(), now).isEmpty(), "0 = never");
        Map<String, Long> deadlines = Map.of(Release.key("minecraft:stone", busy), now - 1, Release.key("minecraft:dirt", started), now - 1);
        assertEquals(List.of(new Release.Drop("minecraft:stone", busy, 0)), Release.due(p, 0, deadlines, now),
                "past the deadline; who started keeps it");
        UUID unknown = UUID.randomUUID();
        p.setClaim(unknown, "minecraft:dirt", true);
        assertFalse(Release.due(p, 1, Map.of(), now).stream().anyMatch(d -> d.who().equals(unknown)), "never seen: left alone");
        assertEquals(1, Release.nextDays(0));
        assertEquals(-1, Release.nextDays(30));
        assertEquals(0, Release.nextDays(-1));
    }

    @Test
    void packetsKeepTheirValues() {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeEta(buf, List.of(new Packets.EtaEntry("p", new Eta.Guess(20, 123_456_789L))));
        assertEquals(List.of(new Packets.EtaEntry("p", new Eta.Guess(20, 123_456_789L))), Packets.readEta(buf));
        UUID a = UUID.randomUUID();
        var rules = new Packets.ReleaseRules("p", -1, 7, Map.of(Release.key("minecraft:stone", a), 99L));
        Packets.writeReleaseRules(buf, rules);
        assertEquals(rules, Packets.readReleaseRules(buf));
        Packets.writePositions(buf, List.of(new Packets.Position(a, 1.5, 64, -3.25)));
        assertEquals(List.of(new Packets.Position(a, 1.5, 64, -3.25)), Packets.readPositions(buf));
    }
}
