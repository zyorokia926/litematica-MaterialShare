package dev.materialshare.client;

import dev.materialshare.common.BreakdownOptions;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.screen.Screen;

/** Where a recipe takes any of several items (any planks): which one this project's breakdown uses. */
class TagChoiceScreen extends SearchListScreen<List<String>> {
    private final String project;
    private final Set<String> used;

    TagChoiceScreen(Screen parent, String project, Set<String> used, int page, String query) {
        super(Lang.t("breakdown.choice.title"), parent, page, query);
        this.project = project;
        this.used = used;
    }

    private BreakdownOptions options() {
        return BreakdownPrefs.of(project);
    }

    @Override
    List<List<String>> candidates() {
        List<List<String>> out = new ArrayList<>();
        for (List<String> options : RecipeAdapter.groups().values()) {
            if (options.stream().anyMatch(used::contains) || options().choices.containsKey(options.get(0))) {
                out.add(options);
            }
        }
        return out;
    }

    @Override
    String nameOf(List<String> options) {
        String chosen = options().choices.get(options.get(0));
        String now = options().pick(options, used);
        return "§f" + UiText.escapeFormat(UiText.itemName(now)) + (chosen == null ? "  §7" + Lang.t("breakdown.choice.auto") : "  §a" + Lang.t("breakdown.choice.fixed"));
    }

    @Override
    String detailOf(List<String> options) {
        List<String> names = new ArrayList<>();
        for (String o : options.subList(0, Math.min(6, options.size()))) {
            names.add(UiText.escapeFormat(UiText.itemName(o)));
        }
        return "§7" + Lang.t("breakdown.choice.any", String.join(", ", names) + (options.size() > 6 ? " …" : ""));
    }

    @Override
    String searchTextOf(List<String> options) {
        StringBuilder s = new StringBuilder();
        options.forEach(o -> s.append(UiText.itemName(o)).append(' ').append(o).append(' '));
        return s.toString();
    }

    @Override
    List<Act<List<String>>> actionsFor(List<String> options) {
        return List.of(new Act<>(Lang.t("breakdown.choice.next"), Lang.t("breakdown.choice.next.tip"), o -> {
            options().cycle(o);
            BreakdownPrefs.save();
            openGui(reopen(page, query));
        }));
    }

    @Override
    String helpText() {
        return Lang.t("breakdown.choice.help");
    }

    @Override
    String emptyText() {
        return Lang.t("breakdown.choice.empty");
    }

    @Override
    SearchListScreen<List<String>> reopen(int page, String query) {
        return new TagChoiceScreen(getParent(), project, used, page, query);
    }

    static Set<String> usedBy(Map<String, Integer> totals, Map<String, Integer> wanted) {
        Set<String> used = new LinkedHashSet<>(totals.keySet());
        used.addAll(wanted.keySet());
        return used;
    }
}
