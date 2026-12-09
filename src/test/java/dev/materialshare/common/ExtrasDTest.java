package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The project chat and the summary for players coming back. */
class ExtrasDTest {
    @Test
    void chatKeepsTheLastMessagesAndCleansText() {
        ProjectChat chat = new ProjectChat();
        UUID a = UUID.randomUUID();
        for (int i = 0; i < ProjectChat.KEEP + 5; i++) {
            chat.add("p", new ProjectChat.Message(i, a, "m" + i));
        }
        List<ProjectChat.Message> log = chat.of("p");
        assertEquals(ProjectChat.KEEP, log.size());
        assertEquals("m5", log.get(0).text());
        assertEquals("chello", ProjectChat.clean("  §chel\u0007lo "), "the section sign and control characters go");
        assertEquals(ProjectChat.MAX_TEXT, ProjectChat.clean("x".repeat(400)).length());
        chat.rename("p", "q");
        assertTrue(chat.of("p").isEmpty());
        assertEquals(ProjectChat.KEEP, chat.of("q").size());
    }

    @Test
    void welcomeCountsWhatOthersDidSinceTheLastVisit() {
        UUID me = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        Project p = new Project("castle");
        p.merge(Map.of("minecraft:stone", 100, "minecraft:glass", 10));
        p.setClaim(me, "minecraft:stone", true);
        p.setClaim(bob, "minecraft:glass", true);
        p.setCollected(bob, "minecraft:glass", 10);
        p.history().add(new History.Event(5_000, bob, History.Kind.COLLECTED, "minecraft:glass", bob, 10));
        Timeline t = new Timeline();
        t.record(500, "minecraft:glass", bob, 4);
        t.record(5_000, "minecraft:glass", bob, 10);
        t.record(5_000, "minecraft:stone", Timeline.PLACED, 50);
        List<Welcome.Line> lines = Welcome.of(List.of(p), name -> t, me, 1_000);
        assertEquals(1, lines.size());
        Welcome.Line l = lines.get(0);
        assertEquals(1, l.people());
        assertEquals(6, l.collected(), "4 were there before; placed counts do not count");
        assertEquals(1, l.itemsDone());
        assertEquals(100, l.myLeft());
        assertTrue(Welcome.of(List.of(p), name -> t, me, 10_000).isEmpty(), "nothing happened after that");
    }
}
