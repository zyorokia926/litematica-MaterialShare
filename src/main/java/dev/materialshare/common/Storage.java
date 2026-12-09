package dev.materialshare.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The places where a project keeps its materials: boxes of blocks, and what the chests inside held when the server last
 * looked (kept per chunk, so chunks that are not loaded right now keep their last known contents).
 */
public final class Storage {
    public static final int MAX_AREAS = 16;
    /** A chunk's list stays short even with a chest full of different items. */
    public static final int MAX_KINDS_PER_CHUNK = 300;

    private final List<Area> areas = new ArrayList<>();
    private final Map<String, Map<String, Integer>> chunks = new LinkedHashMap<>();

    public List<Area> areas() {
        return areas;
    }

    public boolean isEmpty() {
        return areas.isEmpty();
    }

    /** False when the box is invalid, the list is full or the same box is already there. */
    public boolean add(Area area) {
        if (!area.valid() || areas.size() >= MAX_AREAS) {
            return false;
        }
        for (Area a : areas) {
            if (a.equals(area)) {
                return false;
            }
        }
        areas.add(area);
        return true;
    }

    /** Takes a box away; what was counted in the chunks stays until the next scan replaces it. */
    public boolean remove(int index) {
        if (index < 0 || index >= areas.size()) {
            return false;
        }
        areas.remove(index);
        chunks.clear();
        return true;
    }

    public boolean contains(String dim, int x, int y, int z) {
        for (Area a : areas) {
            if (a.contains(dim, x, y, z)) {
                return true;
            }
        }
        return false;
    }

    public static String chunkKey(String dim, int chunkX, int chunkZ) {
        return dim + "|" + chunkX + "," + chunkZ;
    }

    /** Replaces what a chunk held. Returns whether that changed anything. */
    public boolean setChunk(String key, Map<String, Integer> counts) {
        Map<String, Integer> before = chunks.get(key);
        if (counts.isEmpty()) {
            if (before == null) {
                return false;
            }
            chunks.remove(key);
            settleLent(fold(before), Map.of());
            return true;
        }
        if (counts.equals(before)) {
            return false;
        }
        chunks.put(key, new LinkedHashMap<>(counts));
        if (before != null) {
            settleLent(fold(before), fold(counts));
        }
        return true;
    }

    /**
     * Items given to another project out of this storage that are still in the chests (item id to count): they are not
     * offered again. Each piece that leaves the chests later settles one of them.
     */
    private final Map<String, Integer> lent = new LinkedHashMap<>();

    public static final int MAX_LENT_KINDS = 300;

    public Map<String, Integer> lent() {
        return lent;
    }

    public int lentOf(String itemId) {
        return lent.getOrDefault(itemId, 0);
    }

    /** Marks pieces as promised to another project (they stay in the chests until somebody takes them out). */
    public void lend(String itemId, int n) {
        if (n <= 0 || itemId == null || itemId.isEmpty() || !lent.containsKey(itemId) && lent.size() >= MAX_LENT_KINDS) {
            return;
        }
        lent.merge(itemId, n, (a, b) -> (int) Math.min((long) a + b, Integer.MAX_VALUE));
    }

    /** Whatever left the chests of one chunk settles what was promised. */
    private void settleLent(Map<String, Integer> before, Map<String, Integer> after) {
        if (lent.isEmpty()) {
            return;
        }
        before.forEach((id, n) -> {
            int gone = n - after.getOrDefault(id, 0);
            if (gone > 0) {
                lent.computeIfPresent(id, (k, v) -> v - gone > 0 ? v - gone : null);
            }
        });
    }

    private static Map<String, Integer> fold(Map<String, Integer> counts) {
        Map<String, Integer> total = new LinkedHashMap<>();
        counts.forEach((id, n) -> total.merge(id.startsWith(INSIDE) ? id.substring(INSIDE.length()) : id, n, Integer::sum));
        return total;
    }

    public Map<String, Map<String, Integer>> chunks() {
        return chunks;
    }

    /** What is kept inside shulker boxes and bundles is stored under the item id with this prefix. */
    public static final String INSIDE = "@box:";

    /** Everything in all the boxes, per item (what is inside shulker boxes included). */
    public Map<String, Integer> totals() {
        Map<String, Integer> total = new LinkedHashMap<>();
        for (Map<String, Integer> counts : chunks.values()) {
            counts.forEach((id, n) -> total.merge(id.startsWith(INSIDE) ? id.substring(INSIDE.length()) : id, n, Integer::sum));
        }
        return total;
    }

    /** The part of {@link #totals()} that lies inside shulker boxes and bundles. */
    public Map<String, Integer> insideTotals() {
        Map<String, Integer> total = new LinkedHashMap<>();
        for (Map<String, Integer> counts : chunks.values()) {
            counts.forEach((id, n) -> {
                if (id.startsWith(INSIDE)) {
                    total.merge(id.substring(INSIDE.length()), n, Integer::sum);
                }
            });
        }
        return total;
    }

    public Storage copy() {
        Storage copy = new Storage();
        copy.areas.addAll(areas);
        chunks.forEach((k, v) -> copy.chunks.put(k, new LinkedHashMap<>(v)));
        copy.lent.putAll(lent);
        return copy;
    }
}
