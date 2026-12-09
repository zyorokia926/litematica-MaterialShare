package dev.materialshare.client;

import dev.materialshare.client.config.Configs;
import dev.materialshare.common.Packets;
import dev.materialshare.common.Project;
import dev.materialshare.common.ProjectChat;
import dev.materialshare.common.Welcome;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;

/** Shows the project chat and the summary for coming back; keeps the last messages each project screen asked for. */
public final class ProjectChatView {
    private static final Map<String, List<ProjectChat.Message>> LOGS = new LinkedHashMap<>();
    private static int version;

    private ProjectChatView() {
    }

    static int version() {
        return version;
    }

    static List<ProjectChat.Message> log(String project) {
        return LOGS.getOrDefault(project, List.of());
    }

    /** Whether the player belongs to the project: it is selected, or they collect or did something in it. */
    static boolean belongs(String project) {
        UUID self = RowOverlay.selfId();
        if (ClientProjectCache.selected().map(p -> p.name().equals(project)).orElse(false)) {
            return true;
        }
        Project p = ClientProjectCache.get(project).orElse(null);
        return p != null && self != null && dev.materialshare.common.WebReport.takesPart(p, self);
    }

    static void onChat(Packets.ChatLine line) {
        LOGS.computeIfPresent(line.project(), (k, list) -> {
            List<ProjectChat.Message> copy = new java.util.ArrayList<>(list);
            copy.add(line.message());
            return copy.size() > ProjectChat.KEEP ? copy.subList(copy.size() - ProjectChat.KEEP, copy.size()) : copy;
        });
        version++;
        var player = MinecraftClient.getInstance().player;
        if (player == null || !Configs.Generic.SHOW_PROJECT_CHAT.getBooleanValue() || !belongs(line.project())) {
            return;
        }
        player.sendMessage(dev.materialshare.McCompat.literal("§b[" + UiText.escapeFormat(line.project()) + "] §f"
                + UiText.escapeFormat(ClientProjectCache.nameOf(line.message().author())) + "§7: §r" + line.message().text()), false);
    }

    static void onLog(Packets.ChatLog log) {
        LOGS.put(log.project(), log.messages());
        version++;
    }

    static void clear() {
        LOGS.clear();
        version++;
    }

    /** "While you were away": one chat line per project and a note in the corner. */
    static void onWelcome(Packets.WelcomeData data) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || !Configs.Generic.SHOW_WELCOME.getBooleanValue() || data.lines().isEmpty()) {
            return;
        }
        long hours = data.awayMs() / 3_600_000L;
        String away = hours >= 48 ? Lang.t("welcome.days", hours / 24) : hours >= 1 ? Lang.t("welcome.hours", hours)
                : Lang.t("welcome.minutes", data.awayMs() / 60_000L);
        player.sendMessage(dev.materialshare.McCompat.literal("§a[MaterialShare] §f" + Lang.t("welcome.title", away)), false);
        for (Welcome.Line l : data.lines()) {
            StringBuilder s = new StringBuilder("  §b" + UiText.escapeFormat(l.project()) + "§r: ");
            s.append(Lang.t("welcome.people", l.people()));
            if (l.collected() > 0) {
                s.append("  ").append(Lang.t("welcome.collected", l.collected()));
            }
            if (l.itemsDone() > 0) {
                s.append("  §a").append(Lang.t("welcome.done", l.itemsDone())).append("§r");
            }
            if (l.finished()) {
                s.append("  §6").append(Lang.t("welcome.finished")).append("§r");
            }
            if (l.myTasks() > 0) {
                s.append("  §e").append(Lang.t("welcome.tasks", l.myTasks())).append("§r");
            }
            if (l.myLeft() > 0) {
                s.append("  §7").append(Lang.t("welcome.left", l.myLeft()));
            }
            player.sendMessage(dev.materialshare.McCompat.literal(s.toString()), false);
        }
        fi.dy.masa.malilib.util.InfoUtils.showGuiOrInGameMessage(fi.dy.masa.malilib.gui.Message.MessageType.INFO,
                Lang.t("welcome.toast", data.lines().size()));
    }

    /** Sends a chat message to the selected project (the command and the chat screen). */
    static boolean say(String project, String text) {
        String clean = ProjectChat.clean(text);
        if (project == null || clean.isEmpty()) {
            return false;
        }
        ClientNet.sendChat(project, clean);
        return true;
    }
}
