package dev.materialshare.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One card of the work plan: make (or find) {@code count} of {@code output} at one station, from these ingredients.
 * The cards are worked out from what is still missing (see {@link TaskPlanner}); each card can have one player who
 * does it and a state. A card is known by its kind and its output ({@link #key()}), so a new plan keeps who does what.
 */
public record Task(Kind kind, String output, int count, Map<String, Integer> ingredients, UUID assignee, State state) {
    /** Where the work is done. The order is the order of the work: find, smelt, cut, craft. */
    public enum Kind {
        GATHER, SMELT, CUT, CRAFT;

        public static Kind of(int ordinal) {
            Kind[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : GATHER;
        }
    }

    public enum State {
        TODO, DOING, DONE;

        public static State of(int ordinal) {
            State[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : TODO;
        }

        /** The state a click on the card's state button leads to. */
        public State next() {
            return this == TODO ? DOING : this == DOING ? DONE : TODO;
        }
    }

    /** At most this many ingredients per card (a crafting table has nine slots). */
    public static final int MAX_INGREDIENTS = 9;
    public static final int MAX_COUNT = 10_000_000;
    /** One piece of coal smelts eight items. */
    public static final int SMELTS_PER_COAL = 8;

    /** A card with a clean count and at most {@link #MAX_INGREDIENTS} valid ingredients. */
    public static Task of(Kind kind, String output, int count, Map<String, Integer> ingredients, UUID assignee, State state) {
        Map<String, Integer> clean = new LinkedHashMap<>();
        if (ingredients != null) {
            ingredients.forEach((id, n) -> {
                if (n != null && n > 0 && Project.isValidItemId(id) && clean.size() < MAX_INGREDIENTS) {
                    clean.put(id, Math.min(n, MAX_COUNT));
                }
            });
        }
        return new Task(kind == null ? Kind.GATHER : kind, output, Math.max(0, Math.min(count, MAX_COUNT)),
                Map.copyOf(clean), assignee, state == null ? State.TODO : state);
    }

    public String key() {
        return key(kind, output);
    }

    public static String key(Kind kind, String output) {
        return kind.name().toLowerCase(java.util.Locale.ROOT) + ":" + output;
    }

    public boolean valid() {
        return Project.isValidItemId(output) && count > 0;
    }

    /** Pieces of coal a smelting card needs (0 for the other kinds). */
    public int coal() {
        return kind == Kind.SMELT ? (count + SMELTS_PER_COAL - 1) / SMELTS_PER_COAL : 0;
    }

    public Task withAssignee(UUID who) {
        return new Task(kind, output, count, ingredients, who, state);
    }

    public Task withState(State s) {
        return new Task(kind, output, count, ingredients, assignee, s);
    }
}
