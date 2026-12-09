package dev.materialshare.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The record of progress of one project for the replay: a point each time the collected count of a person for an item
 * (or the placed count of an item, {@link #PLACED}) changed. At most {@link #MAX} points; older points are thinned out
 * (older than a day: one per hour, older than 30 days: one per day, for each item and person).
 */
public final class Timeline {
    public static final int MAX = 20_000;
    /** The "person" of the placed counts. */
    public static final UUID PLACED = new UUID(0L, 0L);
    static final long HOUR = 3_600_000L;
    static final long DAY = 24 * HOUR;

    public record Point(long time, String item, UUID who, int value) {
    }

    private final List<Point> points = new ArrayList<>();
    /** The last value of each item and person, so only changes are written down. */
    private final Map<String, Integer> last = new HashMap<>();
    /** The people seen collecting each item. */
    private final Map<String, Set<UUID>> known = new HashMap<>();

    public List<Point> points() {
        return points;
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }

    private static String key(String item, UUID who) {
        return item + "|" + who;
    }

    /** Writes a value down when it differs from the last one of that item and person. Returns whether it did. */
    public boolean record(long time, String item, UUID who, int value) {
        String k = key(item, who);
        Integer before = last.get(k);
        if (before != null && before == value) {
            return false;
        }
        if (before == null && value == 0) {
            last.put(k, 0);
            return false; // nothing to show for an item nobody started
        }
        if (!points.isEmpty() && time < points.get(points.size() - 1).time()) {
            time = points.get(points.size() - 1).time(); // the clock went back: keep the order
        }
        last.put(k, value);
        points.add(new Point(time, item, who, value));
        if (!PLACED.equals(who) && value > 0) {
            known.computeIfAbsent(item, x -> new HashSet<>()).add(who);
        }
        if (points.size() > MAX) {
            thin(time);
            while (points.size() > MAX) {
                points.remove(0);
            }
        }
        return true;
    }

    /** Loaded points: kept as they are (in time order). */
    public void add(Point p) {
        points.add(p);
        last.put(key(p.item(), p.who()), p.value());
        if (!PLACED.equals(p.who()) && p.value() > 0) {
            known.computeIfAbsent(p.item(), k -> new HashSet<>()).add(p.who());
        }
    }

    /** Keeps one point per hour (older than a day) or per day (older than 30 days) for each item and person: the last. */
    public void thin(long now) {
        Set<String> seen = new HashSet<>();
        List<Point> kept = new ArrayList<>(points.size());
        for (int i = points.size() - 1; i >= 0; i--) {
            Point p = points.get(i);
            long age = now - p.time();
            String bucket = age > 30 * DAY ? "d" + p.time() / DAY : age > DAY ? "h" + p.time() / HOUR : null;
            if (bucket == null || seen.add(key(p.item(), p.who()) + "|" + bucket)) {
                kept.add(p);
            }
        }
        java.util.Collections.reverse(kept);
        points.clear();
        points.addAll(kept);
    }

    /** The values at a time: item to (person to value), {@link #PLACED} for the placed count. */
    public static Map<String, Map<UUID, Integer>> at(List<Point> points, long time) {
        Map<String, Map<UUID, Integer>> out = new LinkedHashMap<>();
        for (Point p : points) {
            if (p.time() > time) {
                break;
            }
            out.computeIfAbsent(p.item(), k -> new LinkedHashMap<>()).put(p.who(), p.value());
        }
        return out;
    }

    /** Collected (not placed) pieces of each person at a time, over all items. */
    public static Map<UUID, Long> byPerson(Map<String, Map<UUID, Integer>> values) {
        Map<UUID, Long> out = new LinkedHashMap<>();
        values.values().forEach(m -> m.forEach((who, n) -> {
            if (!PLACED.equals(who)) {
                out.merge(who, (long) n, Long::sum);
            }
        }));
        return out;
    }

    /**
     * Writes down what changed in a project since the last look: the collected count of every person for every item and
     * the placed count of every item. A project without a record starts from the collected counts in its history.
     */
    public boolean sample(Project project, long now) {
        int[] changed = {0};
        if (points.isEmpty() && last.isEmpty()) { // (the people of the history are known after this too)
            List<History.Event> events = new ArrayList<>(project.history().events());
            events.sort(java.util.Comparator.comparingLong(History.Event::time));
            for (History.Event e : events) {
                if (e.kind() == History.Kind.COLLECTED && project.items().containsKey(e.itemId()) && e.time() < now) {
                    changed[0] += record(e.time(), e.itemId(), e.target() != null ? e.target() : e.actor(), e.value()) ? 1 : 0;
                }
            }
        }
        Map<String, Integer> placed = project.placedTotals();
        project.items().forEach((item, entry) -> {
            entry.claims().forEach((who, n) -> {
                changed[0] += record(now, item, who, n) ? 1 : 0;
                known.computeIfAbsent(item, k -> new HashSet<>()).add(who);
            });
            Set<UUID> gone = known.getOrDefault(item, Set.of());
            for (UUID who : new ArrayList<>(gone)) {
                if (!entry.claims().containsKey(who)) {
                    changed[0] += record(now, item, who, 0) ? 1 : 0; // gave the item up
                    gone.remove(who);
                }
            }
            changed[0] += record(now, item, PLACED, placed.getOrDefault(item, 0)) ? 1 : 0;
        });
        return changed[0] > 0;
    }
}
