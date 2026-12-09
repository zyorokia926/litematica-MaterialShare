package dev.materialshare.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The work plan of a project: its cards, shared by everybody. A new plan keeps who does which card and its state. */
public final class Tasks {
    /** Cards per project. */
    public static final int MAX = 300;

    private final List<Task> cards = new ArrayList<>();

    public List<Task> cards() {
        return Collections.unmodifiableList(cards);
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }

    public Optional<Task> get(String key) {
        return cards.stream().filter(t -> t.key().equals(key)).findFirst();
    }

    /**
     * Puts a new plan in place. A card for the same thing as before (same kind, same output) keeps its player and its
     * state; only the amounts and ingredients are new. Invalid cards and repeats are dropped, and at most {@link #MAX}
     * are kept. Returns how many cards there are now.
     */
    public int replace(List<Task> fresh) {
        Map<String, Task> before = new LinkedHashMap<>();
        cards.forEach(t -> before.put(t.key(), t));
        Map<String, Task> next = new LinkedHashMap<>();
        for (Task t : fresh) {
            if (next.size() >= MAX) {
                break;
            }
            if (!t.valid() || next.containsKey(t.key())) {
                continue;
            }
            Task old = before.get(t.key());
            next.put(t.key(), old == null ? t.withAssignee(null).withState(Task.State.TODO)
                    : t.withAssignee(old.assignee()).withState(old.state()));
        }
        cards.clear();
        cards.addAll(next.values());
        return cards.size();
    }

    /** Puts cards back exactly as they were saved (players and states included). */
    public void load(List<Task> saved) {
        cards.clear();
        for (Task t : saved) {
            if (cards.size() < MAX && t.valid() && get(t.key()).isEmpty()) {
                cards.add(t);
            }
        }
    }

    /** Gives a card to a player (null: to nobody). False when nothing changed. */
    public boolean assign(String key, UUID who) {
        for (int i = 0; i < cards.size(); i++) {
            Task t = cards.get(i);
            if (t.key().equals(key)) {
                if (java.util.Objects.equals(t.assignee(), who)) {
                    return false;
                }
                cards.set(i, t.withAssignee(who));
                return true;
            }
        }
        return false;
    }

    public boolean setState(String key, Task.State state) {
        for (int i = 0; i < cards.size(); i++) {
            Task t = cards.get(i);
            if (t.key().equals(key)) {
                if (t.state() == state) {
                    return false;
                }
                cards.set(i, t.withState(state));
                return true;
            }
        }
        return false;
    }

    public void clear() {
        cards.clear();
    }

    /** How many cards are in each state. */
    public int count(Task.State state) {
        return (int) cards.stream().filter(t -> t.state() == state).count();
    }

    /** The cards of one player that are not done yet. */
    public List<Task> openFor(UUID who) {
        List<Task> mine = new ArrayList<>();
        for (Task t : cards) {
            if (who != null && who.equals(t.assignee()) && t.state() != Task.State.DONE) {
                mine.add(t);
            }
        }
        return mine;
    }
}
