package dev.materialshare.client;

import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.util.InfoUtils;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;

/**
 * Saves a project as pictures (PNG) for sharing in a chat: a sheet with the title, the progress bar and one row per item
 * (icon, name, needed, collected, left, who collects it) is drawn on the screen, page by page, and each page is read
 * back from the frame and saved to materialshare/exports. The screen goes back to its parent when the last page is
 * saved.
 */
class PngExportScreen extends Screen {
    private static final int ROW = 18;
    private static final int HEAD = 44;
    private static final int BG = 0xFF14171C;
    private static final int LINE = 0xFF262B33;

    private final Screen parent;
    private final Project project;
    private final List<Map.Entry<String, Entry>> rows = new ArrayList<>();
    private final List<Path> saved = new ArrayList<>();
    private int page;
    private int pages = 1;
    private int perPage = 1;
    private boolean drawn;
    private int sx;
    private int sy;
    private int sw;
    private int sh;

    PngExportScreen(Screen parent, Project project) {
        super(dev.materialshare.McCompat.literal(Lang.t("png.title")));
        this.parent = parent;
        this.project = project;
        rows.addAll(project.items().entrySet());
        // what is still missing first, the most missing at the top; done items at the end
        rows.sort((a, b) -> Integer.compare(left(b.getValue()), left(a.getValue())));
    }

    private static int left(Entry e) {
        return Math.max(0, e.required() - e.collectedTotal());
    }

