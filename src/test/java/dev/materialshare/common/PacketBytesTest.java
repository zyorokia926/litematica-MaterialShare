package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.*;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

/**
 * The bytes Minecraft's packet buffer gives for a fixed set of packets must stay equal to packets_golden.hex: the
 * Paper plugin's stand-in buffer is checked against the same file (paper/test/.../PacketBytesTest.java, the same
 * writes), so the mod and a Paper server read each other's packets byte for byte. When a packet changes on purpose,
 * this test writes the new bytes to build/packets_actual.hex: copy them into src/test/resources/packets_golden.hex.
 */
class PacketBytesTest {
    static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID B = UUID.fromString("12345678-9abc-def0-1234-56789abcdef0");
    static final int[] VARINTS = {0, 1, 127, 128, 255, 16384, Integer.MAX_VALUE, -1, Integer.MIN_VALUE};
    static final long[] VARLONGS = {0L, 300L, Long.MAX_VALUE, -1L};
    static final History.Event EVENT = new History.Event(1234L, A, History.Kind.COLLECTED, "minecraft:stone", B, 42);
    static final History.Event BULK = new History.Event(2000L, B, History.Kind.BULK, "", null, 7);
    static final Parts.Part PART = new Parts.Part("litematica_materialshare:project", 7, 1, 3, new byte[] {0, 1, -1, 127, -128});
    static final ProjectChat.Message CHAT = new ProjectChat.Message(1700000000000L, A, "こんにちは、石を集めます");

    static Project sample() {
        Project p = new Project("castle 城");
        // a fixed order: Map.of iterates in a different order in each JVM, and the bytes follow the order of the items
        Map<String, Integer> items = new java.util.LinkedHashMap<>();
        items.put("minecraft:stone", 64);
        items.put("minecraft:oak_log", 32);
        p.merge(items);
        p.setClaim(A, "minecraft:stone", true);
        p.setClaim(B, "minecraft:stone", true);
        p.setCollected(A, "minecraft:stone", 10);
        p.setCollected(B, "minecraft:stone", 20);
        p.setNote("材料はチェスト 🏰");
        p.setSurplus(A, "minecraft:oak_log", 5);
        return p;
    }

    static Map<UUID, String> names() {
        Map<UUID, String> names = new LinkedHashMap<>();
        names.put(A, "Alice");
        names.put(B, "ボブ");
        return names;
    }

    /** The same writes, in the same order, as the Paper test. */
    static void fill(PacketByteBuf buf) {
        for (int v : VARINTS) {
            buf.writeVarInt(v);
        }
        for (long v : VARLONGS) {
            buf.writeVarLong(v);
        }
        buf.writeInt(-123456);
        buf.writeLong(0x0123456789ABCDEFL);
        buf.writeDouble(3.5);
        buf.writeDouble(-0.1);
        buf.writeBoolean(true);
        buf.writeBoolean(false);
        buf.writeByte(200);
        buf.writeUuid(B);
        buf.writeString("castle 城 🏰", 64);
        Project p = sample();
        Packets.writeProject(buf, p);
        Packets.writeItem(buf, p.name(), "minecraft:stone", p.items().get("minecraft:stone"));
        Packets.writeNames(buf, names());
        Packets.writeHistory(buf, p.name(), List.of(EVENT, BULK));
        Packets.writeChat(buf, p.name(), CHAT);
        Packets.writeSurplus(buf, p);
        Packets.writeServerLimits(buf, List.of("storage", "web"));
        Packets.writePart(buf, PART);
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xFF));
        }
        return sb.toString();
    }

    @Test
    void minecraftBufferGivesTheGoldenBytes() throws IOException {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        fill(buf);
        byte[] bytes = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), bytes);
        String actual = hex(bytes);
        Path out = Path.of("build", "packets_actual.hex");
        Files.createDirectories(out.getParent());
        Files.writeString(out, actual + "\n", StandardCharsets.UTF_8);
        String golden;
        try (InputStream in = PacketBytesTest.class.getResourceAsStream("/packets_golden.hex")) {
            assertNotNull(in, "src/test/resources/packets_golden.hex is missing (the bytes are in " + out.toAbsolutePath() + ")");
            golden = new String(in.readAllBytes(), StandardCharsets.US_ASCII).trim();
        }
        assertEquals(golden, actual, "the packet bytes changed: the new ones are in " + out.toAbsolutePath());
    }

    @Test
    void minecraftBufferReadsItBack() {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        fill(buf);
        for (int v : VARINTS) {
            assertEquals(v, buf.readVarInt());
        }
        for (long v : VARLONGS) {
            assertEquals(v, buf.readVarLong());
        }
        assertEquals(-123456, buf.readInt());
        assertEquals(0x0123456789ABCDEFL, buf.readLong());
        assertEquals(3.5, buf.readDouble());
        assertEquals(-0.1, buf.readDouble());
        assertTrue(buf.readBoolean());
        assertFalse(buf.readBoolean());
        assertEquals((byte) 200, buf.readByte());
        assertEquals(B, buf.readUuid());
        assertEquals("castle 城 🏰", buf.readString(64));
        Project p = Packets.readProject(buf);
        assertEquals("castle 城", p.name());
        assertEquals("材料はチェスト 🏰", p.note());
        assertEquals(64, Packets.readItem(buf).entry().required());
        assertEquals(names(), Packets.readNames(buf));
        assertEquals(List.of(EVENT, BULK), Packets.readHistory(buf).events());
        assertEquals(CHAT, Packets.readChat(buf).message());
        Packets.readSurplus(buf);
        assertEquals(List.of("storage", "web"), Packets.readServerLimits(buf));
        Parts.Part part = Packets.readPart(buf);
        assertEquals(PART.channel(), part.channel());
        assertEquals(List.of(7, 1, 3), List.of(part.id(), part.index(), part.count()));
        assertArrayEquals(PART.bytes(), part.bytes());
        assertEquals(0, buf.readableBytes());
    }
}
