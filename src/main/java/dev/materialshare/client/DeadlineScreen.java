package dev.materialshare.client;

import dev.materialshare.common.Entry;
import dev.materialshare.common.Release;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.screen.Screen;

/**
 * The people who collect one item, with a deadline for each: when it passes and they collected nothing yet, the server
 * takes the item off them.
 */
class DeadlineScreen extends SearchListScreen<UUID> {
    private final String project;
    private final String itemId;
    private final int shown = ClientProjectCache.version() * 31 + ClientExtras.version();

    DeadlineScreen(Screen parent, String project, String itemId, int page, String query) {
        super(Lang.t("deadline.title", UiText.escapeFormat(UiText.itemName(itemId))), parent, page, query);
        this.project = project;
        this.itemId = itemId;
    }

    private Entry entry() {
        return ClientProjectCache.get(project).map(p -> p.items().get(itemId)).orElse(null);
    }

    private long deadline(UUID who) {
        return ClientExtras.rules(project).deadlines().getOrDefault(Release.key(itemId, who), 0L);
    }

    @Override
    List<UUID> candidates() {
        Entry e = entry();
        return e == null ? List.of() : new ArrayList<>(e.claims().keySet());
    }

    @Override
    String nameOf(UUID who) {
        return UiText.escapeFormat(ClientProjectCache.nameOf(who));
    }

    @Override
    String detailOf(UUID who) {
        Entry e = entry();
        int collected = e == null ? 0 : e.claims().getOrDefault(who, 0);
        long at = deadline(who);
        String when = at <= 0 ? "§7" + Lang.t("deadline.none") : "§e" + Lang.t("deadline.at",
                java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault())
                        .format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")));
        return when + "  §7" + Lang.t("deadline.collected", collected) + (collected > 0 ? "  §8" + Lang.t("deadline.kept") : "");
    }

    @Override
    UUID faceOf(UUID who) {
        return who;
    }

    @Override
    List<Act<UUID>> actionsFor(UUID who) {
        List<Act<UUID>> acts = new ArrayList<>();
        acts.add(new Act<>(Lang.t("deadline.plus1"), Lang.t("deadline.plus.tip"), x -> push(x, 1)));
        acts.add(new Act<>(Lang.t("deadline.plus7"), Lang.t("deadline.plus.tip"), x -> push(x, 7)));
        if (deadline(who) > 0) {
            acts.add(new Act<>(Lang.t("deadline.clear"), Lang.t("deadline.clear.tip"), x -> set(x, 0)));
        }
        return acts;
    }

    /** Moves the deadline by some days: from now when there is none (or it passed), else from the deadline. */
    private void push(UUID who, int days) {
        long now = System.currentTimeMillis();
        long base = Math.max(now, deadline(who));
        set(who, base + days * Release.DAY);
    }

    private void set(UUID who, long at) {
        ClientNet.sendDeadline(project, itemId, who, at);
        var rules = ClientExtras.rules(project);
        Map<String, Long> map = new java.util.LinkedHashMap<>(rules.deadlines());
        if (at <= 0) {
            map.remove(Release.key(itemId, who));
        } else {
            map.put(Release.key(itemId, who), at);
        }
        ClientExtras.setRules(new dev.materialshare.common.Packets.ReleaseRules(project, rules.days(), rules.serverDays(), map));
    }

    @Override
    String helpText() {
        return Lang.t("deadline.help");
    }

    @Override
    String emptyText() {
        return Lang.t("deadline.empty");
    }

    @Override
    SearchListScreen<UUID> reopen(int page, String query) {
        return new DeadlineScreen(getParent(), project, itemId, page, query);
    }

    @Override
    public void tick() {
        super.tick();
        if (shown != ClientProjectCache.version() * 31 + ClientExtras.version()) {
            openGui(reopen(page, query));
        }
    }
}
