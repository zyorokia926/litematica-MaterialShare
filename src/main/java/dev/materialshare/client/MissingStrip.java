package dev.materialshare.client;

import dev.materialshare.client.config.Configs;
import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** Beside the inventory: what is still missing of the selected project, yours first, with what you carry of it. */
public final class MissingStrip {
    private static final int ROW = 18;

    private MissingStrip() {
    }

    static void onScreenInit(MinecraftClient client, Screen screen, int width, int height) {
        if (screen instanceof InventoryScreen) {
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, matrices, mx, my, delta) -> draw(client, s, matrices));
        }
    }

    record Row(String item, int left, boolean mine) {
    }

    static List<Row> rows(Project p, UUID self) {
        List<Row> mine = new ArrayList<>();
        List<Row> free = new ArrayList<>();
        for (Map.Entry<String, Entry> item : p.items().entrySet()) {
            Entry e = item.getValue();
            int left = e.required() - e.collectedTotal();
            if (left <= 0) {
                continue;
            }
            if (self != null && e.claims().containsKey(self)) {
                mine.add(new Row(item.getKey(), left, true));
            } else if (e.claims().isEmpty()) {
                free.add(new Row(item.getKey(), left, false));
            }
        }
        mine.sort((a, b) -> Integer.compare(b.left(), a.left()));
        free.sort((a, b) -> Integer.compare(b.left(), a.left()));
        mine.addAll(free);
        return mine;
    }

    private static void draw(MinecraftClient client, Screen screen, MatrixStack matrices) {
        if (!Configs.Generic.MISSING_STRIP.getBooleanValue() || client.player == null
                || (screen instanceof InventoryScreen inv && inv.getRecipeBookWidget().isOpen())) {
            return;
        }
        Project p = ClientProjectCache.selected().orElse(null);
        if (p == null) {
            return;
        }
        int right = (screen.width - 176) / 2 - 6;
        int w = Math.min(150, right - 4);
        if (w < 80) {
            return;
        }
        int x = right - w;
        int top = (screen.height - 166) / 2;
        List<Row> rows = rows(p, RowOverlay.selfId());
        int fit = Math.max(1, (screen.height - top - 20) / ROW);
        var font = client.textRenderer;
        dev.materialshare.McClientCompat.fill(matrices, x - 2, top - 2, right + 2, top + 12 + Math.min(fit, Math.max(1, rows.size())) * ROW, 0xB0101418);
        dev.materialshare.McClientCompat.text(font, matrices, UiText.fit("§e" + Lang.t("strip.title", UiText.escapeFormat(p.name())), w), x, top, 0xFFFFFFFF);
        if (rows.isEmpty()) {
            dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(Lang.t("strip.none"), w), x, top + 14, 0xFF80FF90);
            return;
        }
        Map<String, Integer> carried = Inventory.counts(client.player);
        int y = top + 12;
        for (int i = 0; i < rows.size() && i < fit; i++) {
            Row r = rows.get(i);
            Identifier id = Identifier.tryParse(r.item());
            if (id != null && dev.materialshare.McCompat.hasItem(id)) {
                dev.materialshare.McClientCompat.renderItemIcon(client, matrices, new ItemStack(dev.materialshare.McCompat.item(id)), x, y);
            }
            int have = carried.getOrDefault(r.item(), 0);
            String count = (have >= r.left() ? "§a" : have > 0 ? "§e" : "§7") + have + "/" + r.left();
            int cw = font.getWidth(count);
            dev.materialshare.McClientCompat.text(font, matrices, UiText.fit((r.mine() ? "§f" : "§7") + UiText.itemName(r.item()), w - 22 - cw),
                    x + 18, y + 4, 0xFFFFFFFF);
            dev.materialshare.McClientCompat.text(font, matrices, count, right - cw, y + 4, 0xFFFFFFFF);
            y += ROW;
        }
    }
}
