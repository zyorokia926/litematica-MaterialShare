package dev.materialshare.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What "update from the schematic" would change: new items, items whose needed count changes, items the schematic no longer has. */
public final class SchematicDiff {
    private SchematicDiff() {
    }

    public enum Kind { ADDED, MORE, LESS, GONE }

    /** {@code before} is 0 for a new item, {@code after} 0 for an item the schematic no longer has (it stays in the project). */
    public record Change(Kind kind, String itemId, int before, int after) {
    }

    /** New items first, then bigger changes first; GONE items last. */
    public static List<Change> of(Project project, Map<String, Integer> wanted) {
        List<Change> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : wanted.entrySet()) {
            Entry have = project.items().get(e.getKey());
            if (have == null) {
                out.add(new Change(Kind.ADDED, e.getKey(), 0, e.getValue()));
            } else if (have.required() != e.getValue()) {
                out.add(new Change(have.required() < e.getValue() ? Kind.MORE : Kind.LESS, e.getKey(), have.required(), e.getValue()));
            }
        }
        for (Map.Entry<String, Entry> e : project.items().entrySet()) {
            if (!wanted.containsKey(e.getKey())) {
                out.add(new Change(Kind.GONE, e.getKey(), e.getValue().required(), 0));
            }
        }
        out.sort((a, b) -> {
            int k = Integer.compare(a.kind().ordinal() == 3 ? 1 : 0, b.kind().ordinal() == 3 ? 1 : 0);
            if (k != 0) {
                return k;
            }
            k = Integer.compare(a.kind() == Kind.ADDED ? 0 : 1, b.kind() == Kind.ADDED ? 0 : 1);
            if (k != 0) {
                return k;
            }
            k = Integer.compare(Math.abs(b.after() - b.before()), Math.abs(a.after() - a.before()));
            return k != 0 ? k : a.itemId().compareTo(b.itemId());
        });
        return out;
    }
}