    @Override
    protected void init() {
        sw = Math.min(width - 8, 460);
        sx = (width - sw) / 2;
        sy = 4;
        perPage = Math.max(1, (height - 8 - HEAD - 14) / ROW);
        pages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        int shown = Math.min(perPage, rows.size() - page * perPage);
        sh = HEAD + Math.max(1, shown) * ROW + 14;
        drawn = false;
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        var font = textRenderer;
        dev.materialshare.McClientCompat.fill(matrices, 0, 0, width, height, 0xFF000000);
        dev.materialshare.McClientCompat.fill(matrices, sx, sy, sx + sw, sy + sh, BG);
        int total = 0;
        int got = 0;
        for (Entry e : project.items().values()) {
            total += e.required();
            got += Math.min(e.required(), e.collectedTotal());
        }
        int pct = total == 0 ? 100 : (int) Math.floor(got * 100.0 / total);
        String date = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String right = date + "  " + (page + 1) + "/" + pages;
        // the title is bold (one pixel wider per letter): keep it clear of the date on the right
        int titleRoom = sw - 24 - font.getWidth(right);
        String title = UiText.fit(project.name(), titleRoom - Math.min(project.name().length(), titleRoom / 5));
        dev.materialshare.McClientCompat.text(font, matrices, "§l" + title, sx + 8, sy + 7, 0xFFFFFFFF);
        dev.materialshare.McClientCompat.text(font, matrices, right, sx + sw - 8 - font.getWidth(right), sy + 7, 0xFF9AA4B2);
        int barX = sx + 8;
        String counts = pct + "%  " + got + "/" + total;
        int barW = sw - 16 - 6 - font.getWidth(counts); // the counts take what they need (large totals did not fit in 60 px)
        dev.materialshare.McClientCompat.fill(matrices, barX, sy + 21, barX + barW, sy + 29, LINE);
        dev.materialshare.McClientCompat.fill(matrices, barX, sy + 21, barX + barW * pct / 100, sy + 29, 0xFF35D07F);
        dev.materialshare.McClientCompat.text(font, matrices, counts, barX + barW + 6, sy + 21, 0xFFFFFFFF);
        int cNeed = sx + sw - 220;
        int cGot = sx + sw - 170;
        int cLeft = sx + sw - 120;
        int cWho = sx + sw - 70;
        int y = sy + HEAD - 10;
        dev.materialshare.McClientCompat.text(font, matrices, Lang.t("png.item"), sx + 28, y, 0xFF9AA4B2);
        dev.materialshare.McClientCompat.text(font, matrices, Lang.t("png.need"), cNeed, y, 0xFF9AA4B2);
        dev.materialshare.McClientCompat.text(font, matrices, Lang.t("png.got"), cGot, y, 0xFF9AA4B2);
        dev.materialshare.McClientCompat.text(font, matrices, Lang.t("png.left"), cLeft, y, 0xFF9AA4B2);
        dev.materialshare.McClientCompat.text(font, matrices, Lang.t("png.who"), cWho, y, 0xFF9AA4B2);
        int from = page * perPage;
        int to = Math.min(rows.size(), from + perPage);
        y = sy + HEAD;
        for (int i = from; i < to; i++) {
            Map.Entry<String, Entry> row = rows.get(i);
            Entry e = row.getValue();
            if ((i - from) % 2 == 1) {
                dev.materialshare.McClientCompat.fill(matrices, sx + 4, y - 1, sx + sw - 4, y + ROW - 1, 0xFF1B1F26);
            }
            net.minecraft.util.Identifier key = net.minecraft.util.Identifier.tryParse(row.getKey());
            if (key != null && dev.materialshare.McCompat.hasItem(key)) {
                dev.materialshare.McClientCompat.renderItemIcon(MinecraftClient.getInstance(), matrices,
                        new ItemStack(dev.materialshare.McCompat.item(key)), sx + 8, y);
            }
            int left = left(e);
            int color = left == 0 ? 0xFF35D07F : e.claims().isEmpty() ? 0xFFFF8A65 : 0xFFFFFFFF;
            dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(UiText.itemName(row.getKey()), cNeed - sx - 34), sx + 28, y + 5, color);
            dev.materialshare.McClientCompat.text(font, matrices, String.valueOf(e.required()), cNeed, y + 5, 0xFFDDDDDD);
            dev.materialshare.McClientCompat.text(font, matrices, String.valueOf(e.collectedTotal()), cGot, y + 5, 0xFFDDDDDD);
            dev.materialshare.McClientCompat.text(font, matrices, left == 0 ? "✔" : String.valueOf(left), cLeft, y + 5, color);
            String who = e.claims().isEmpty() ? "-" : e.claims().keySet().stream().map(ClientProjectCache::nameOf)
                    .collect(java.util.stream.Collectors.joining(", "));
            dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(who, sx + sw - 6 - cWho), cWho, y + 5, 0xFFB8C2D0);
            y += ROW;
        }
        if (rows.isEmpty()) {
            dev.materialshare.McClientCompat.text(font, matrices, Lang.t("png.empty"), sx + 8, y + 5, 0xFF9AA4B2);
        }
        dev.materialshare.McClientCompat.text(font, matrices, "Litematica MaterialShare", sx + 8, sy + sh - 11, 0xFF5C6673);
        drawn = true;
    }

    /** Between frames the frame buffer still holds the page drawn last: it is read back here and saved. */
    @Override
    public void tick() {
        if (!drawn) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        double scale = client.getWindow().getScaleFactor();
        try {
            Path dir = client.runDirectory.toPath().resolve("materialshare").resolve("exports");
            java.nio.file.Files.createDirectories(dir);
            String base = ProjectCopy.fileName(project.name(), "");
            Path file = dir.resolve(base + (pages > 1 ? "_" + (page + 1) : "") + ".png");
            dev.materialshare.McClientCompat.saveFrameRegion(client, (int) Math.round(sx * scale), (int) Math.round(sy * scale),
                    (int) Math.round(sw * scale), (int) Math.round(sh * scale), file);
            saved.add(file);
        } catch (java.io.IOException | RuntimeException e) {
            InfoUtils.showGuiMessage(Message.MessageType.ERROR, Lang.t("export.failed", e.getMessage()));
            client.setScreen(parent);
            return;
        }
        page++;
        if (page >= pages) {
            client.setScreen(parent);
            String where = client.runDirectory.toPath().relativize(saved.get(0)).toString();
            String text = saved.size() == 1 ? Lang.t("png.saved", where) : Lang.t("png.saved.many", saved.size(), where);
            InfoUtils.showGuiMessage(Message.MessageType.SUCCESS, text);
            if (client.player != null) {
                client.player.sendMessage(dev.materialshare.McCompat.literal("§a" + text), false);
            }
            return;
        }
        init();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }
}
