package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;

/**
 * The room behind the screens of the new look: a dark drafting table with a faint blueprint grid, slow teal, violet and
 * pink light drifting across it, and darker edges. It moves very slowly (a full turn takes about half a minute) so it
 * never pulls the eye from the buttons. Also the top bar (with the way to this screen) and the lines of light of the
 * reveal and of the transitions.
 *
 * <p>Light on the computer: the grid and the dark edges never move, so they are handed to the graphics card once (again
 * only when the window changes size) instead of being sent every frame; only the three lights are drawn each frame.
 */
public final class NeoBackground {
    private NeoBackground() {
    }

    private static final int GRID = 12;
    private static final int BAR_H = 23;

    /** False only for the measurement (to compare with drawing everything every frame). */
    static boolean useCache = true;
    private static Object baked;
    private static int bakedW;
    private static int bakedH;

    /** The room behind the screens; pose is a plain matrix stack (a fresh one where the screen has none to give). */
    public static void draw(MatrixStack pose, int w, int h) {
        if (!NeoTheme.NEON) {
            // the plain look: the game's dimmed background of a screen opened in a world
            NeoGfx.begin(pose);
            NeoPaint.vgrad(0, 0, w, h, NeoTheme.BG_TOP, NeoTheme.BG_BOTTOM);
            NeoGfx.end();
            return;
        }
        long t0 = System.nanoTime();
        boolean anim = NeoAnim.on();
        double t = anim ? NeoAnim.now() / 1000.0 : 4.0;
        NeoGfx.begin(pose);
        NeoPaint.vgrad(0, 0, w, h, NeoTheme.BG_TOP, NeoTheme.BG_BOTTOM);
        // the drifting light
        float big = Math.max(w, h);
        light((float) (w * (0.22 + 0.10 * Math.sin(t * 0.21))), (float) (h * (0.30 + 0.12 * Math.cos(t * 0.17))), big * 0.55F,
                NeoTheme.alpha(NeoTheme.TEAL, 0.13F));
        light((float) (w * (0.80 + 0.08 * Math.cos(t * 0.19))), (float) (h * (0.70 + 0.10 * Math.sin(t * 0.23))), big * 0.60F,
                NeoTheme.alpha(NeoTheme.VIOLET, 0.16F));
        light((float) (w * (0.55 + 0.25 * Math.sin(t * 0.11))), (float) (h * (1.05 + 0.05 * Math.cos(t * 0.13))), big * 0.45F,
                NeoTheme.alpha(NeoTheme.PINK, 0.07F));
        if (!useCache) {
            still(w, h);
        }
        NeoGfx.end();
        if (useCache) {
            if (baked == null || w != bakedW || h != bakedH) {
                NeoGfx.beginBake();
                still(w, h);
                baked = NeoGfx.endBake(baked);
                bakedW = w;
                bakedH = h;
            }
            NeoGfx.drawBaked(baked, pose);
        }
        NeoAnim.perfBackground += System.nanoTime() - t0;
    }

    /** What never moves: the blueprint grid (dots, a small cross every fourth line) and the darker edges. */
    private static void still(int w, int h) {
        int dot = 0x0FCFE3FF;
        int cross = 0x15CFE3FF;
        for (int gy = GRID; gy < h; gy += GRID) {
            for (int gx = GRID; gx < w; gx += GRID) {
                boolean major = (gx / GRID) % 4 == 0 && (gy / GRID) % 4 == 0;
                if (major) {
                    NeoPaint.rect(gx - 2, gy, gx + 3, gy + 1, cross);
                    NeoPaint.rect(gx, gy - 2, gx + 1, gy, cross);
                    NeoPaint.rect(gx, gy + 1, gx + 1, gy + 3, cross);
                } else {
                    NeoPaint.rect(gx, gy, gx + 1, gy + 1, dot);
                }
            }
        }
        int edge = 0x70000000;
        float v = Math.min(60, Math.min(w, h) / 5.0F);
        NeoPaint.vgrad(0, 0, w, v, edge, 0);
        NeoPaint.vgrad(0, h - v, w, h, 0, edge);
        NeoPaint.hgrad(0, 0, v, h, edge, 0);
        NeoPaint.hgrad(w - v, 0, w, h, 0, edge);
    }

