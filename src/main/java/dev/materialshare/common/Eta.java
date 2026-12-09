package dev.materialshare.common;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * When a project will be complete at the pace of the last days: the pieces collected over the last {@link #WINDOW}
 * (or since the record began, if that is shorter, but at least {@link #MIN_WINDOW}) give a rate per day; what is left
 * divided by that rate gives the day.
 */
public final class Eta {
    public static final long WINDOW = 7 * Timeline.DAY;
    public static final long MIN_WINDOW = Timeline.HOUR;

    /** @param perDay pieces per day; {@code at} the expected time of completion, 0 when unknown (no pace, or done) */
    public record Guess(int perDay, long at) {
        public static final Guess NONE = new Guess(0, 0);

        public boolean known() {
            return at > 0;
        }
    }

    private Eta() {
    }

    public static Guess of(Project project, Timeline timeline, long now) {
        int left = 0;
        for (Entry e : project.items().values()) {
            left += Math.max(0, e.required() - e.collectedTotal());
        }
        if (left == 0 || timeline == null || timeline.isEmpty()) {
            return Guess.NONE;
        }
        List<Timeline.Point> points = timeline.points();
        long start = Math.max(now - WINDOW, points.get(0).time());
        long span = now - start;
        if (span < MIN_WINDOW) {
            return Guess.NONE;
        }
        long before = counted(project, Timeline.at(points, start));
        long after = counted(project, Timeline.at(points, now));
        long gained = after - before;
        if (gained <= 0) {
            return Guess.NONE;
        }
        double perMs = (double) gained / span;
        long at = now + (long) Math.ceil(left / perMs);
        int perDay = (int) Math.min(Integer.MAX_VALUE, Math.round(perMs * Timeline.DAY));
        return new Guess(Math.max(1, perDay), at);
    }

    /** Collected pieces at a moment, each item counted up to what it needs (more of one item does not finish another). */
    private static long counted(Project project, Map<String, Map<UUID, Integer>> values) {
        long sum = 0;
        for (Map.Entry<String, Map<UUID, Integer>> item : values.entrySet()) {
            Entry e = project.items().get(item.getKey());
            if (e == null) {
                continue;
            }
            long n = 0;
            for (Map.Entry<UUID, Integer> v : item.getValue().entrySet()) {
                if (!Timeline.PLACED.equals(v.getKey())) {
                    n += v.getValue();
                }
            }
            sum += Math.min(n, e.required());
        }
        return sum;
    }
}
