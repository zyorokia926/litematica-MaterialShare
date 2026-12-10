package dev.materialshare.client;

import dev.materialshare.client.config.Configs;
import dev.materialshare.client.config.ConfigScreen;
import dev.materialshare.common.Project;
import fi.dy.masa.malilib.interfaces.IConfirmationListener;
import fi.dy.masa.litematica.materials.MaterialListBase;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;

/** Everything that can be done with the selected project, sorted into four tabs. */
class ProjectToolsScreen extends GridScreen {
    private final MaterialListBase materialList;

    ProjectToolsScreen(MaterialListBase materialList, Screen projectScreen, int tab, int page) {
        super(Lang.t("tools.title"), projectScreen, tab, page);
        this.materialList = materialList;
    }

    /** "Drop idle: 7 days" / "off" / "server: 3 days". */
    private static String idleLabel(String project) {
        var rules = ClientExtras.rules(project);
        int days = rules.days() < 0 ? rules.serverDays() : rules.days();
        String value = days <= 0 ? Lang.t("act.idle.off") : Lang.t("act.idle.days", days);
        return Lang.t("act.idle", rules.days() < 0 ? Lang.t("act.idle.server", value) : value);
    }

    @Override
    String info() {
        Project p = ClientProjectCache.selected().orElse(null);
        if (p == null) {
            return Lang.t("tools.noproject");
        }
        String text = Lang.t("tools.project", UiText.escapeFormat(p.name()));
        if (p.isComplete()) {
            return text + "  §a" + Lang.t("cmd.progress.finished");
        }
        return text;
    }

