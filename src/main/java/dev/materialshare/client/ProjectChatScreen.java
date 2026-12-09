package dev.materialshare.client;

import dev.materialshare.common.ProjectChat;
import fi.dy.masa.malilib.gui.GuiTextInput;
import fi.dy.masa.malilib.interfaces.IStringConsumerFeedback;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.screen.Screen;

/** The chat of one project, newest first, with a button to write. */
class ProjectChatScreen extends SearchListScreen<ProjectChat.Message> {
    private final String project;
    private final int shown = ProjectChatView.version();

    ProjectChatScreen(Screen parent, String project, int page, String query) {
        super(Lang.t("chat.title", UiText.escapeFormat(project)), parent, page, query);
        this.project = project;
    }

    static ProjectChatScreen open(Screen parent, String project) {
        ClientNet.requestChatLog(project);
        return new ProjectChatScreen(parent, project, 0, "");
    }

    @Override
    List<ProjectChat.Message> candidates() {
        List<ProjectChat.Message> list = new ArrayList<>(ProjectChatView.log(project));
        java.util.Collections.reverse(list);
        return list;
    }

    @Override
    String nameOf(ProjectChat.Message m) {
        String when = java.time.Instant.ofEpochMilli(m.time()).atZone(java.time.ZoneId.systemDefault())
                .format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        return UiText.escapeFormat(ClientProjectCache.nameOf(m.author())) + "  §8" + when;
    }

    @Override
    String detailOf(ProjectChat.Message m) {
        return "§f" + m.text();
    }

    @Override
    String searchTextOf(ProjectChat.Message m) {
        return nameOf(m) + " " + m.text();
    }

    @Override
    UUID faceOf(ProjectChat.Message m) {
        return m.author();
    }

    @Override
    List<Act<ProjectChat.Message>> actionsFor(ProjectChat.Message m) {
        return List.of();
    }

    @Override
    List<Head> headerButtons() {
        return List.of(new Head("§a" + Lang.t("chat.write"), Lang.t("chat.write.tip"), this::write));
    }

    private void write() {
        openGui(new GuiTextInput(ProjectChat.MAX_TEXT, Lang.t("chat.write.title", UiText.escapeFormat(project)), "", this,
                (IStringConsumerFeedback) text -> ProjectChatView.say(project, text)));
    }

    @Override
    String helpText() {
        return Lang.t("chat.help");
    }

    @Override
    String emptyText() {
        return Lang.t("chat.empty");
    }

    @Override
    SearchListScreen<ProjectChat.Message> reopen(int page, String query) {
        return new ProjectChatScreen(getParent(), project, page, query);
    }

    @Override
    public void tick() {
        super.tick();
        if (shown != ProjectChatView.version()) {
            openGui(reopen(page, query));
        }
    }
}
