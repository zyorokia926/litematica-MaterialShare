package dev.materialshare.common;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A player's own adjustments of the crafting breakdown of one project: items to leave out (not counted, not broken
 * down), how many copies of the build to plan for, and which item to use where a recipe takes any of several (any
 * planks). Kept on the player's computer.
 */
public final class BreakdownOptions {
    public static final int[] TIMES = {1, 2, 3, 4, 5, 10, 20, 50, 100};

    public final Set<String> ignored = new LinkedHashSet<>();
    /** The first item a recipe slot accepts (the key of the group) to the item chosen for it. */
    public final Map<String, String> choices = new LinkedHashMap<>();
    public int times = 1;

    public boolean isDefault() {
        return ignored.isEmpty() && choices.isEmpty() && times == 1;
    }

    public int nextTimes() {
        for (int t : TIMES) {
            if (t > times) {
                return t;
            }
        }
        return 1;
    }

    /** The wanted amounts times the copies, without the items left out. */
    public Map<String, Integer> scale(Map<String, Integer> wanted) {
        Map<String, Integer> out = new LinkedHashMap<>();
        int t = Math.max(1, Math.min(100, times));
        wanted.forEach((id, n) -> {
            if (!ignored.contains(id)) {
                out.put(id, (int) Math.min(Integer.MAX_VALUE, (long) n * t));
            }
        });
        return out;
    }

    /** Items left out are not broken down (they end the chain). */
    public Breakdown.Recipes wrap(Breakdown.Recipes recipes) {
        return id -> ignored.contains(id) ? List.of() : recipes.recipesFor(id);
    }

    /** The totals without the items left out. */
    public Map<String, Integer> strip(Map<String, Integer> raw) {
        Map<String, Integer> out = new LinkedHashMap<>(raw);
        out.keySet().removeAll(ignored);
        return out;
    }

    /** The item to use in a slot that takes any of {@code options}: the chosen one, else the preferred, else the first. */
    public String pick(List<String> options, Set<String> preferred) {
        if (options.isEmpty()) {
            return null;
        }
        String chosen = choices.get(options.get(0));
        if (chosen != null && options.contains(chosen)) {
            return chosen;
        }
        for (String o : options) {
            if (preferred.contains(o)) {
                return o;
            }
        }
        return options.get(0);
    }

    /** Moves the choice of a group to its next item (back to "automatic" after the last). */
    public void cycle(List<String> options) {
        String key = options.get(0);
        String now = choices.get(key);
        int i = now == null ? -1 : options.indexOf(now);
        if (i + 1 >= options.size()) {
            choices.remove(key);
        } else {
            choices.put(key, options.get(i + 1));
        }
    }
}