    @Override
    List<Tab> tabs() {
        Project p = ClientProjectCache.selected().orElse(null);
        boolean has = p != null;
        String need = Lang.t("tools.need");
        Screen me = this;

        List<Cell> assign = new ArrayList<>();
        assign.add(Cell.when(has, Lang.t("act.bulk"), Lang.t("act.bulk.tip"), () -> openGui(new BulkScreen(materialList, me, null, 0)), need));
        assign.add(Cell.when(has, Lang.t("act.tasks", has ? ClientProjectCache.tasks(p.name()).size() : 0), Lang.t("act.tasks.tip"),
                () -> openGui(new TaskScreen(me, p.name(), 0, "")), need));
        assign.add(Cell.when(has && p.items().values().stream().anyMatch(e -> !e.claims().isEmpty()), Lang.t("act.reset"),
                Lang.t("act.reset.tip"), () -> confirmReset(p), has ? Lang.t("act.reset.none") : need));
        assign.add(Cell.when(has && p.items().values().stream().anyMatch(e -> !e.claims().isEmpty()), Lang.t("act.resetplayer"),
                Lang.t("act.resetplayer.tip"), () -> pickPlayerToReset(p), has ? Lang.t("act.reset.none") : need));
        assign.add(Cell.when(has, Lang.t("act.takecarried"), Lang.t("act.takecarried.tip"), () -> Importer.claimFromInventory(true), need));
        assign.add(Cell.when(has, Lang.t("act.import"), Lang.t("act.import.tip"), () -> Importer.run(materialList, true), need));
        if (Configs.Generic.SHOW_DELIVERY.getBooleanValue()) {
            assign.add(Cell.when(has, Lang.t("act.deliver"), Lang.t("act.deliver.tip"), () -> openGui(new DeliveryScreen(me, 0, "")), need));
        }
        assign.add(Cell.when(has, Lang.t("act.items"), Lang.t("act.items.tip"), () -> openGui(new ItemInfoScreen(me, p.name(), 0, "")), need));

        List<Cell> view = new ArrayList<>();
        view.add(Cell.of(Lang.t("act.help"), Lang.t("act.help.tip"), () -> openGui(new HelpScreen(me, 0))));
        view.add(Cell.of(Lang.t("act.totals"), Lang.t("act.totals.tip"), () -> openGui(new MyTotalsScreen(me, 0, ""))));
        view.add(Cell.when(has, Lang.t("act.missing"), Lang.t("act.missing.tip"), () -> openGui(new MissingScreen(me, p.name(), 0, "")), need));
        view.add(Cell.when(has, Lang.t("act.stats"), Lang.t("act.stats.tip"), () -> openGui(new StatsScreen(me, p.name(), 0, "")), need));
        view.add(Cell.when(has, Lang.t("act.history"), Lang.t("act.history.tip"), () -> openGui(new HistoryScreen(me, p.name(), 0, true)), need));
        view.add(Cell.when(has, Lang.t("act.chat"), Lang.t("act.chat.tip"), () -> openGui(ProjectChatScreen.open(me, p.name())), need));
        view.add(Cell.of(Lang.t("act.feed"), Lang.t("act.feed.tip"), () -> openGui(FeedScreen.open(me))));
        view.add(Cell.when(has, Lang.t("act.surplus", has ? ClientProjectCache.surplus(p.name()).size() : 0),
                Lang.t("act.surplus.tip"), () -> openGui(new SurplusScreen(me, p.name(), 0, "")), need));
        String paper = Lang.t("paper.limited");
        view.add(Cell.when(!ClientExtras.limited("trade"), Lang.t("act.trade"), Lang.t("act.trade.tip"),
                () -> openGui(TradeScreen.open(me, has ? p.name() : "")), paper));
        view.add(Cell.when(has && !ClientExtras.limited("storage"), Lang.t("act.storage", has ? ClientProjectCache.storage(p.name()).areas().size() : 0),
                Lang.t("act.storage.tip"), () -> openGui(new StorageScreen(me, p.name(), 0, "")), has ? paper : need));
        view.add(Cell.when(has && !ClientExtras.limited("zones"), Lang.t("act.zones", has ? ClientProjectCache.zones(p.name()).size() : 0),
                Lang.t("act.zones.tip"), () -> openGui(new ZoneScreen(materialList, me, p.name(), 0, "")), has ? paper : need));
        // the 3D preview needs the drawing of Minecraft up to 1.21.4 (McClientCompat.HAS_3D)
        view.add(Cell.when(has && dev.materialshare.McClientCompat.HAS_3D, Lang.t("act.preview3d"), Lang.t("act.preview3d.tip"),
                () -> openGui(new Preview3dScreen(materialList, me, p.name())), has ? Lang.t("ver.no3d") : need));
        view.add(Cell.when(has, Lang.t("act.breakdown"), Lang.t("act.breakdown.tip"), () -> openGui(new BreakdownScreen(me, p.name(), 0, "")), need));
        view.add(Cell.of(Lang.t("act.memory", ContainerMemory.all().size()), Lang.t("act.memory.tip"), () -> openGui(new MemoryScreen(me, 0, ""))));
        view.add(Cell.when(has, Lang.t("act.shulker"), Lang.t("act.shulker.tip"), () -> openGui(new ShulkerPackScreen(me, p.name(), 0, "")), need));
        view.add(Cell.of(Lang.t("overview.mine"), Lang.t("overview.mine.tip"), () -> openGui(new MyAssignmentsScreen(me, null, 0, ""))));

        List<Cell> copy = new ArrayList<>();
        copy.add(Cell.when(has, Lang.t("act.report"), Lang.t("act.report.tip"), () -> ProjectCopy.plain(p), need));
        copy.add(Cell.when(has, Lang.t("act.discord"), Lang.t("act.discord.tip"), () -> ProjectCopy.discord(p), need));
        copy.add(Cell.when(has, Lang.t("act.recruit"), Lang.t("act.recruit.tip"), () -> ProjectCopy.recruit(p), need));
        copy.add(Cell.when(has, Lang.t("act.discordparts"), Lang.t("act.discordparts.tip"), () -> ProjectCopy.discordParts(p), need));
        copy.add(Cell.when(has, Lang.t("act.csv"), Lang.t("act.csv.tip"), () -> ProjectCopy.csv(p), need));
        copy.add(Cell.when(has, Lang.t("act.xlsx"), Lang.t("act.xlsx.tip"), () -> ProjectCopy.xlsx(p), need));
        copy.add(Cell.when(has, Lang.t("act.png"), Lang.t("act.png.tip"), () -> openGui(new PngExportScreen(me, p)), need));
        copy.add(Cell.of(Lang.t("act.backup"), Lang.t("act.backup.tip"), () -> ProjectCopy.backup(materialList)));

        List<Cell> manage = new ArrayList<>();
        manage.add(Cell.when(has, idleLabel(p.name()), Lang.t("act.idle.tip"), () -> {
            var rules = ClientExtras.rules(p.name());
            int next = dev.materialshare.common.Release.nextDays(rules.days());
            ClientNet.sendIdleDays(p.name(), next);
            ClientExtras.setRules(new dev.materialshare.common.Packets.ReleaseRules(p.name(), next, rules.serverDays(), rules.deadlines()));
            initGui();
        }, need));
        manage.add(Cell.when(has, Lang.t("act.note"), Lang.t("act.note.tip"), () -> ProjectActions.editNote(me, p), need));
        manage.add(Cell.when(has, Lang.t("act.update"), Lang.t("act.update.tip"), () -> ProjectActions.updateFromSchematic(materialList, p, me), need));
        manage.add(Cell.when(has, Lang.t("act.clone"), Lang.t("act.clone.tip"), () -> ProjectActions.clone(materialList, p, me, true), need));
        manage.add(Cell.when(has, Lang.t("act.clone.empty"), Lang.t("act.clone.empty.tip"), () -> ProjectActions.clone(materialList, p, me, false), need));
        manage.add(Cell.when(has && ProjectActions.canRename(materialList, p), Lang.t("act.rename"), Lang.t("act.rename.tip"),
                () -> ProjectActions.rename(materialList, p, me), has ? Lang.t("act.rename.base") : need));
        manage.add(Cell.when(has, Lang.t("act.archivenow"), Lang.t("proj.archive.tip"), () -> {
            ClientNet.sendArchive(p.name(), true);
            openGui(getParent());
        }, need));
        manage.add(Cell.of(Lang.t("act.archive", ArchiveScreen.archivedOf(materialList).size()), Lang.t("act.archive.tip"),
                () -> openGui(new ArchiveScreen(materialList, me, getParentList(), 0, ""))));
        manage.add(Cell.of(Lang.t("act.trash", TrashScreen.trashedOf(materialList).size()), Lang.t("act.trash.tip"),
                () -> openGui(new TrashScreen(materialList, me, 0, ""))));
        manage.add(Cell.of(Lang.t("act.shareas"), Lang.t("act.shareas.tip"), () -> ProjectActions.shareAs(materialList, me)));
        manage.add(Cell.of(Lang.t("proj.settings"), Lang.t("tools.settings.tip"), () -> openGui(new ConfigScreen(me))));

        return List.of(new Tab(Lang.t("tools.tab.assign"), assign), new Tab(Lang.t("tools.tab.view"), view),
                new Tab(Lang.t("tools.tab.copy"), copy), new Tab(Lang.t("tools.tab.manage"), manage));
    }

