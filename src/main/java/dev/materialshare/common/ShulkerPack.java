package dev.materialshare.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * How counts of items fill shulker boxes (27 slots each): the biggest counts first, one stack per slot, an item that
 * does not fit goes on in the next box. Used for "pack into shulker boxes" lists.
 */
public final class ShulkerPack {
    public static final int SLOTS = 27;

    private ShulkerPack() {
    }

    /** One box: item to count (in the order they go in) and the slots it uses. */
    public record Box(int number, Map<String, Integer> items, int slots) {
    }

    public static List<Box> pack(Map<String, Integer> counts, ToIntFunction<String> stackSize) {
        List<Map.Entry<String, Integer>> order = new ArrayList<>(counts.entrySet());
        order.removeIf(e -> e.getValue() == null || e.getValue() <= 0);
        order.sort((a, b) -> {
            int c = Integer.compare(b.getValue(), a.getValue());
            return c != 0 ? c : a.getKey().compareTo(b.getKey());
        });
        List<Box> boxes = new ArrayList<>();
        Map<String, Integer> current = new LinkedHashMap<>();
        int used = 0;
        for (Map.Entry<String, Integer> e : order) {
            int stack = Math.max(1, stackSize.applyAsInt(e.getKey()));
            int left = e.getValue();
            while (left > 0) {
                if (used == SLOTS) {
                    boxes.add(new Box(boxes.size() + 1, current, used));
                    current = new LinkedHashMap<>();
                    used = 0;
                }
                int slotsFree = SLOTS - used;
                int put = (int) Math.min((long) left, (long) slotsFree * stack);
                current.merge(e.getKey(), put, Integer::sum);
                used += (put + stack - 1) / stack;
                left -= put;
            }
        }
        if (used > 0) {
            boxes.add(new Box(boxes.size() + 1, current, used));
        }
        return boxes;
    }
}
