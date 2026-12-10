package dev.materialshare.client;

import dev.materialshare.NeoGfx;

/**
 * Shapes of the new look, made of the triangles of {@link NeoGfx} (call them between {@code NeoGfx.begin} and
 * {@code NeoGfx.end}): rounded rectangles with a colour per corner, soft halos (glow and shadow), rings and discs.
 * In the plain look ({@link NeoTheme#NEON} false) the rounded shapes are square, rings are thin square frames, and the
 * glows (halos, discs that fade out) are not drawn.
 */
final class NeoPaint {
    private NeoPaint() {
    }

    private static final int SEG = 6;

    static void rect(float x1, float y1, float x2, float y2, int c) {
        quad(x1, y1, x2, y2, c, c, c, c);
    }

    static void quad(float x1, float y1, float x2, float y2, int tl, int tr, int bl, int br) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        NeoGfx.tri(x1, y1, tl, x2, y1, tr, x2, y2, br);
        NeoGfx.tri(x1, y1, tl, x2, y2, br, x1, y2, bl);
    }

    static void vgrad(float x1, float y1, float x2, float y2, int top, int bottom) {
        quad(x1, y1, x2, y2, top, top, bottom, bottom);
    }

    static void hgrad(float x1, float y1, float x2, float y2, int left, int right) {
        quad(x1, y1, x2, y2, left, right, left, right);
    }

    /** The outline of a rounded rectangle, clockwise from the left end of the top left corner: x, y, x, y... */
    private static final float[][] CENTRES = new float[4][2];
    private static final float[] SCRATCH_A = new float[4 * (SEG + 1) * 2];
    private static final float[] SCRATCH_B = new float[4 * (SEG + 1) * 2];
    private static final float[] COS = new float[4 * (SEG + 1)];
    private static final float[] SIN = new float[4 * (SEG + 1)];

    static {
        int k = 0;
        for (int c = 0; c < 4; c++) {
            double start = Math.PI * (1.0 + c * 0.5);
            for (int i = 0; i <= SEG; i++) {
                double a = start + (Math.PI / 2.0) * i / SEG;
                COS[k] = (float) Math.cos(a);
                SIN[k++] = (float) Math.sin(a);
            }
        }
    }

    /** Same as {@link #outline(float, float, float, float, float, float[])} into a scratch array (the render thread only). */
    private static float[] outline(float x1, float y1, float x2, float y2, float r) {
        return outline(x1, y1, x2, y2, r, SCRATCH_A);
    }

    private static float[] outline(float x1, float y1, float x2, float y2, float r, float[] p) {
        r = Math.max(0.0F, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2.0F));
        float[][] centres = CENTRES;
        centres[0][0] = x1 + r;
        centres[0][1] = y1 + r;
        centres[1][0] = x2 - r;
        centres[1][1] = y1 + r;
        centres[2][0] = x2 - r;
        centres[2][1] = y2 - r;
        centres[3][0] = x1 + r;
        centres[3][1] = y2 - r;
        int k = 0;
        int n = 0;
        for (int c = 0; c < 4; c++) {
            for (int i = 0; i <= SEG; i++) {
                p[k++] = centres[c][0] + COS[n] * r;
                p[k++] = centres[c][1] + SIN[n++] * r;
            }
        }
        return p;
    }

    private static int at(float x, float y, float x1, float y1, float x2, float y2, int tl, int tr, int bl, int br) {
        float u = x2 > x1 ? (x - x1) / (x2 - x1) : 0.0F;
        float v = y2 > y1 ? (y - y1) / (y2 - y1) : 0.0F;
        return NeoTheme.mix(NeoTheme.mix(tl, tr, u), NeoTheme.mix(bl, br, u), v);
    }

    /** A filled rounded rectangle, its colour blended between the four corners. */
    static void round(float x1, float y1, float x2, float y2, float r, int tl, int tr, int bl, int br) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        if (!NeoTheme.NEON) {
            quad(x1, y1, x2, y2, tl, tr, bl, br);
            return;
        }
        float[] p = outline(x1, y1, x2, y2, r);
        float cx = (x1 + x2) / 2.0F;
        float cy = (y1 + y2) / 2.0F;
        int cc = at(cx, cy, x1, y1, x2, y2, tl, tr, bl, br);
        int n = p.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            NeoGfx.tri(cx, cy, cc, p[i * 2], p[i * 2 + 1], at(p[i * 2], p[i * 2 + 1], x1, y1, x2, y2, tl, tr, bl, br),
                    p[j * 2], p[j * 2 + 1], at(p[j * 2], p[j * 2 + 1], x1, y1, x2, y2, tl, tr, bl, br));
        }
    }

    static void roundV(float x1, float y1, float x2, float y2, float r, int top, int bottom) {
        round(x1, y1, x2, y2, r, top, top, bottom, bottom);
    }

    static void roundH(float x1, float y1, float x2, float y2, float r, int left, int right) {
        round(x1, y1, x2, y2, r, left, right, left, right);
    }

    /** A band around a rounded rectangle, from {@code inner} at its edge to {@code outer} {@code spread} further out. */
    static void halo(float x1, float y1, float x2, float y2, float r, float spread, int inner, int outer) {
        if (x2 <= x1 || y2 <= y1 || spread <= 0.0F || !NeoTheme.NEON) {
            return;
        }
        float[] a = outline(x1, y1, x2, y2, r, SCRATCH_A);
        float[] b = outline(x1 - spread, y1 - spread, x2 + spread, y2 + spread, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2.0F) + spread,
                SCRATCH_B);
        strip(a, b, inner, inner, outer, outer, x1 - spread, y1 - spread, x2 + spread, y2 + spread, false);
    }

    /** A ring along the inside of a rounded rectangle, {@code t} thick, its colour going from left to right. */
    static void ring(float x1, float y1, float x2, float y2, float r, float t, int left, int right) {
        if (x2 - x1 <= 2 * t || y2 - y1 <= 2 * t) {
            return;
        }
        if (!NeoTheme.NEON && r < Math.min(x2 - x1, y2 - y1) / 2.0F - 0.5F) {
            // a frame stays square in the plain look (a ring around a round thing, as the compass, stays round)
            frame(x1, y1, x2, y2, Math.max(1.0F, Math.round(t)), left, right);
            return;
        }
        float rr = Math.min(r, Math.min(x2 - x1, y2 - y1) / 2.0F);
        float[] a = outline(x1, y1, x2, y2, rr, SCRATCH_A);
        float[] b = outline(x1 + t, y1 + t, x2 - t, y2 - t, Math.max(0.0F, rr - t), SCRATCH_B);
        strip(a, b, left, right, left, right, x1, y1, x2, y2, true);
    }

    /** A square frame {@code t} thick along the inside of the rectangle, its colour going from left to right. */
    static void frame(float x1, float y1, float x2, float y2, float t, int left, int right) {
        hgrad(x1, y1, x2, y1 + t, left, right);
        hgrad(x1, y2 - t, x2, y2, left, right);
        rect(x1, y1 + t, x1 + t, y2 - t, left);
        rect(x2 - t, y1 + t, x2, y2 - t, right);
    }

    /**
     * The game's own tooltip box around the rectangle (x1, y1)-(x2, y2) (the text area plus its padding): a nearly black
     * purple face with corners cut off and a purple frame that darkens downwards.
     */
    static void tooltipBox(float x1, float y1, float x2, float y2) {
        int bg = 0xF0100010;
        int top = 0x505000FF;
        int bottom = 0x5028007F;
        rect(x1, y1 - 1, x2, y1, bg);
        rect(x1, y2, x2, y2 + 1, bg);
        rect(x1, y1, x2, y2, bg);
        rect(x1 - 1, y1, x1, y2, bg);
        rect(x2, y1, x2 + 1, y2, bg);
        vgrad(x1, y1 + 1, x1 + 1, y2 - 1, top, bottom);
        vgrad(x2 - 1, y1 + 1, x2, y2 - 1, top, bottom);
        rect(x1, y1, x2, y1 + 1, top);
        rect(x1, y2 - 1, x2, y2, bottom);
    }

    /** Joins two outlines of the same length; colours by place (byX) or inner = a / outer = b. */
    private static void strip(float[] a, float[] b, int ca1, int ca2, int cb1, int cb2, float x1, float y1, float x2, float y2,
                              boolean byX) {
        int n = a.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            int c0 = byX ? at(a[i * 2], 0, x1, 0, x2, 1, ca1, ca2, ca1, ca2) : ca1;
            int c1 = byX ? at(a[j * 2], 0, x1, 0, x2, 1, ca1, ca2, ca1, ca2) : ca1;
            int c2 = byX ? at(b[j * 2], 0, x1, 0, x2, 1, cb1, cb2, cb1, cb2) : cb1;
            int c3 = byX ? at(b[i * 2], 0, x1, 0, x2, 1, cb1, cb2, cb1, cb2) : cb1;
            NeoGfx.tri(a[i * 2], a[i * 2 + 1], c0, a[j * 2], a[j * 2 + 1], c1, b[j * 2], b[j * 2 + 1], c2);
            NeoGfx.tri(a[i * 2], a[i * 2 + 1], c0, b[j * 2], b[j * 2 + 1], c2, b[i * 2], b[i * 2 + 1], c3);
        }
    }

    /** A disc, {@code centre} in the middle and {@code edge} at the rim (soft light when the edge is clear). */
    static void disc(float cx, float cy, float radius, int centre, int edge) {
        if (radius <= 0.0F || (!NeoTheme.NEON && (edge >>> 24) == 0)) {
            return;
        }
        int seg = Math.max(16, Math.min(48, (int) (radius / 2)));
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg;
            double a2 = Math.PI * 2 * (i + 1) / seg;
            NeoGfx.tri(cx, cy, centre, cx + (float) Math.cos(a1) * radius, cy + (float) Math.sin(a1) * radius, edge,
                    cx + (float) Math.cos(a2) * radius, cy + (float) Math.sin(a2) * radius, edge);
        }
    }

    /** A slanted streak of light (clear at both sides, {@code c} in the middle), as for a shine across a button. */
    static void streak(float x, float y1, float y2, float w, float slant, int c) {
        int clear = NeoTheme.alpha(c, 0.0F);
        float h = w / 2.0F;
        // left half: clear -> c, right half: c -> clear; the top is shifted right by `slant`
        NeoGfx.tri(x - h + slant, y1, clear, x + slant, y1, c, x, y2, c);
        NeoGfx.tri(x - h + slant, y1, clear, x, y2, c, x - h, y2, clear);
        NeoGfx.tri(x + slant, y1, c, x + h + slant, y1, clear, x + h, y2, clear);
        NeoGfx.tri(x + slant, y1, c, x + h, y2, clear, x, y2, c);
    }

    /** A straight stroke from (x1, y1) to (x2, y2), {@code t} thick. */
    static void stroke(float x1, float y1, float x2, float y2, float t, int c) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01F) {
            return;
        }
        float nx = -dy / len * t / 2;
        float ny = dx / len * t / 2;
        NeoGfx.tri(x1 + nx, y1 + ny, c, x2 + nx, y2 + ny, c, x2 - nx, y2 - ny, c);
        NeoGfx.tri(x1 + nx, y1 + ny, c, x2 - nx, y2 - ny, c, x1 - nx, y1 - ny, c);
    }

    /** A warning sign: a rounded triangle with an exclamation mark, {@code s} tall, centred on (cx, cy). */
    static void warning(float cx, float cy, float s, int c, int mark) {
        float h = s / 2;
        float w = s * 0.58F;
        disc(cx, cy, s * 1.3F, alpha(c, 0.30F), alpha(c, 0.0F));
        NeoGfx.tri(cx, cy - h, c, cx + w, cy + h, mix(c, 0xFF000000, 0.25F), cx - w, cy + h, mix(c, 0xFF000000, 0.25F));
        rect(cx - 0.8F, cy - h * 0.45F, cx + 0.8F, cy + h * 0.38F, mark);
        rect(cx - 0.8F, cy + h * 0.55F, cx + 0.8F, cy + h * 0.80F, mark);
    }

    private static int alpha(int c, float a) {
        return NeoTheme.alpha(c, a);
    }

    private static int mix(int a, int b, float t) {
        return NeoTheme.mix(a, b, t);
    }
}
