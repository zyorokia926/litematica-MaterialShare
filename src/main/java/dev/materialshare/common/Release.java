package dev.materialshare.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Assignments that went stale: a person who did nothing in a project for some days, or whose deadline for an item has
 * passed, is taken off the items where they collected nothing yet (what they did collect stays theirs).
 */
public final class Release {
    public static final long DAY = 24 * 3_600_000L;
    public static final int[] DAY_CHOICES = {0, 1, 3, 7, 14, 30};

    /** @param days the idle days that caused it, or 0 for a deadline */
    public record Drop(String item, UUID who, int days) {
    }

    private Release() {
    }

    public static String key(String item, UUID who) {
        return item + "|" + who;
    }

    /** The last time each person did something in the project (its activity), or was the target of something (its history). */
    public static Map<UUID, Long> lastActive(Project project) {
        Map<UUID, Long> out = new HashMap<>(project.activity());
        for (History.Event e : project.history().events()) {
            if (e.actor() != null) {
                out.merge(e.actor(), e.time(), Math::max);
            }
            if (e.target() != null) {
                out.merge(e.target(), e.time(), Math::max);
            }
        }
        return out;
    }

    /**
     * What to drop now. A person never seen in the history is left alone (nothing to measure from). {@code deadlines}
     * maps {@link #key} to a time.
     */
    public static List<Drop> due(Project project, int idleDays, Map<String, Long> deadlines, long now) {
        List<Drop> out = new ArrayList<>();
        Map<UUID, Long> last = idleDays > 0 ? lastActive(project) : Map.of();
        for (Map.Entry<String, Entry> item : project.items().entrySet()) {
            for (Map.Entry<UUID, Integer> claim : item.getValue().claims().entrySet()) {
                if (claim.getValue() > 0) {
                    continue;
                }
                UUID who = claim.getKey();
                Long deadline = deadlines.get(key(item.getKey(), who));
                if (deadline != null && deadline > 0 && now > deadline) {
                    out.add(new Drop(item.getKey(), who, 0));
                    continue;
                }
                Long seen = last.get(who);
                if (idleDays > 0 && seen != null && now - seen > idleDays * DAY) {
                    out.add(new Drop(item.getKey(), who, idleDays));
                }
            }
        }
        return out;
    }

    public static int nextDays(int days) {
        for (int d : DAY_CHOICES) {
            if (d > days) {
                return d;
            }
        }
        return -1; // back to the server's setting
    }
}
