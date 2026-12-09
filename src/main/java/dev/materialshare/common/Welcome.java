package dev.materialshare.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * "While you were away": what happened in each project since a player was last on the server, for a short summary
 * when they come back. Only projects where something happened (or that wait for the player) are listed.
 */
public final class Welcome {
    /** Shorter absences are not worth a summary. */
    public static final long MIN_AWAY_MS = 30 * 60_000L;
    public static final int MAX_LINES = 8;

    private Welcome() {
    }

    /**
     * @param people     how many others did something
     * @param collected  pieces collected meanwhile (by everybody)
     * @param itemsDone  items that are complete now and were changed meanwhile
     * @param finished   the project is complete now
     * @param myTasks    work cards given to the player that are not done
     * @param myLeft     what is still left of the player's own items
     */
    public record Line(String project, int people, int collected, int itemsDone, boolean finished, int myTasks, int myLeft) {
    }

    public static List<Line> of(Collection<Project> projects, Function<String, Timeline> timelines, UUID player, long since) {
        List<Line> out = new ArrayList<>();
        for (Project p : projects) {
            if (p.archived()) {
                continue;
            }
            Set<UUID> others = new HashSet<>();
            Set<String> touched = new HashSet<>();
            for (History.Event e : p.history().events()) {
                if (e.time() > since && e.actor() != null && !e.actor().equals(player)) {
                    others.add(e.actor());
                    if (e.itemId() != null && !e.itemId().isEmpty()) {
                        touched.add(e.itemId());
                    }
                }
            }
            int collected = collectedSince(timelines.apply(p.name()), since);
            int itemsDone = 0;
            int myLeft = 0;
            for (Map.Entry<String, Entry> item : p.items().entrySet()) {
                Entry e = item.getValue();
                if (e.collectedTotal() >= e.required() && touched.contains(item.getKey())) {
                    itemsDone++;
                }
                if (e.claims().containsKey(player)) {
                    myLeft += Math.max(0, e.required() - e.collectedTotal());
                }
            }
            int myTasks = (int) p.tasks().cards().stream()
                    .filter(t -> player.equals(t.assignee()) && t.state() != Task.State.DONE).count();
            if (others.isEmpty() && collected == 0 && myTasks == 0) {
                continue;
            }
            out.add(new Line(p.name(), others.size(), collected, itemsDone, p.isComplete() && !others.isEmpty(), myTasks, myLeft));
        }
        out.sort((a, b) -> Integer.compare(b.collected() + b.people() * 1000, a.collected() + a.people() * 1000));
        return out.size() > MAX_LINES ? out.subList(0, MAX_LINES) : out;
    }

    /** How much the collected counts grew after {@code since}, from the record of progress (placed counts left out). */
    static int collectedSince(Timeline t, long since) {
        if (t == null) {
            return 0;
        }
        Map<String, Integer> before = new HashMap<>();
        Map<String, Integer> now = new HashMap<>();
        for (Timeline.Point p : t.points()) {
            if (Timeline.PLACED.equals(p.who())) {
                continue;
            }
            String k = p.item() + "|" + p.who();
            if (p.time() <= since) {
                before.put(k, p.value());
            }
            now.put(k, p.value());
        }
        int sum = 0;
        for (Map.Entry<String, Integer> e : now.entrySet()) {
            sum += Math.max(0, e.getValue() - before.getOrDefault(e.getKey(), 0));
        }
        return sum;
    }
}
