package dev.materialshare.paper.mc;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

/**
 * Stands in for Minecraft's packet buffer in the Paper plugin, so the shared packet code ({@code Packets}) can be used
 * as it is: the same encoding (VarInt, VarLong, UTF-8 strings with a VarInt length, big-endian numbers).
 */
public class PacketByteBuf {
    private byte[] data;
    private int writeIndex;
    private int readIndex;

    public PacketByteBuf() {
        this(new byte[64], 0);
    }

    public PacketByteBuf(byte[] bytes) {
        this(bytes.clone(), bytes.length);
    }

    private PacketByteBuf(byte[] data, int length) {
        this.data = data;
        this.writeIndex = length;
    }

    public byte[] toBytes() {
        return Arrays.copyOf(data, writeIndex);
    }

    public int readerIndex() {
        return readIndex;
    }

    /** Copies bytes from {@code index} on into {@code dst}, without moving the read position (as Minecraft's buffer). */
    public PacketByteBuf getBytes(int index, byte[] dst) {
        if (index < 0 || index + dst.length > writeIndex) {
            throw new IndexOutOfBoundsException("getBytes past the end of the packet");
        }
        System.arraycopy(data, index, dst, 0, dst.length);
        return this;
    }

    public int readableBytes() {
        return writeIndex - readIndex;
    }

    private void ensure(int more) {
        if (writeIndex + more > data.length) {
            data = Arrays.copyOf(data, Math.max(data.length * 2, writeIndex + more));
        }
    }

    public PacketByteBuf writeByte(int b) {
        ensure(1);
        data[writeIndex++] = (byte) b;
        return this;
    }

    public byte readByte() {
        if (readIndex >= writeIndex) {
            throw new IndexOutOfBoundsException("read past the end of the packet");
        }
        return data[readIndex++];
    }

    public PacketByteBuf writeBoolean(boolean b) {
        return writeByte(b ? 1 : 0);
    }

    public boolean readBoolean() {
        return readByte() != 0;
    }

    public PacketByteBuf writeInt(int v) {
        for (int shift = 24; shift >= 0; shift -= 8) {
            writeByte(v >>> shift);
        }
        return this;
    }

    public int readInt() {
        int v = 0;
        for (int i = 0; i < 4; i++) {
            v = (v << 8) | (readByte() & 0xFF);
        }
        return v;
    }

    public PacketByteBuf writeLong(long v) {
        for (int shift = 56; shift >= 0; shift -= 8) {
            writeByte((int) (v >>> shift));
        }
        return this;
    }

    public long readLong() {
        long v = 0;
        for (int i = 0; i < 8; i++) {
            v = (v << 8) | (readByte() & 0xFF);
        }
        return v;
    }

    public PacketByteBuf writeDouble(double v) {
        return writeLong(Double.doubleToRawLongBits(v));
    }

    public double readDouble() {
        return Double.longBitsToDouble(readLong());
    }

    public PacketByteBuf writeVarInt(int v) {
        while ((v & ~0x7F) != 0) {
            writeByte((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        return writeByte(v);
    }

    public int readVarInt() {
        int v = 0;
        int shift = 0;
        byte b;
        do {
            b = readByte();
            v |= (b & 0x7F) << shift;
            shift += 7;
            if (shift > 35) {
                throw new IllegalStateException("VarInt too big");
            }
        } while ((b & 0x80) != 0);
        return v;
    }

    public PacketByteBuf writeVarLong(long v) {
        while ((v & ~0x7FL) != 0) {
            writeByte((int) ((v & 0x7F) | 0x80));
            v >>>= 7;
        }
        return writeByte((int) v);
    }

    public long readVarLong() {
        long v = 0;
        int shift = 0;
        byte b;
        do {
            b = readByte();
            v |= (long) (b & 0x7F) << shift;
            shift += 7;
            if (shift > 70) {
                throw new IllegalStateException("VarLong too big");
            }
        } while ((b & 0x80) != 0);
        return v;
    }

    /** A VarInt length, then the bytes (as Minecraft's buffer). */
    public PacketByteBuf writeByteArray(byte[] bytes) {
        writeVarInt(bytes.length);
        ensure(bytes.length);
        System.arraycopy(bytes, 0, data, writeIndex, bytes.length);
        writeIndex += bytes.length;
        return this;
    }

    public byte[] readByteArray(int maxSize) {
        int n = readVarInt();
        if (n < 0 || n > maxSize || n > readableBytes()) {
            throw new IllegalStateException("bad byte array length " + n);
        }
        byte[] out = Arrays.copyOfRange(data, readIndex, readIndex + n);
        readIndex += n;
        return out;
    }

    public PacketByteBuf writeUuid(UUID id) {
        writeLong(id.getMostSignificantBits());
        return writeLong(id.getLeastSignificantBits());
    }

    public UUID readUuid() {
        return new UUID(readLong(), readLong());
    }

    public PacketByteBuf writeString(String s, int maxLength) {
        if (s.length() > maxLength) {
            throw new IllegalArgumentException("String too long (" + s.length() + " > " + maxLength + ")");
        }
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        writeVarInt(bytes.length);
        ensure(bytes.length);
        System.arraycopy(bytes, 0, data, writeIndex, bytes.length);
        writeIndex += bytes.length;
        return this;
    }

    public PacketByteBuf writeString(String s) {
        return writeString(s, 32767);
    }

    public String readString(int maxLength) {
        int n = readVarInt();
        if (n < 0 || n > maxLength * 3 || n > readableBytes()) {
            throw new IllegalStateException("bad string length " + n);
        }
        String s = new String(data, readIndex, n, StandardCharsets.UTF_8);
        readIndex += n;
        if (s.length() > maxLength) {
            throw new IllegalStateException("String too long (" + s.length() + " > " + maxLength + ")");
        }
        return s;
    }

    public String readString() {
        return readString(32767);
    }
}
