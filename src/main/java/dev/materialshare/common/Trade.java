package dev.materialshare.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sharing materials between the projects of a server: what one project has to spare (the spare items its players
 * offer, and what lies in its storage beyond what it needs) is matched with what another project still misses. A player
 * only sees the projects they take part in, on both sides; archived projects are left out.
 */
public final class Trade {
    /** A player sees this many proposals at most. */
    public static final int MAX = 200;

    private Trade() {
    }

    /**
     * {@code from} can give {@code spare} pieces of an item that {@code to} misses ({@code missing} pieces).
     * {@code source} is the player who offered them, or null for the storage of {@code from}.
     */
    public record Proposal(String from, String itemId, UUID source, int spare, String to, int missing) {
        public boolean fromStorage() {
            return source == null;
        }
    }

    /**
     * What lies in a project's storage beyond what it still needs: the stock, less what was promised to other projects,
     * less what the project still misses after the counts of what its players hold (collected but not handed in).
     * Every piece of an item the project does not use at all is spare.
     */
    public static int storageSpare(Project project, String itemId, Map<String, Integer> stock) {
        long have = (long) stock.getOrDefault(itemId, 0) - project.storage().lentOf(itemId);
        Entry entry = project.items().get(itemId);
        if (entry != null) {
            long held = (long) entry.collectedTotal() - entry.deliveredTotal();
            have -= Math.max(0, entry.required() - Math.max(0, held));
        }
        return (int) Math.max(0, Math.min(have, Integer.MAX_VALUE));
    }

    /** Every proposal a player may see, those for {@code first} (the project they have open) at the top. */
    public static List<Proposal> find(Collection<Project> all, UUID viewer, String first) {
        List<Project> mine = new ArrayList<>();
        for (Project p : all) {
            if (!p.archived() && WebReport.takesPart(p, viewer)) {
                mine.add(p);
            }
        }
        Map<String, Map<String, Integer>> stocks = new LinkedHashMap<>();
        Map<String, Map<String, Integer>> missing = new LinkedHashMap<>();
        for (Project p : mine) {
            Map<String, Integer> stock = p.storage().totals();
            stocks.put(p.name(), stock);
            missing.put(p.name(), TaskPlanner.missing(p, stock));
        }
        List<Proposal> out = new ArrayList<>();
        for (Project to : mine) {
            Map<String, Integer> wanted = missing.get(to.name());
            for (Map.Entry<String, Integer> w : wanted.entrySet()) {
                for (Project from : mine) {
                    if (from == to) {
                        continue;
                    }
                    Map<UUID, Integer> offers = from.surplus().get(w.getKey());
                    if (offers != null) {
                        offers.forEach((who, n) -> {
                            if (n > 0) {
                                out.add(new Proposal(from.name(), w.getKey(), who, n, to.name(), w.getValue()));
                            }
                        });
                    }
                    int spare = storageSpare(from, w.getKey(), stocks.get(from.name()));
                    if (spare > 0) {
                        out.add(new Proposal(from.name(), w.getKey(), null, spare, to.name(), w.getValue()));
                    }
                }
            }
        }
        out.sort(Comparator.comparing((Proposal p) -> !p.to().equals(first)).thenComparing(Proposal::to)
                .thenComparing(Proposal::itemId).thenComparing(Proposal::from).thenComparing(Proposal::fromStorage));
        return out.size() > MAX ? new ArrayList<>(out.subList(0, MAX)) : out;
    }

    /**
     * {@code taker} takes up to {@code n} pieces of an item from {@code from} (the offer of {@code source}, or its storage
     * when null) for {@code to}: they are added to the taker's collected count in {@code to} (the taker is assigned to the
     * item if they were not), and taken off the offer, or marked as promised in the storage. Never more than is spare and
     * still missing. Returns how many pieces moved (0: nothing changed).
     */
    public static int take(Project from, Project to, String itemId, UUID source, UUID taker, int n) {
        if (from == to || n <= 0 || from.archived() || to.archived()) {
            return 0;
        }
        Entry entry = to.items().get(itemId);
        if (entry == null) {
            return 0;
        }
        int spare;
        if (source == null) {
            spare = storageSpare(from, itemId, from.storage().totals());
        } else {
            spare = from.surplus().getOrDefault(itemId, Map.of()).getOrDefault(source, 0);
        }
        int missing = TaskPlanner.missing(to, to.storage().totals()).getOrDefault(itemId, 0);
        int moved = Math.min(n, Math.min(spare, missing));
        if (moved <= 0) {
            return 0;
        }
        if (!entry.claims().containsKey(taker) && !to.setClaim(taker, itemId, true)) {
            return 0; // too many people on the item already
        }
        to.setCollected(taker, itemId, entry.claims().get(taker) + moved);
        if (source == null) {
            from.storage().lend(itemId, moved);
        } else {
            from.takeSurplus(source, itemId, moved);
        }
        return moved;
    }
}
