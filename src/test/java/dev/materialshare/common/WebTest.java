package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

class WebTest {
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID C = UUID.fromString("00000000-0000-0000-0000-00000000000c");

    @Test
    void keysArePerPlayerStableAndReplaceable() {
        WebTokens w = new WebTokens();
        SecureRandom r = new SecureRandom();
        String a = w.tokenFor(A, r).orElseThrow();
        assertTrue(WebTokens.isWellFormed(a));
        assertEquals(a, w.tokenFor(A, r).orElseThrow());
        String b = w.tokenFor(B, r).orElseThrow();
        assertNotEquals(a, b);
        assertEquals(A, w.find(a).orElseThrow());
        assertEquals(B, w.find(b).orElseThrow());
        String a2 = w.reset(A, r);
        assertNotEquals(a, a2);
        assertTrue(w.find(a).isEmpty(), "the old link stops working");
        assertEquals(A, w.find(a2).orElseThrow());
    }

    @Test
    void wrongOrBrokenKeysFindNobody() {
        WebTokens w = new WebTokens();
        w.tokenFor(A, new SecureRandom());
        for (String k : new String[] {null, "", "short", "x".repeat(32) + "y", "<script>alert(1)</script>xxxxxxxxx", "a".repeat(32)}) {
            assertTrue(w.find(k).isEmpty(), String.valueOf(k));
        }
    }

    @Test
    void keysSurviveSavingAndBrokenFilesAreEmpty() {
        WebTokens w = new WebTokens();
        String a = w.tokenFor(A, new SecureRandom()).orElseThrow();
        WebTokens back = WebTokens.fromJson(w.toJson());
        assertEquals(A, back.find(a).orElseThrow());
        for (String text : new String[] {"", "x", "[]", "{\"nope\":\"" + a + "\"}", "{\"" + B + "\":\"bad\"}"}) {
            assertEquals(0, WebTokens.fromJson(text).size(), text);
        }
    }

    private static Project project(String name) {
        Project p = new Project(name);
        p.merge(Map.of("minecraft:stone", 100, "minecraft:glass", 10));
        return p;
    }

    @Test
    void onlyProjectsThePlayerTookPartInAreShown() {
        Project mine = project("Mine");
        mine.setClaim(A, "minecraft:stone", true);
        mine.setCollected(A, "minecraft:stone", 40);
        Project touched = project("Touched");
        touched.touch(A, 5);
        Project other = project("Other");
        other.setClaim(B, "minecraft:glass", true);
        List<Project> all = List.of(mine, touched, other);
        assertEquals(List.of(mine, touched), WebReport.visible(all, A, false));
        assertEquals(List.of(other), WebReport.visible(all, B, false));
        assertEquals(List.of(), WebReport.visible(all, C, false));
        assertEquals(all, WebReport.visible(all, C, true), "an operator sees everything");
    }

    @Test
    void theReportHasCountsNamesAndPeople() {
        Project p = project("Castle");
        p.setClaim(A, "minecraft:stone", true);
        p.setCollected(A, "minecraft:stone", 40);
        p.setClaim(B, "minecraft:stone", true);
        p.setCollected(B, "minecraft:stone", 10);
        String json = WebReport.json(List.of(p), A, false, Map.of(A, "Alex", B, "Bea"), id -> id.equals("minecraft:stone") ? "Stone" : id, 123L);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        assertEquals("Alex", root.get("viewer").getAsString());
        assertFalse(root.get("admin").getAsBoolean());
        assertEquals(123L, root.get("time").getAsLong());
        JsonObject pj = root.getAsJsonArray("projects").get(0).getAsJsonObject();
        assertEquals("Castle", pj.get("name").getAsString());
        assertEquals(110, pj.get("required").getAsInt());
        assertEquals(50, pj.get("collected").getAsInt());
        JsonArray items = pj.getAsJsonArray("items");
        JsonObject stone = null;
        for (var e : items) {
            if (e.getAsJsonObject().get("id").getAsString().equals("minecraft:stone")) {
                stone = e.getAsJsonObject();
            }
        }
        assertNotNull(stone);
        assertEquals("Stone", stone.get("name").getAsString());
        assertTrue(stone.get("mine").getAsBoolean());
        assertEquals(2, stone.getAsJsonArray("people").size());
        assertEquals("Alex", pj.getAsJsonArray("people").get(0).getAsJsonObject().get("name").getAsString());
        assertEquals(80, pj.getAsJsonArray("people").get(0).getAsJsonObject().get("share").getAsInt());
    }

    @Test
    void unknownPlayersGetAShortIdAndTextIsEscaped() {
        Project p = project("<b>\"x\"</b>");
        p.setClaim(C, "minecraft:glass", true);
        String json = WebReport.json(List.of(p), C, false, Map.of(), id -> id, 0L);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        assertEquals("00000000", root.get("viewer").getAsString());
        assertEquals("<b>\"x\"</b>", root.getAsJsonArray("projects").get(0).getAsJsonObject().get("name").getAsString());
    }

    @Test
    void theLinkPacketReadsBack() {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.WebLink link = new Packets.WebLink(Packets.WEB_OK, 8790, "0.0.0.0", "a".repeat(32));
        Packets.writeWebLink(buf, link);
        assertEquals(link, Packets.readWebLink(buf));
    }
}