    private static void light(float x, float y, float r, int c) {
        NeoPaint.disc(x, y, r, c, NeoTheme.alpha(c, 0.0F));
    }

    // ---- the top bar ----

    /** The top bar with the way to this screen. */
    public static void header(MatrixStack matrices, TextRenderer font, String title, int w) {
        if (!NeoTheme.NEON) {
            // the plain look: malilib's title line ("Screen => Screen => This screen", white, top left)
            dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(title, w - 20), 10, 8, NeoTheme.TEXT);
            return;
        }
        bar(matrices, w);
        titles(matrices, font, title, w, 1.0F, 0.0F);
    }

    /** The top bar while one screen gives way to another: the old way slides out, the new one in. */
    static void headerTransition(MatrixStack matrices, TextRenderer font, String oldTitle, String newTitle, int w, float e, int dir) {
        bar(matrices, w);
        // one after the other (never both at once): the old way leaves in the first half, the new one comes in the second
        float out = NeoAnim.clamp01(e * 2.0F);
        float in = NeoAnim.clamp01(e * 2.0F - 1.0F);
        if (out < 1.0F) {
            titles(matrices, font, oldTitle, w, 1.0F - out, -dir * 18.0F * out);
        }
        if (in > 0.0F) {
            titles(matrices, font, newTitle, w, in, dir * 18.0F * (1.0F - in));
        }
    }

    /**
     * A glass strip with a small schematic cube and a line of light along its lower edge, with a spark that runs along it
     * now and then.
     */
    private static void bar(MatrixStack matrices, int w) {
        boolean anim = NeoAnim.on();
        long now = NeoAnim.now();
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.vgrad(0, 0, w, BAR_H, NeoTheme.HEADER, NeoTheme.alpha(NeoTheme.HEADER, 0.55F));
        NeoPaint.hgrad(0, BAR_H, w * 0.45F, BAR_H + 1, NeoTheme.alpha(NeoTheme.TEAL, 0.85F), NeoTheme.alpha(NeoTheme.VIOLET, 0.75F));
        NeoPaint.hgrad(w * 0.45F, BAR_H, w, BAR_H + 1, NeoTheme.alpha(NeoTheme.VIOLET, 0.75F), NeoTheme.alpha(NeoTheme.VIOLET, 0.0F));
        NeoPaint.vgrad(0, BAR_H + 1, w * 0.6F, BAR_H + 5, NeoTheme.alpha(NeoTheme.TEAL, 0.12F), 0);
        if (anim) {
            float p = (now % 5200) / 2600.0F;
            if (p < 1.0F) {
                float sx = -40 + (w + 80) * NeoAnim.easeOutCubic(p);
                float fade = 1.0F - Math.max(0.0F, (sx / w - 0.55F) / 0.45F);
                NeoPaint.disc(sx, BAR_H + 0.5F, 22, NeoTheme.alpha(0xFFFFFFFF, 0.55F * fade), 0x00FFFFFF);
                NeoPaint.hgrad(sx - 50, BAR_H, sx, BAR_H + 1, 0x00FFFFFF, NeoTheme.alpha(0xFFFFFFFF, 0.9F * fade));
            }
        }
        float bob = anim ? (float) Math.sin(now / 700.0) * 0.8F : 0.0F;
        cube(9.5F, 11.5F + bob, 6.0F);
        NeoGfx.end();
    }

    /**
     * The way to this screen: the screens it was opened from as small tags (the nearest last, the far ones dropped when
     * there is no room), then the name of this screen, bright. The name of the mod sits on the right when there is room.
     */
    private static void titles(MatrixStack matrices, TextRenderer font, String title, int w, float a, float dx) {
        if (a < 0.03F) {
            return;
        }
        String[] parts = title.split(" => ");
        String current = parts[parts.length - 1];
        int x0 = 21 + Math.round(dx);
        int right = w - 10;
        String brand = "MaterialShare";
        int brandW = font.getWidth(brand);
        int currentW = Math.min(font.getWidth(current), right - x0);
        // the tags that fit, nearest first
        int room = right - x0 - currentW - 8;
        java.util.List<String> tags = new java.util.ArrayList<>();
        int used = 0;
        for (int i = parts.length - 2; i >= 0; i--) {
            String tag = UiText.fit(parts[i], 110);
            int tw = font.getWidth(tag) + 8 + 10;
            if (used + tw > room) {
                if (i >= 0 && used + 22 <= room) {
                    tags.add(0, "…");
                    used += font.getWidth("…") + 8 + 10;
                }
                break;
            }
            tags.add(0, tag);
            used += tw;
        }
        boolean showBrand = right - x0 - used - currentW > brandW + 24;
        int x = x0;
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        int tx = x;
        for (String tag : tags) {
            int tw = font.getWidth(tag);
            NeoPaint.roundV(tx, 6, tx + tw + 8, 18, 4, NeoTheme.alpha(0x701A2440, a), NeoTheme.alpha(0x70121A30, a));
            NeoPaint.ring(tx, 6, tx + tw + 8, 18, 4, 1, NeoTheme.alpha(0x30FFFFFF, a), NeoTheme.alpha(0x18FFFFFF, a));
            tx += tw + 8 + 10;
        }
        NeoGfx.end();
        for (String tag : tags) {
            int tw = font.getWidth(tag);
            dev.materialshare.McClientCompat.text(font, matrices, tag, x + 4, 8, NeoTheme.alpha(NeoTheme.TEXT_DIM, a));
            dev.materialshare.McClientCompat.text(font, matrices, "›", x + tw + 10, 8, NeoTheme.alpha(NeoTheme.TEAL, 0.8F * a));
            x += tw + 8 + 10;
        }
        dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(current, right - x), x, 8, NeoTheme.alpha(NeoTheme.TEXT, a));
        if (showBrand) {
            dev.materialshare.McClientCompat.text(font, matrices, brand, w - brandW - 10, 8, NeoTheme.alpha(NeoTheme.TEXT_DIM, 0.55F * a));
        }
    }

    /** A cube seen from above at an angle: top teal, left violet, right a darker violet. */
    private static void cube(float cx, float cy, float s) {
        float hx = s * 0.866F;
        float hy = s * 0.5F;
        int top = NeoTheme.TEAL;
        int left = NeoTheme.VIOLET;
        int right = NeoTheme.mix(NeoTheme.VIOLET, 0xFF0A0E19, 0.45F);
        NeoPaint.disc(cx, cy, s * 2.2F, NeoTheme.alpha(NeoTheme.TEAL, 0.22F), 0x0038E1C9);
        NeoGfx.tri(cx, cy - s, top, cx + hx, cy - s + hy, top, cx, cy, NeoTheme.mix(top, 0xFFFFFFFF, 0.25F));
        NeoGfx.tri(cx, cy - s, top, cx, cy, NeoTheme.mix(top, 0xFFFFFFFF, 0.25F), cx - hx, cy - s + hy, top);
        NeoGfx.tri(cx - hx, cy - s + hy, left, cx, cy, left, cx, cy + s, NeoTheme.mix(left, 0xFF000000, 0.2F));
        NeoGfx.tri(cx - hx, cy - s + hy, left, cx, cy + s, NeoTheme.mix(left, 0xFF000000, 0.2F), cx - hx, cy + hy, left);
        NeoGfx.tri(cx, cy, right, cx + hx, cy - s + hy, right, cx + hx, cy + hy, right);
        NeoGfx.tri(cx, cy, right, cx + hx, cy + hy, right, cx, cy + s, right);
    }

    // ---- the lines of light ----

    /** The reveal from Litematica: everything under the line is still covered, a line of light runs down. */
    static void curtain(MatrixStack matrices, int w, int h, float line) {
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.vgrad(0, line - 16, w, line, NeoTheme.alpha(NeoTheme.CURTAIN, 0.0F), NeoTheme.CURTAIN);
        NeoPaint.rect(0, line, w, h, NeoTheme.CURTAIN);
        NeoPaint.vgrad(0, line - 10, w, line, 0, NeoTheme.alpha(NeoTheme.TEAL, 0.18F));
        beam(w, line, 1.0F, 1);
        NeoGfx.end();
    }

    /**
     * The line between the new screen and the old one in a transition: a bright beam with a wide soft glow on the side of
     * the new screen, and sparks drifting along it.
     */
    static void wipeLine(MatrixStack matrices, int w, float line, float e, int dir) {
        float strength = (float) Math.sin(Math.PI * Math.min(1.0F, e * 1.1F));
        if (strength <= 0.01F) {
            return;
        }
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        // the glow on the side of the new screen
        float glow = 26.0F;
        if (dir > 0) {
            NeoPaint.vgrad(0, line - glow, w, line, 0, NeoTheme.alpha(NeoTheme.TEAL, 0.22F * strength));
        } else {
            NeoPaint.vgrad(0, line, w, line + glow, NeoTheme.alpha(NeoTheme.VIOLET, 0.22F * strength), 0);
        }
        // the shadow on the side of the old screen
        if (dir > 0) {
            NeoPaint.vgrad(0, line, w, line + 14, NeoTheme.alpha(0xFF000000, 0.45F * strength), 0);
        } else {
            NeoPaint.vgrad(0, line - 14, w, line, 0, NeoTheme.alpha(0xFF000000, 0.45F * strength));
        }
        beam(w, line, strength, dir);
        // sparks along the beam
        float t = NeoAnim.now() / 1000.0F;
        for (int i = 0; i < 18; i++) {
            float speed = 40 + (i * 37) % 70;
            float x = ((i * 97.0F + t * speed * (i % 2 == 0 ? 1 : -1)) % w + w) % w;
            float twinkle = 0.5F + 0.5F * (float) Math.sin(t * 9 + i * 1.7);
            int c = i % 3 == 0 ? 0xFFFFFFFF : i % 3 == 1 ? NeoTheme.TEAL : NeoTheme.VIOLET;
            NeoPaint.disc(x, line + 0.5F, 3.0F + 2.0F * twinkle, NeoTheme.alpha(c, 0.7F * twinkle * strength), 0);
        }
        NeoGfx.end();
    }

    /** A line of light across the screen: teal on the left, violet on the right, clear at both ends. */
    private static void beam(int w, float line, float a, int dir) {
        int left = dir > 0 ? NeoTheme.TEAL : NeoTheme.VIOLET;
        int right = dir > 0 ? NeoTheme.VIOLET : NeoTheme.TEAL;
        NeoPaint.quad(0, line - 0.5F, w * 0.5F, line + 1.5F, NeoTheme.alpha(left, 0.0F), NeoTheme.alpha(left, 0.95F * a),
                NeoTheme.alpha(left, 0.0F), NeoTheme.alpha(left, 0.95F * a));
        NeoPaint.quad(w * 0.5F, line - 0.5F, w, line + 1.5F, NeoTheme.alpha(right, 0.95F * a), NeoTheme.alpha(right, 0.0F),
                NeoTheme.alpha(right, 0.95F * a), NeoTheme.alpha(right, 0.0F));
        NeoPaint.hgrad(w * 0.2F, line, w * 0.5F, line + 1, 0x00FFFFFF, NeoTheme.alpha(0xFFFFFFFF, 0.8F * a));
        NeoPaint.hgrad(w * 0.5F, line, w * 0.8F, line + 1, NeoTheme.alpha(0xFFFFFFFF, 0.8F * a), 0x00FFFFFF);
    }
}