    /** The material list screen (the project screen's own parent). */
    private Screen getParentList() {
        return getParent() instanceof ProjectScreen ps ? ps.listScreen() : getParent();
    }

    @Override
    GridScreen reopen(int tab, int page) {
        return new ProjectToolsScreen(materialList, getParent(), tab, page);
    }

    @Override
    public void tick() {
        super.tick();
        if (shownVersion != ClientProjectCache.version()) {
            openGui(reopen(tab, page));
        }
    }

    private final int shownVersion = ClientProjectCache.version();

    private void pickPlayerToReset(Project p) {
        ClientNet.requestPlayers();
        openGui(new PlayerPickScreen(this, p.name(), "", UiText.escapeFormat(p.name()), 0, "",
                who -> confirmResetPlayer(p, who), "resetplayer.pick"));
    }

    /** Takes one person off every item, after a dialog that says how much would be lost. */
    private void confirmResetPlayer(Project p, java.util.UUID who) {
        int assigned = 0;
        int collected = 0;
        for (var e : p.items().values()) {
            if (e.claims().containsKey(who)) {
                assigned++;
                collected += e.claims().get(who);
            }
        }
        String person = UiText.escapeFormat(ClientProjectCache.nameOf(who));
        if (assigned == 0 && p.items().values().stream().noneMatch(e -> e.targets().containsKey(who) || e.delivered().containsKey(who))) {
            fi.dy.masa.malilib.util.InfoUtils.showGuiMessage(fi.dy.masa.malilib.gui.Message.MessageType.WARNING,
                    Lang.t("resetplayer.none", person));
            openGui(this);
            return;
        }
        String name = p.name();
        openGui(new NeoConfirm(320, Lang.t("resetplayer.title"), new IConfirmationListener() {
            @Override
            public boolean onActionConfirmed() {
                ClientNet.sendResetPlayer(name, who);
                return false;
            }

            @Override
            public boolean onActionCancelled() {
                return false;
            }
        }, this, Lang.t("resetplayer.confirm", UiText.escapeFormat(name), person, assigned, collected)));
    }

    /** Takes everybody off every item, after a dialog that says how much would be lost. */
    private void confirmReset(Project p) {
        String name = p.name();
        int assigned = 0;
        int people = 0;
        int collected = 0;
        for (var e : p.items().values()) {
            if (!e.claims().isEmpty()) {
                assigned++;
                people += e.claims().size();
                collected += e.collectedTotal();
            }
        }
        openGui(new NeoConfirm(320, Lang.t("reset.title"), new IConfirmationListener() {
            @Override
            public boolean onActionConfirmed() {
                ClientNet.sendResetClaims(name);
                return false;
            }

            @Override
            public boolean onActionCancelled() {
                return false;
            }
        }, this, Lang.t("reset.confirm", UiText.escapeFormat(name), assigned, people, collected)));
    }
}
