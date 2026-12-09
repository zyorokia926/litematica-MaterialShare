package dev.materialshare.common;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Works out the cards of the work plan from what is still missing: what has to be crafted, smelted, cut on the
 * stonecutter, and found, and how many of each. It follows the recipes like {@link Breakdown} (leftovers of a craft are
 * used again, "9 ingots <-> 1 block" is never followed back, nuggets are never used), and adds the furnace and the
 * stonecutter.
 */
public final class TaskPlanner {
    private TaskPlanner() {
    }

    /** A recipe of one station: {@code outputCount} items from the ingredients (item id to count). */
    public record Recipe(Task.Kind kind, int outputCount, Map<String, Integer> ingredients) {
    }

    public interface Recipes {
        /** Every recipe that makes this item, of any station (empty for things that are found). */
        List<Recipe> recipesFor(String itemId);
    }

    /**
     * What is still missing of each item of a project: the needed amount, less what the players collected, less what
     * lies in the storage beyond what was handed in there (handed-in items are already part of the collected counts).
     */
    public static Map<String, Integer> missing(Project project, Map<String, Integer> stock) {
        Map<String, Integer> wanted = new LinkedHashMap<>();
        for (Map.Entry<String, Entry> e : project.items().entrySet()) {
            Entry entry = e.getValue();
            int handed = 0;
            for (int n : entry.delivered().values()) {
                handed += n;
            }
            int extra = Math.max(0, stock.getOrDefault(e.getKey(), 0) - handed);
            long left = (long) entry.required() - entry.collectedTotal() - extra;
            if (left > 0) {
                wanted.put(e.getKey(), (int) Math.min(left, Task.MAX_COUNT));
            }
        }
        return wanted;
    }

    /** What lies in the storage that the project does not need itself: it can be used as an ingredient. */
    public static Map<String, Integer> spare(Project project, Map<String, Integer> stock) {
        Map<String, Integer> spare = new LinkedHashMap<>();
        stock.forEach((id, n) -> {
            if (n > 0 && !project.items().containsKey(id)) {
                spare.put(id, n);
            }
        });
        return spare;
    }

    private static final class Card {
        final Task.Kind kind;
        final String output;
        int count;
        final Map<String, Integer> ingredients = new LinkedHashMap<>();

        Card(Task.Kind kind, String output) {
            this.kind = kind;
            this.output = output;
        }
    }

    /**
     * The cards for {@code wanted} (item id to amount still missing). {@code available} are things already at hand that
     * may be used up as ingredients. The cards come in the order of the work (find, smelt, cut, craft), the biggest
     * first within each kind.
     */
    public static List<Task> plan(Map<String, Integer> wanted, Map<String, Integer> available, Recipes recipes) {
        Map<String, Card> cards = new LinkedHashMap<>();
        Map<String, Integer> leftover = new LinkedHashMap<>(available);
        for (Map.Entry<String, Integer> e : wanted.entrySet()) {
            if (e.getValue() > 0 && Project.isValidItemId(e.getKey())) {
                need(e.getKey(), e.getValue(), new LinkedHashSet<>(), recipes, cards, leftover, 0);
            }
        }
        List<Task> tasks = new ArrayList<>();
        for (Card c : cards.values()) {
            tasks.add(Task.of(c.kind, c.output, c.count, c.ingredients, null, Task.State.TODO));
        }
        tasks.sort(Comparator.comparing(Task::kind).thenComparing(Comparator.comparingInt(Task::count).reversed())
                .thenComparing(Task::output));
        return tasks;
    }

    private static Breakdown.Recipes asBreakdown(Recipes recipes) {
        return id -> recipes.recipesFor(id).stream().map(r -> new Breakdown.Recipe(r.outputCount(), r.ingredients())).toList();
    }

    private static double cost(Recipe r) {
        int sum = 0;
        for (int n : r.ingredients().values()) {
            sum += n;
        }
        return (double) sum / r.outputCount();
    }

    private static boolean fromOre(Recipe r) {
        return r.ingredients().keySet().stream().anyMatch(id -> id.endsWith("_ore"));
    }

    /**
     * The recipe to follow: the first crafting recipe that can be used (as the raw materials map does); the stonecutter
     * when it needs less per piece; the furnace only for what cannot be crafted, preferring raw materials over ores
     * (ores need silk touch).
     */
    static Recipe choose(String item, Set<String> path, Recipes recipes) {
        Breakdown.Recipes plain = asBreakdown(recipes);
        Recipe craft = null;
        Recipe cut = null;
        Recipe smelt = null;
        for (Recipe r : recipes.recipesFor(item)) {
            if (!Breakdown.usable(item, new Breakdown.Recipe(r.outputCount(), r.ingredients()), path, plain)) {
                continue;
            }
            switch (r.kind()) {
                case CRAFT -> {
                    if (craft == null) {
                        craft = r;
                    }
                }
                case CUT -> {
                    if (cut == null || cost(r) < cost(cut)) {
                        cut = r;
                    }
                }
                case SMELT -> {
                    if (smelt == null || (fromOre(smelt) && !fromOre(r))) {
                        smelt = r;
                    }
                }
                default -> {
                }
            }
        }
        if (cut != null && (craft == null || cost(cut) < cost(craft))) {
            return cut;
        }
        return craft != null ? craft : smelt;
    }

    private static void need(String item, int amount, Set<String> path, Recipes recipes, Map<String, Card> cards,
            Map<String, Integer> leftover, int depth) {
        int spare = leftover.getOrDefault(item, 0);
        if (spare > 0) {
            int use = Math.min(spare, amount);
            leftover.put(item, spare - use);
            amount -= use;
        }
        if (amount <= 0) {
            return;
        }
        Recipe chosen = depth < 24 ? choose(item, path, recipes) : null;
        if (chosen == null) {
            cards.computeIfAbsent(Task.key(Task.Kind.GATHER, item), k -> new Card(Task.Kind.GATHER, item)).count += amount;
            return;
        }
        int crafts = (amount + chosen.outputCount() - 1) / chosen.outputCount();
        leftover.merge(item, crafts * chosen.outputCount() - amount, Integer::sum);
        Card card = cards.computeIfAbsent(Task.key(chosen.kind(), item), k -> new Card(chosen.kind(), item));
        card.count += crafts * chosen.outputCount();
        Set<String> deeper = new LinkedHashSet<>(path);
        deeper.add(item);
        for (Map.Entry<String, Integer> ingredient : chosen.ingredients().entrySet()) {
            int n = ingredient.getValue() * crafts;
            card.ingredients.merge(ingredient.getKey(), n, Integer::sum);
            need(ingredient.getKey(), n, deeper, recipes, cards, leftover, depth + 1);
        }
    }
}
