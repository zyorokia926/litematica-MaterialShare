package dev.materialshare.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A packet longer than one plugin message may be (Bukkit: 32766 bytes) travels in pieces ({@link Packets#PART}): the
 * Paper plugin splits it, the client puts the pieces together again and handles the packet as if it came whole.
 */
public final class Parts {
    /** Bytes of the packet in one piece (the piece's own header stays far below the rest of the 32766). */
    public static final int SIZE = 30000;
    /** At most this many pieces for one packet (about 1.9 MB, more than the largest project needs). */
    public static final int MAX_COUNT = 64;
    /** Packets being put together at the same time (an unfinished one is dropped when more arrive). */
    public static final int MAX_PENDING = 8;

    public record Part(String channel, int id, int index, int count, byte[] bytes) {
    }

    private record Pending(byte[][] pieces, int[] have) {
    }

    private final Map<String, Pending> pending = new LinkedHashMap<>();

    /** The pieces of {@code data}, each at most {@link #SIZE} bytes (none for more than {@link #MAX_COUNT}). */
    public static List<byte[]> split(byte[] data) {
        List<byte[]> out = new ArrayList<>();
        for (int from = 0; from < data.length; from += SIZE) {
            out.add(Arrays.copyOfRange(data, from, Math.min(data.length, from + SIZE)));
        }
        return out.size() > MAX_COUNT ? List.of() : out;
    }

    /** Takes one piece; gives the whole packet when this was its last missing piece. */
    public synchronized Optional<byte[]> add(Part part) {
        if (part.count() < 1 || part.count() > MAX_COUNT || part.index() < 0 || part.index() >= part.count()
                || part.bytes().length > SIZE) {
            return Optional.empty();
        }
        String key = part.channel() + "#" + part.id();
        Pending p = pending.get(key);
        if (p == null || p.pieces().length != part.count()) {
            pending.remove(key);
            p = new Pending(new byte[part.count()][], new int[1]);
            pending.put(key, p);
            Iterator<String> oldest = pending.keySet().iterator();
            while (pending.size() > MAX_PENDING && oldest.hasNext()) {
                oldest.next();
                oldest.remove();
            }
        }
        if (p.pieces()[part.index()] == null) {
            p.pieces()[part.index()] = part.bytes();
            p.have()[0]++;
        }
        if (p.have()[0] < part.count()) {
            return Optional.empty();
        }
        pending.remove(key);
        int length = 0;
        for (byte[] b : p.pieces()) {
            length += b.length;
        }
        byte[] whole = new byte[length];
        int at = 0;
        for (byte[] b : p.pieces()) {
            System.arraycopy(b, 0, whole, at, b.length);
            at += b.length;
        }
        return Optional.of(whole);
    }

    public synchronized void clear() {
        pending.clear();
    }
}
