package dev.materialshare.client;

import dev.materialshare.common.Stacks;
import dev.materialshare.common.Trade;
import fi.dy.masa.malilib.gui.GuiTextInput;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.interfaces.IStringConsumerFeedback;
import fi.dy.masa.malilib.util.InfoUtils;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.screen.Screen;

/**
 * Sharing materials between projects: what another project of yours has to spare (offered by its players, or lying in
 * its storage beyond what it needs) next to what this one still misses. [Take] adds the pieces to your own collected
 * count in the project that misses them; carrying the items over is up to you.
 */
class TradeScreen extends SearchListScreen<Trade.Proposal> {
    /** The server is asked again at most once a second while projects keep changing. */
    private static final long ASK_EVERY_MS = 1000;
    private static long lastAsk;
    private static boolean askAgain;

    private final String project;
    private final int shownTrades = ClientProjectCache.tradesVersion();

    private TradeScreen(Screen parent, String project, int page, String query) {
        super(Lang.t("trade.title"), parent, page, query);
        this.project = project;
    }

    /** Opens the screen and asks the server for the proposals (those for {@code project} first). */
    static TradeScreen open(Screen parent, String project) {
        ask(project);
        return new TradeScreen(parent, project, 0, "");
    }

    private static void ask(String project) {
        lastAsk = System.currentTimeMillis();
        askAgain = false;
        ClientNet.requestTrades(project);
    }

    @Override
    List<Trade.Proposal> candidates() {
        return ClientProjectCache.trades();
    }

    @Override
    String nameOf(Trade.Proposal p) {
        String stacks = Stacks.format(p.spare(), RecipeAdapter.stackSize(p.itemId()), Lang.TRANSLATOR);
        return UiText.escapeFormat(UiText.itemName(p.itemId())) + " §e×" + p.spare() + (stacks.isEmpty() ? "" : " §7(" + stacks + ")")
                + "§r  §b" + UiText.escapeFormat(p.from()) + " §7→ " + (p.to().equals(project) ? "§a" : "§f") + UiText.escapeFormat(p.to());
    }

    @Override
    String detailOf(Trade.Proposal p) {
        String source = p.fromStorage() ? Lang.t("trade.from.storage", UiText.escapeFormat(p.from()))
                : Lang.t("trade.from.player", UiText.escapeFormat(ClientProjectCache.nameOf(p.source())));
        return source + "  §7" + Lang.t("trade.missing", UiText.escapeFormat(p.to()), p.missing());
    }

    @Override
    UUID faceOf(Trade.Proposal p) {
        return p.source();
    }

    @Override
    List<Act<Trade.Proposal>> actionsFor(Trade.Proposal p) {
        return List.of(new Act<>(Lang.t("trade.take"), Lang.t("trade.take.tip"), this::take));
    }

    private void take(Trade.Proposal p) {
        int stack = RecipeAdapter.stackSize(p.itemId());
        int suggested = Math.min(p.spare(), p.missing());
        openGui(new GuiTextInput(10, Lang.t("trade.take.title", UiText.escapeFormat(UiText.itemName(p.itemId())), UiText.escapeFormat(p.to())),
                String.valueOf(suggested), this, (IStringConsumerFeedback) text -> {
                    var count = dev.materialshare.common.Counts.parse(text, stack);
                    if (count.isEmpty() || count.getAsInt() <= 0) {
                        InfoUtils.showGuiMessage(Message.MessageType.ERROR, Lang.t("row.count.invalid"));
                        return false;
                    }
                    ClientNet.sendTradeTake(p, count.getAsInt());
                    return true;
                }));
    }

    @Override
    List<Head> headerButtons() {
        return List.of(new Head(Lang.t("trade.refresh"), Lang.t("trade.refresh.tip"), () -> ask(project)));
    }

    @Override
    String helpText() {
        return Lang.t("trade.help");
    }

    @Override
    String emptyText() {
        return Lang.t("trade.empty");
    }

    @Override
    SearchListScreen<Trade.Proposal> reopen(int page, String query) {
        askAgain = true; // projects changed (or the page did): the proposals may be out of date
        return new TradeScreen(getParent(), project, page, query);
    }

    @Override
    public void tick() {
        super.tick();
        if (askAgain && System.currentTimeMillis() - lastAsk >= ASK_EVERY_MS) {
            ask(project);
        }
        if (shownTrades != ClientProjectCache.tradesVersion()) {
            openGui(new TradeScreen(getParent(), project, page, query));
        }
    }
}
