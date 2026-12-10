package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.toast.Toast;
import net.minecraft.client.toast.ToastManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/**
 * A notice in the corner in the new look: a glass card with the item (or a mark), a light bar on the left in the colour
 * of the news, a shine when it comes in and a thin line that shows how long it stays. When a whole project is done,
 * paper falls from it. The game slides it in and out like its own notices. Only looks.
 */
final class NeoToast implements Toast {
    enum Kind { ITEM, PROJECT, ASSIGNED, UNASSIGNED }

    private static final long SHOW_MS = 5000;
    private static final int[] PAPER = {NeoTheme.TEAL, NeoTheme.VIOLET, NeoTheme.PINK, NeoTheme.GOLD, NeoTheme.GREEN};

    private final Kind kind;
    private final String title;
    private final String text;
    private final String itemId;
    private final int width;

    NeoToast(Kind kind, String title, String text, String itemId) {
        this.kind = kind;
        this.title = title;
        this.text = text;
        this.itemId = itemId;
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        this.width = Math.max(160, Math.min(270, 40 + Math.max(font.getWidth(title), font.getWidth(text))));
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return 32;
    }

    private int accent() {
        return switch (kind) {
            case ITEM -> NeoTheme.GREEN;
            case PROJECT -> NeoTheme.GOLD;
            case ASSIGNED -> NeoTheme.TEAL;
            case UNASSIGNED -> NeoTheme.PINK;
        };
    }

    @Override
    public Toast.Visibility draw(MatrixStack matrices, ToastManager manager, long startTime) {
        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer font = client.textRenderer;
        boolean anim = NeoAnim.on();
        int w = width;
        int h = getHeight();
        int a = accent();
        int b = kind == Kind.PROJECT ? NeoTheme.PINK : NeoTheme.VIOLET;
        if (!NeoTheme.NEON) {
            // the plain look: the game's tooltip box with the item (if any), the title in yellow and the text
            NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
            NeoPaint.tooltipBox(1, 1, w - 1, h - 1);
            NeoGfx.end();
        } else {
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.halo(0, 2, w, h + 1, 6, 6, 0x70000000, 0);
        NeoPaint.halo(0, 0, w, h, 6, 4, NeoTheme.alpha(a, 0.25F), 0);
        NeoPaint.roundV(0, 0, w, h, 6, 0xF2141B2E, 0xF20B101C);
        NeoPaint.ring(0, 0, w, h, 6, 1, NeoTheme.alpha(a, 0.85F), NeoTheme.alpha(b, 0.6F));
        NeoPaint.roundV(3, 5, 5, h - 5, 1, a, b);
        // how long it stays
        float left = 1.0F - Math.min(1.0F, startTime / (float) SHOW_MS);
        NeoPaint.hgrad(8, h - 3, 8 + (w - 16) * left, h - 2, NeoTheme.alpha(a, 0.7F), NeoTheme.alpha(b, 0.7F));
        if (itemId == null) {
            // a round mark: a check for things done, a dot for news about assignments
            NeoPaint.disc(18, h / 2.0F, 8, NeoTheme.alpha(a, 0.9F), NeoTheme.alpha(b, 0.9F));
            if (kind == Kind.ITEM || kind == Kind.PROJECT) {
                NeoPaint.stroke(14, h / 2.0F, 17, h / 2.0F + 3, 1.6F, 0xFF0B101C);
                NeoPaint.stroke(17, h / 2.0F + 3, 22.5F, h / 2.0F - 3, 1.6F, 0xFF0B101C);
            } else {
                NeoPaint.disc(18, h / 2.0F, 2.5F, 0xFF0B101C, 0xFF0B101C);
            }
        } else {
            NeoPaint.disc(18, h / 2.0F, 12, NeoTheme.alpha(a, 0.25F), 0);
        }
        if (anim && startTime < 900) {
            float p = NeoAnim.easeOutCubic(startTime / 900.0F);
            NeoGfx.end();
            NeoGfx.clip(dev.materialshare.McClientCompat.pose(matrices), 1, 1, w - 2, h - 2);
            NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
            NeoPaint.streak(-30 + (w + 60) * p, 1, h - 1, 34, 10, NeoTheme.alpha(0x50FFFFFF, 1.0F - p));
            NeoGfx.end();
            NeoGfx.unclip();
            NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        }
        if (anim && kind == Kind.PROJECT && startTime < 3200) {
            confetti(w, startTime / 1000.0F);
        }
        NeoGfx.end();
        }
        if (itemId != null) {
            Identifier id = Identifier.tryParse(itemId);
            if (id != null && dev.materialshare.McCompat.hasItem(id)) {
                dev.materialshare.McClientCompat.renderItemIcon(client, matrices, new ItemStack(dev.materialshare.McCompat.item(id)), 10, 8);
            }
        }
        dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(title, w - 40), 32, 7, NeoTheme.NEON ? NeoTheme.TEXT : 0xFFFFFF00);
        dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(text, w - 40), 32, 18, NeoTheme.TEXT_SOFT);
        return startTime >= SHOW_MS ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }

    /** Paper bursting out of the card and falling, the same every time (no random numbers). */
    private static void confetti(int w, float t) {
        for (int i = 0; i < 46; i++) {
            float seed = (float) Math.sin(i * 12.9898) * 43758.547F;
            float r1 = seed - (float) Math.floor(seed);
            float r2 = (float) Math.abs(Math.sin(i * 78.233)) % 1.0F;
            float angle = (float) (Math.PI * (1.05 + 0.9 * r1));
            float speed = 60 + 110 * r2;
            float x0 = w * (0.15F + 0.7F * r2);
            float x = x0 + (float) Math.cos(angle) * speed * t;
            float y = 16 + (float) Math.sin(angle) * speed * t * 0.8F + 160 * t * t;
            float fade = 1.0F - NeoAnim.clamp01((t - 1.8F) / 1.4F);
            int c = NeoTheme.alpha(PAPER[i % PAPER.length], fade);
            float spin = (float) Math.sin(t * (6 + 6 * r1) + i);
            float pw = 1.0F + 1.5F * Math.abs(spin);
            NeoPaint.rect(x - pw, y - 1.2F, x + pw, y + 1.2F, c);
        }
    }
}
