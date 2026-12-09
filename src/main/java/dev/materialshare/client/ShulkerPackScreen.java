package dev.materialshare.client;

import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import dev.materialshare.common.ShulkerPack;
import dev.materialshare.common.Stacks;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.screen.Screen;

/**
 * "Pack into shulker boxes": what is left to collect (your own items, or everything the project misses) laid out box by
 * box, 27 slots each, so a trip to the storage or the mine can be planned in boxes.
 */
class ShulkerPackScreen extends SearchListScreen<ShulkerPack.Box> {
    /** True: everything the project misses; false: only what you collect. Kept while the game runs. */
    static boolean everything;

    private final String project;

    ShulkerPackScreen(Screen parent, String project, int page, String query) {
        super(Lang.t("shulker.title", UiText.escapeFormat(project)), parent, page, query);
        this.project = project;
    }

    /** What is left of each item: of the items you collect, or of all of them. */
    static Map<String, Integer> leftOf(Project p, UUID self, boolean everything) {
        Map<String, Integer> left = new LinkedHashMap<>();
        for (Map.Entry<String, Entry> item : p.items().entrySet()) {
            Entry e = item.getValue();
            int n = e.required() - e.collectedTotal();
            if (n > 0 && (everything || (self != null && e.claims().containsKey(self)))) {
                left.put(item.getKey(), n);
            }
        }
        return left;
    }

    @Override
    List<ShulkerPack.Box> candidates() {
        Project p = ClientProjectCache.get(project).orElse(null);
        if (p == null) {
            return List.of();
        }
        return ShulkerPack.pack(leftOf(p, RowOverlay.selfId(), everything), RecipeAdapter::stackSize);
    }

    @Override
    String nameOf(ShulkerPack.Box box) {
        return Lang.t("shulker.box", box.number(), box.slots());
    }

    @Override
    String detailOf(ShulkerPack.Box box) {
        StringBuilder s = new StringBuilder();
        for (Map.Entry<String, Integer> e : box.items().entrySet()) {
            if (s.length() > 0) {
                s.append("§7, §r");
            }
            String stacks = Stacks.format(e.getValue(), RecipeAdapter.stackSize(e.getKey()), Lang.TRANSLATOR);
            s.append(UiText.escapeFormat(UiText.itemName(e.getKey()))).append(" §e×").append(e.getValue())
                    .append(stacks.isEmpty() ? "" : " §7(" + stacks + ")").append("§r");
        }
        return s.toString();
    }

    @Override
    List<Act<ShulkerPack.Box>> actionsFor(ShulkerPack.Box box) {
        return List.of();
    }

    @Override
    List<Head> headerButtons() {
        return List.of(new Head("§e" + (everything ? Lang.t("shulker.mode.all") : Lang.t("shulker.mode.mine")),
                Lang.t("shulker.mode.tip"), () -> {
                    everything = !everything;
                    openGui(reopen(0, query));
                }));
    }

    @Override
    String helpText() {
        return Lang.t("shulker.help");
    }

    @Override
    String emptyText() {
        return Lang.t("shulker.empty");
    }

    @Override
    SearchListScreen<ShulkerPack.Box> reopen(int page, String query) {
        return new ShulkerPackScreen(getParent(), project, page, query);
    }
}
