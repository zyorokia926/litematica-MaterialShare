package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;

/**
 * The hover text of the new look: a dark glass card with a thin edge in the colours of the light, the first line bright
 * and the rest softer. It rises a little and fades in when it appears, and always stays inside the screen.
 */
public final class NeoTooltip {
    private NeoTooltip() {
    }

    private static final long APPEAR_MS = 170;
    private static String shownKey = "";
    private static long since;
    private static long lastDrawn;

    /** Lines as malilib gives them (a line may hold several, split at "\n"). */
    public static void draw(MatrixStack matrices, List<String> lines, int mouseX, int mouseY) {
        List<String> split = new ArrayList<>();
        for (String line : lines) {
            for (String part : line.replace("\\n", "\n").split("\n", -1)) {
                split.add(part);
            }
        }
        if (split.isEmpty()) {
            return;
        }
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int w = 0;
        for (String s : split) {
            w = Math.max(w, font.getWidth(s));
        }
        float[] at = open(matrices, split.get(0) + split.size(), w, split.size(), mouseX, mouseY);
        if (at == null) {
            return;
        }
        for (int i = 0; i < split.size(); i++) {
            dev.materialshare.McClientCompat.text(font, matrices, split.get(i), Math.round(at[0]), Math.round(at[1]) + i * 10,
                    NeoTheme.alpha(i == 0 ? NeoTheme.TEXT : NeoTheme.TEXT_SOFT, Math.max(0.05F, at[2])));
        }
        dev.materialshare.McClientCompat.pop(matrices);
    }

    /** Lines as the game's own tooltips have them (already wrapped). */
    public static void drawOrdered(MatrixStack matrices, List<OrderedText> lines, int mouseX, int mouseY) {
        if (lines.isEmpty()) {
            return;
        }
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int w = 0;
        StringBuilder key = new StringBuilder();
        for (OrderedText t : lines) {
            w = Math.max(w, font.getWidth(t));
            key.append(font.getWidth(t)).append(',');
        }
        float[] at = open(matrices, key.toString(), w, lines.size(), mouseX, mouseY);
        if (at == null) {
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            NeoGfx.text(font, matrices, lines.get(i), at[0], at[1] + i * 10, NeoTheme.alpha(i == 0 ? NeoTheme.TEXT : NeoTheme.TEXT_SOFT,
                    Math.max(0.05F, at[2])));
        }
        dev.materialshare.McClientCompat.pop(matrices);
    }

    /** Draws the card and pushes the matrix (popped by the caller); returns the text place and the opacity. */
    private static float[] open(MatrixStack matrices, String key, int textW, int count, int mouseX, int mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();
        long now = NeoAnim.now();
        if (!key.equals(shownKey) || now - lastDrawn > 150) {
            shownKey = key;
            since = now;
        }
        lastDrawn = now;
        float p = NeoAnim.on() ? NeoAnim.easeOutCubic((now - since) / (float) APPEAR_MS) : 1.0F;
        int padX = NeoTheme.NEON ? 7 : 4;
        int padY = NeoTheme.NEON ? 6 : 4;
        int w = textW + padX * 2;
        int h = count * 10 - 2 + padY * 2;
        float x = mouseX + 12;
        if (x + w > sw - 4) {
            x = Math.max(4, mouseX - 12 - w);
        }
        float y = Math.max(4, Math.min(sh - h - 4, mouseY - 14));
        y += (1.0F - p) * 5.0F;
        dev.materialshare.McClientCompat.push(matrices);
        dev.materialshare.McClientCompat.translate(matrices, 0.0, 0.0, 400.0);
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        if (!NeoTheme.NEON) {
            // the plain look: the game's own tooltip box
            NeoPaint.tooltipBox(x + 1, y + 1, x + w - 1, y + h - 1);
            NeoGfx.end();
            return new float[] {x + padX, y + padY, 1.0F};
        }
        NeoPaint.halo(x, y + 2, x + w, y + h + 1, 5, 6, NeoTheme.alpha(0xFF000000, 0.5F * p), 0);
        NeoPaint.roundV(x, y, x + w, y + h, 5, NeoTheme.alpha(0xF5101628, p), NeoTheme.alpha(0xF50B101D, p));
        NeoPaint.ring(x, y, x + w, y + h, 5, 1, NeoTheme.alpha(NeoTheme.TEAL, 0.75F * p), NeoTheme.alpha(NeoTheme.VIOLET, 0.75F * p));
        NeoPaint.hgrad(x + 6, y + 1, x + w * 0.6F, y + 2, NeoTheme.alpha(0x40FFFFFF, p), 0x00FFFFFF);
        NeoGfx.end();
        return new float[] {x + padX, y + padY, p};
    }
}
