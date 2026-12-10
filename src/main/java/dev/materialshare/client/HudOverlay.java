package dev.materialshare.client;

import dev.materialshare.client.config.Configs;
import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** A small list in a corner of the game screen: what you still have to collect in the selected project. */
public final class HudOverlay {
    private static final int ICON = 16;
    private static final int PAD = 4;
    /** Room under the title for the line of progress. */
    private static final int BAR = 4;

    private HudOverlay() {
    }

    private record Line(String itemId, String text, boolean priority) {
    }

    static List<Line> lines(Project project, UUID self, int max) {
        var zone = ClientProjectCache.chosenZone(project.name());
        List<Map.Entry<String, Entry>> mine = new ArrayList<>();
        for (Map.Entry<String, Entry> item : project.items().entrySet()) {
            Entry e = item.getValue();
            if (zone.isPresent() && !zone.get().needs(item.getKey())) {
                continue; // only what the chosen zone needs
            }
            Integer collected = e.claims().get(self);
            int goal = e.targetOf(self) > 0 ? e.targetOf(self) : e.required();
            // your own share is done once you reach your promised amount, even if the item as a whole is not
            if (collected != null && collected < goal && e.collectedTotal() < e.required()) {
                mine.add(item);
            }
        }
        mine.sort(Comparator.<Map.Entry<String, Entry>>comparingInt(e -> e.getValue().priority() ? 0 : 1)
                .thenComparingInt(e -> -(e.getValue().required() - e.getValue().claims().get(self))));
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < Math.min(max, mine.size()); i++) {
            Map.Entry<String, Entry> item = mine.get(i);
            Entry e = item.getValue();
            int mineCount = e.claims().get(self);
            int target = e.targetOf(self) > 0 ? e.targetOf(self) : e.required();
            int handed = e.delivered().getOrDefault(self, 0);
            int stored = ClientProjectCache.storage(project.name()).stock().getOrDefault(item.getKey(), 0);
            lines.add(new Line(item.getKey(), UiText.itemName(item.getKey()) + "  " + mineCount + "/" + target
                    + (handed > 0 ? "  §a" + Lang.t("hud.handed", handed) : "")
                    + (stored > 0 ? "  §b" + Lang.t("hud.stored", stored) : "")
                    + "  §7" + Lang.t("hud.left", Math.max(0, target - mineCount)), e.priority()));
        }
        return lines;
    }

    /** Work cards shown under the items at most. */
    private static final int TASK_LINES = 3;

    /** Your own work cards that are not done yet: "[Smelt] Stone ×64 doing", the ones being done first. */
    static List<Line> taskLines(String project, UUID self, int max) {
        dev.materialshare.common.Tasks mine = new dev.materialshare.common.Tasks();
        mine.load(ClientProjectCache.tasks(project));
        List<dev.materialshare.common.Task> open = new ArrayList<>(mine.openFor(self));
        open.sort(Comparator.comparingInt(t -> t.state() == dev.materialshare.common.Task.State.DOING ? 0 : 1));
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < Math.min(max, open.size()); i++) {
            dev.materialshare.common.Task t = open.get(i);
            lines.add(new Line(t.output(), "§d[" + TaskScreen.kindText(t.kind()) + "]§r " + UiText.itemName(t.output()) + " ×" + t.count()
                    + "  §7" + TaskScreen.stateText(t.state()), false));
        }
        return lines;
    }

    /** What the box shows and how big it is. */
    record Layout(String title, List<Line> lines, int width, int height, int percent) {
    }

    private static Layout layoutOf(MinecraftClient client, String title, List<Line> lines, int percent) {
        TextRenderer font = client.textRenderer;
        int width = font.getWidth(title);
        for (Line line : lines) {
            width = Math.max(width, ICON + 2 + font.getWidth((line.priority ? "§6★§r " : "") + line.text));
        }
        if (lines.isEmpty()) {
            width = Math.max(width, font.getWidth(Lang.t("hud.nothing")));
        }
        int height = 10 + BAR + (lines.isEmpty() ? 10 : lines.size() * ICON) + 2;
        return new Layout(title, lines, width, height, percent);
    }

    /** The box for the selected project, or null when there is nothing to show. */
    private static Layout layout(MinecraftClient client) {
        var project = ClientProjectCache.selected();
        UUID self = RowOverlay.selfId();
        if (project.isEmpty() || self == null) {
            return null;
        }
        List<Line> lines = lines(project.get(), self, Configs.Generic.HUD_LINES.getIntegerValue());
        if (Configs.Generic.SHOW_TASKS_HUD.getBooleanValue()) {
            lines.addAll(taskLines(project.get().name(), self, TASK_LINES));
        }
        var zone = ClientProjectCache.chosenZone(project.get().name());
        int percent = zone.isPresent() ? zone.get().percent(project.get()) : project.get().totalRequired() == 0 ? 0
                : (int) (100L * project.get().totalCollected() / project.get().totalRequired());
        int placed = ClientProjectCache.totalPlaced(project.get());
        String title = project.get().name() + (zone.isPresent() ? " §e[" + zone.get().name() + "]§r" : "") + "  §7" + percent + "%"
                + (placed > 0 && zone.isEmpty() && project.get().totalRequired() > 0
                        ? "  §b" + Lang.t("hud.placed", (int) (100L * placed / project.get().totalRequired())) : "")
                + siteMarks() + myZones(project.get().name(), self) + etaShort(project.get().name());
        return layoutOf(client, title, lines, percent);
    }

    /** The zones you place, so you know where to build. */
    private static String myZones(String project, UUID self) {
        var mine = ClientProjectCache.zonesBuiltBy(project, self);
        if (mine.isEmpty()) {
            return "";
        }
        return "  §b" + Lang.t("hud.build", mine.stream().map(z -> z.name() + " " + z.fromLayer() + "-" + z.toLayer())
                .collect(java.util.stream.Collectors.joining(", ")));
    }

    /** The wrong, wrongly turned and extra blocks near you, while the site is painted. */
    /** The guessed day of completion, short, when the setting is on. */
    private static String etaShort(String project) {
        if (!Configs.Generic.HUD_ETA.getBooleanValue()) {
            return "";
        }
        var g = ClientExtras.eta(project);
        if (!g.known()) {
            return "";
        }
        String date = java.time.Instant.ofEpochMilli(g.at()).atZone(java.time.ZoneId.systemDefault())
                .format(java.time.format.DateTimeFormatter.ofPattern(Lang.t("eta.dateformat")));
        return "  §b" + Lang.t("hud.eta", date);
    }

    private static String siteMarks() {
        if (!Configs.Generic.SHOW_SITE.getBooleanValue() || !SitePaint.scanning()) {
            return "";
        }
        int[] m = SitePaint.markCounts();
        return (m[1] > 0 ? "  §c" + Lang.t("hud.site.wrong", m[1]) : "") + (m[2] > 0 ? "  §6" + Lang.t("hud.site.state", m[2]) : "")
                + (m[3] > 0 ? "  §d" + Lang.t("hud.site.extra", m[3]) : "");
    }

    /** A made-up box, for the screen where the player drags it into place. */
    static Layout sample(MinecraftClient client) {
        return layoutOf(client, Lang.t("hud.sample.title") + "  §742%", List.of(
                new Line("minecraft:stone", UiText.itemName("minecraft:stone") + "  21/64  §b" + Lang.t("hud.stored", 30) + "  §7" + Lang.t("hud.left", 43), true),
                new Line("minecraft:oak_planks", UiText.itemName("minecraft:oak_planks") + "  0/16  §7" + Lang.t("hud.left", 16), false)), 42);
    }

    /** The top left corner of the box: the saved place is a share (0 to 1000) of the free room on each side. */
    static int[] origin(MinecraftClient client, Layout l) {
        int freeX = Math.max(0, client.getWindow().getScaledWidth() - l.width - PAD * 2 - 8);
        int freeY = Math.max(0, client.getWindow().getScaledHeight() - l.height - PAD * 2 - 8);
        return new int[] {4 + freeX * Configs.Hud.X.getIntegerValue() / 1000, 4 + freeY * Configs.Hud.Y.getIntegerValue() / 1000};
    }

    static int[] size(Layout l) {
        return new int[] {l.width + PAD * 2, l.height + PAD * 2};
    }

    public static void render(MatrixStack matrices, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Configs.Generic.SHOW_HUD.getBooleanValue() || client.player == null || client.options.hudHidden
                || client.currentScreen != null || dev.materialshare.McClientCompat.debugHud(client)) {
            return;
        }
        Layout l = layout(client);
        if (l != null) {
            int[] at = origin(client, l);
            draw(matrices, client, l, at[0], at[1]);
        }
    }

    static void draw(MatrixStack matrices, MinecraftClient client, Layout l, int x, int y) {
        TextRenderer font = client.textRenderer;
        // a quiet glass box of the new look (it is on screen while playing: no motion, easy to read)
        int x2 = x + l.width + PAD * 2;
        int y2 = y + l.height + PAD * 2;
        dev.materialshare.NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.roundV(x, y, x2, y2, 4, NeoTheme.PANEL_TOP, NeoTheme.PANEL_BOTTOM);
        NeoPaint.ring(x, y, x2, y2, 4, 1, NeoTheme.alpha(NeoTheme.TEAL, 0.45F), NeoTheme.alpha(NeoTheme.VIOLET, 0.35F));
        NeoPaint.roundV(x + 1.5F, y + 4, x + 3, y + 4 + 9, 0.75F, NeoTheme.TEAL, NeoTheme.VIOLET);
        if (l.percent >= 0) {
            NeoWidgets.progress(x + PAD, y + PAD + 10, l.width, 2, l.percent / 100.0, l.percent >= 100);
        }
        dev.materialshare.NeoGfx.end();
        dev.materialshare.McClientCompat.text(font, matrices, l.title, x + PAD, y + PAD, 0xFFFFFFFF);
        int ly = y + PAD + 10 + BAR;
        if (l.lines.isEmpty()) {
            dev.materialshare.McClientCompat.text(font, matrices, Lang.t("hud.nothing"), x + PAD, ly, 0xFF88FF88);
            return;
        }
        for (Line line : l.lines) {
            Identifier id = Identifier.tryParse(line.itemId);
            if (id != null && dev.materialshare.McCompat.hasItem(id)) {
                dev.materialshare.McClientCompat.renderItemIcon(client, matrices, new ItemStack(dev.materialshare.McCompat.item(id)), x + PAD, ly);
            }
            dev.materialshare.McClientCompat.text(font, matrices, (line.priority ? "§6★§r " : "") + line.text, x + PAD + ICON + 2, ly + 4, 0xFFFFFFFF);
            ly += ICON;
        }
    }
}
