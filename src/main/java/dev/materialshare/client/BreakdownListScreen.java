package dev.materialshare.client;

import dev.materialshare.common.Breakdown;
import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import dev.materialshare.common.Stacks;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screen.Screen;

/** The raw materials behind a project's finished items, worked out from the game's crafting recipes. */
class BreakdownListScreen extends SearchListScreen<Map.Entry<String, Integer>> {
    private final String project;

    BreakdownListScreen(Screen parent, String project, int page, String query) {
        super(Lang.t("breakdown.title", UiText.escapeFormat(project)), parent, page, query);
        this.project = project;
    }

    private Map<String, Integer> wanted() {
        Map<String, Integer> wanted = new LinkedHashMap<>();
        for (Project p : ClientProjectCache.projects()) {
            if (p.name().equals(project)) {
                for (Map.Entry<String, Entry> item : p.items().entrySet()) {
                    Entry e = item.getValue();
                    int amount = BreakdownScreen.remainingOnly ? e.required() - e.collectedTotal() : e.required();
                    if (amount > 0) {
                        wanted.put(item.getKey(), amount);
                    }
                }
            }
        }
        return BreakdownPrefs.of(project).scale(wanted);
    }

    private Map<String, Integer> totals() {
        Map<String, Integer> wanted = wanted();
        var options = BreakdownPrefs.of(project);
        return options.strip(Breakdown.expand(wanted, RecipeAdapter.recipes(wanted.keySet(), options)));
    }

    @Override
    List<Map.Entry<String, Integer>> candidates() {
        List<Map.Entry<String, Integer>> rows = new java.util.ArrayList<>(Breakdown.sorted(totals()));
        for (String ignored : BreakdownPrefs.of(project).ignored) {
            rows.add(Map.entry(ignored, 0)); // listed last, to bring them back
        }
        return rows;
    }

    private boolean ignored(Map.Entry<String, Integer> e) {
        return BreakdownPrefs.of(project).ignored.contains(e.getKey());
    }

    @Override
    String nameOf(Map.Entry<String, Integer> e) {
        return UiText.itemName(e.getKey());
    }

    @Override
    String detailOf(Map.Entry<String, Integer> e) {
        if (ignored(e)) {
            return "§8" + Lang.t("breakdown.ignored");
        }
        java.util.List<String> ways = dev.materialshare.common.Acquire.texts(e.getKey(), Lang.TRANSLATOR, UiText::itemName);
        int stack = RecipeAdapter.stackSize(e.getKey());
        String stacks = Stacks.format(e.getValue(), stack, Lang.TRANSLATOR);
        double boxes = Stacks.shulkers(e.getValue(), stack);
        return String.valueOf(e.getValue()) + (stacks.isEmpty() ? "" : "  (" + stacks + ")")
                + (boxes > 0 ? "  ·  " + Lang.t("row.shulker", boxes) : "")
                + (ways.isEmpty() ? "" : "  ·  §7" + Lang.t("acquire.title") + " " + String.join(" / ", ways));
    }

    @Override
    List<Act<Map.Entry<String, Integer>>> actionsFor(Map.Entry<String, Integer> e) {
        List<Act<Map.Entry<String, Integer>>> acts = new java.util.ArrayList<>();
        if (ignored(e)) {
            acts.add(new Act<>(Lang.t("breakdown.unignore"), Lang.t("breakdown.unignore.tip"), x -> toggleIgnore(x.getKey())));
        } else {
            acts.add(new Act<>(Lang.t("breakdown.ignore"), Lang.t("breakdown.ignore.tip"), x -> toggleIgnore(x.getKey())));
        }
        if (RecipeViewers.available()) {
            acts.add(new Act<>(Lang.t("recipe.show"), Lang.t("recipe.show.tip"), x -> RecipeViewers.showOrSay(x.getKey())));
        }
        return acts;
    }

    private void toggleIgnore(String item) {
        var options = BreakdownPrefs.of(project);
        if (!options.ignored.remove(item)) {
            options.ignored.add(item);
        }
        BreakdownPrefs.save();
        openGui(reopen(page, query));
    }

    @Override
    List<Head> headerButtons() {
        return List.of(
                new Head("§e" + (BreakdownScreen.remainingOnly ? Lang.t("breakdown.mode.remaining") : Lang.t("breakdown.mode.all")),
                        Lang.t("breakdown.mode.tip"), () -> {
                            BreakdownScreen.remainingOnly = !BreakdownScreen.remainingOnly;
                            openGui(reopen(0, query));
                        }),
                new Head("§b" + Lang.t("breakdown.list.map"), Lang.t("breakdown.list.map.tip"),
                        () -> openGui(new BreakdownScreen(getParent(), project, 0, ""))),
                new Head("§d" + Lang.t("breakdown.times", BreakdownPrefs.of(project).times), Lang.t("breakdown.times.tip"), () -> {
                    var options = BreakdownPrefs.of(project);
                    options.times = options.nextTimes();
                    BreakdownPrefs.save();
                    openGui(reopen(0, query));
                }),
                new Head("§a" + Lang.t("breakdown.choice"), Lang.t("breakdown.choice.tip"),
                        () -> openGui(new TagChoiceScreen(this, project, TagChoiceScreen.usedBy(totals(), wanted()), 0, ""))));
    }

    @Override
    String helpText() {
        return Lang.t("breakdown.help");
    }

    @Override
    String emptyText() {
        return Lang.t("breakdown.empty");
    }

    @Override
    SearchListScreen<Map.Entry<String, Integer>> reopen(int page, String query) {
        return new BreakdownListScreen(getParent(), project, page, query);
    }
}
