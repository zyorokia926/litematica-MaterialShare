package dev.materialshare.client;

import dev.materialshare.common.Project;
import dev.materialshare.common.Stacks;
import dev.materialshare.common.Task;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.util.InfoUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.screen.Screen;

/**
 * The work plan: cards of what to craft, smelt, cut and find, worked out from what is still missing. Everybody sees the
 * same cards; each card can be given to a player and moved from "to do" to "doing" to "done".
 */
class TaskScreen extends SearchListScreen<Task> {
    /** Show only your own cards (kept while the screen is reopened). */
    private static boolean onlyMine;

    private final String project;

    TaskScreen(Screen parent, String project, int page, String query) {
        super(Lang.t("tasks.title", UiText.escapeFormat(project)), parent, page, query);
        this.project = project;
    }

    private Project current() {
        return ClientProjectCache.projects().stream().filter(p -> p.name().equals(project)).findFirst().orElse(null);
    }

    @Override
    List<Task> candidates() {
        UUID self = RowOverlay.selfId();
        List<Task> list = new ArrayList<>();
        for (Task t : ClientProjectCache.tasks(project)) {
            if (!onlyMine || (self != null && self.equals(t.assignee()))) {
                list.add(t);
            }
        }
        return list;
    }

    static String kindText(Task.Kind kind) {
        return switch (kind) {
            case GATHER -> Lang.t("tasks.kind.gather");
            case SMELT -> Lang.t("tasks.kind.smelt");
            case CUT -> Lang.t("tasks.kind.cut");
            case CRAFT -> Lang.t("tasks.kind.craft");
        };
    }

    private static String color(Task t) {
        return t.state() == Task.State.DONE ? "§a" : t.state() == Task.State.DOING ? "§e" : "§b";
    }

    @Override
    String nameOf(Task t) {
        String stacks = Stacks.format(t.count(), RecipeAdapter.stackSize(t.output()), Lang.TRANSLATOR);
        return color(t) + "[" + kindText(t.kind()) + "]§r " + UiText.escapeFormat(UiText.itemName(t.output())) + " §e×" + t.count()
                + (stacks.isEmpty() ? "" : " §7(" + stacks + ")");
    }

    static String stateText(Task.State state) {
        return switch (state) {
            case TODO -> Lang.t("tasks.state.todo");
            case DOING -> Lang.t("tasks.state.doing");
            case DONE -> Lang.t("tasks.state.done");
        };
    }

    @Override
    String detailOf(Task t) {
        StringBuilder text = new StringBuilder();
        text.append(color(t)).append(stateText(t.state())).append("§7  ");
        text.append(t.assignee() == null ? "§c" + Lang.t("tasks.nobody") + "§7"
                : Lang.t("tasks.by", UiText.escapeFormat(ClientProjectCache.nameOf(t.assignee()))));
        if (!t.ingredients().isEmpty()) {
            List<String> parts = new ArrayList<>();
            for (Map.Entry<String, Integer> i : t.ingredients().entrySet()) {
                parts.add(UiText.escapeFormat(UiText.itemName(i.getKey())) + " ×" + i.getValue());
            }
            text.append("  ").append(Lang.t("tasks.from", String.join(", ", parts)));
        }
        if (t.coal() > 0) {
            text.append("  ").append(Lang.t("tasks.coal", t.coal()));
        }
        if (t.kind() == Task.Kind.GATHER) {
            List<String> ways = dev.materialshare.common.Acquire.texts(t.output(), Lang.TRANSLATOR, UiText::itemName);
            if (!ways.isEmpty()) {
                text.append("  §7").append(Lang.t("acquire.title")).append(" ").append(String.join(" / ", ways));
            }
        }
        return text.toString();
    }

    @Override
    UUID faceOf(Task t) {
        return t.assignee();
    }

    @Override
    List<Act<Task>> actionsFor(Task t) {
        UUID self = RowOverlay.selfId();
        List<Act<Task>> acts = new ArrayList<>();
        if (self != null && !self.equals(t.assignee())) {
            acts.add(new Act<>(Lang.t("tasks.mine"), Lang.t("tasks.mine.tip"), x -> ClientNet.sendTaskAssign(project, x.key(), self)));
        } else if (self != null) {
            acts.add(new Act<>(Lang.t("tasks.drop"), Lang.t("tasks.drop.tip"), x -> ClientNet.sendTaskAssign(project, x.key(), null)));
        }
        acts.add(new Act<>(Lang.t("tasks.pick"), Lang.t("tasks.pick.tip"), this::pickPlayer));
        Task.State next = t.state().next();
        String label = switch (next) {
            case TODO -> Lang.t("tasks.to.todo");
            case DOING -> Lang.t("tasks.to.doing");
            case DONE -> Lang.t("tasks.to.done");
        };
        acts.add(new Act<>(label, Lang.t("tasks.to.tip"),
                x -> ClientNet.sendTaskState(project, x.key(), next)));
        return acts;
    }

    private void pickPlayer(Task t) {
        ClientNet.requestPlayers();
        Screen back = this;
        openGui(new PlayerPickScreen(this, project, t.output(), UiText.escapeFormat(UiText.itemName(t.output())), 0, "", who -> {
            ClientNet.sendTaskAssign(project, t.key(), who);
            openGui(back);
        }, "tasks.pick.title"));
    }

    @Override
    List<Head> headerButtons() {
        List<Head> heads = new ArrayList<>();
        heads.add(new Head(Lang.t("tasks.rebuild"), Lang.t("tasks.rebuild.tip"), this::rebuild));
        heads.add(new Head(Lang.t(onlyMine ? "tasks.onlymine.on" : "tasks.onlymine.off"), Lang.t("tasks.onlymine.tip"), () -> {
            onlyMine = !onlyMine;
            openGui(reopen(0, query));
        }));
        return heads;
    }

    private void rebuild() {
        Project p = current();
        if (p == null) {
            return;
        }
        List<Task> plan = TaskRecipes.rebuild(p);
        if (plan.isEmpty()) {
            InfoUtils.showGuiMessage(Message.MessageType.INFO, Lang.t("tasks.rebuilt.none"));
        } else {
            InfoUtils.showGuiMessage(Message.MessageType.SUCCESS, Lang.t("tasks.rebuilt", Math.min(plan.size(), dev.materialshare.common.Tasks.MAX))
                    + (plan.size() > dev.materialshare.common.Tasks.MAX ? " " + Lang.t("tasks.rebuilt.cut", dev.materialshare.common.Tasks.MAX) : ""));
        }
    }

    @Override
    String helpText() {
        List<Task> all = ClientProjectCache.tasks(project);
        int doing = (int) all.stream().filter(t -> t.state() == Task.State.DOING).count();
        int done = (int) all.stream().filter(t -> t.state() == Task.State.DONE).count();
        return Lang.t("tasks.help", all.size(), doing, done);
    }

    @Override
    String emptyText() {
        return ClientProjectCache.tasks(project).isEmpty() ? Lang.t("tasks.empty") : Lang.t("tasks.empty.mine");
    }

    @Override
    SearchListScreen<Task> reopen(int page, String query) {
        return new TaskScreen(getParent(), project, page, query);
    }
}
