package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;

/** Small parts of the new look used by several screens: the page dots and the thin progress lines. */
final class NeoWidgets {
    private NeoWidgets() {
    }

    private static String dotsKey = "";
    private static float dotsPos;
    private static long dotsFrame;

    /**
     * Where the reader is among the pages: a dot per page, the current one a longer lit pill that slides over when the
     * page changes, then "2 / 5". With many pages (or little room) a line that fills up instead of the dots.
     * {@code y} is the middle of the row.
     */
    static void pageDots(MatrixStack matrices, TextRenderer font, int x, int y, int page, int pages, int maxW) {
        String label = (page + 1) + " / " + pages;
        int labelW = font.getWidth(label);
        String key = (NeoAnim.keyScreen != null ? NeoAnim.keyScreen : String.valueOf(net.minecraft.client.MinecraftClient.getInstance().currentScreen == null
                ? "" : net.minecraft.client.MinecraftClient.getInstance().currentScreen.getClass().getName())) + "|" + pages;
        long now = NeoAnim.now();
        if (!key.equals(dotsKey) || !NeoAnim.on()) {
            dotsKey = key;
            dotsPos = page;
        } else if (NeoAnim.keyScreen == null) {
            float dt = Math.min(0.1F, (now - dotsFrame) / 1000.0F);
            dotsPos = NeoAnim.approach(dotsPos, page, dt, 12.0F);
        }
        dotsFrame = now;
        float pos = NeoAnim.keyScreen != null ? page : dotsPos;
        int step = 10;
        int dotsW = pages * step;
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        int textX;
        if (pages <= 12 && dotsW + 8 + labelW <= maxW) {
            for (int i = 0; i < pages; i++) {
                float near = Math.max(0.0F, 1.0F - Math.abs(i - pos));
                float cx = x + 5 + i * step;
                float half = 2.0F + 4.0F * near;
                int left = NeoTheme.mix(NeoTheme.alpha(NeoTheme.TEXT_SOFT, 0.31F), NeoTheme.TEAL, near);
                int right = NeoTheme.mix(NeoTheme.alpha(NeoTheme.TEXT_SOFT, 0.31F), NeoTheme.VIOLET, near);
                if (near > 0.05F) {
                    NeoPaint.halo(cx - half, y - 2, cx + half, y + 2, 2, 3, NeoTheme.alpha(NeoTheme.TEAL, 0.35F * near), 0);
                }
                NeoPaint.roundH(cx - half, y - 2, cx + half, y + 2, 2, left, right);
            }
            textX = x + dotsW + 6;
        } else {
            int barW = Math.max(20, Math.min(90, maxW - labelW - 8));
            NeoPaint.roundV(x, y - 1.5F, x + barW, y + 1.5F, 1.5F, NeoTheme.TRACK, NeoTheme.TRACK);
            float fx = x + barW * (pos + 1) / pages;
            NeoPaint.roundH(x, y - 1.5F, fx, y + 1.5F, 1.5F, NeoTheme.TEAL, NeoTheme.VIOLET);
            textX = x + barW + 6;
        }
        NeoGfx.end();
        dev.materialshare.McClientCompat.text(font, matrices, label, textX, y - 4, NeoTheme.TEXT_DIM);
    }

    /**
     * A thin line of progress (call between NeoGfx.begin and end): a dark track, teal to violet while collecting, green
     * when done, with a soft glow; a full one has a shimmer running along it.
     */
    static void progress(float x, float y, float w, float h, double ratio, boolean done) {
        NeoPaint.roundV(x, y, x + w, y + h, h / 2, NeoTheme.TRACK, NeoTheme.TRACK);
        float fx = x + w * (float) Math.max(0.0, Math.min(1.0, ratio));
        if (fx <= x + 0.5F) {
            return;
        }
        int left = done ? NeoTheme.GREEN : NeoTheme.TEAL;
        int right = done ? NeoTheme.mix(NeoTheme.GREEN, NeoTheme.TEAL, 0.5F) : NeoTheme.VIOLET;
        NeoPaint.halo(x, y, fx, y + h, h / 2, 3, NeoTheme.alpha(left, 0.35F), 0);
        NeoPaint.roundH(x, y, fx, y + h, h / 2, left, right);
        if (done && NeoAnim.on()) {
            float p = (NeoAnim.now() % 2400) / 2400.0F;
            float sx = x + (fx - x) * p;
            NeoPaint.hgrad(Math.max(x, sx - 20), y, sx, y + h, 0x00FFFFFF, 0xA0FFFFFF);
        }
    }

    /**
     * What a screen shows when its list is empty: a faint outline of a schematic cube floating above the words, so an
     * empty screen still looks finished.
     */
    static void emptyMark(MatrixStack matrices, float cx, float cy) {
        if (!NeoTheme.NEON) {
            return;
        }
        float bob = NeoAnim.on() ? (float) Math.sin(NeoAnim.now() / 900.0) * 1.5F : 0.0F;
        float s = 12.0F;
        float hx = s * 0.866F;
        float hy = s * 0.5F;
        float y = cy + bob;
        int c = NeoTheme.alpha(NeoTheme.TEAL, 0.55F);
        int c2 = NeoTheme.alpha(NeoTheme.VIOLET, 0.55F);
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.disc(cx, y, s * 2.4F, NeoTheme.alpha(NeoTheme.TEAL, 0.10F), 0);
        float t = 1.2F;
        NeoPaint.stroke(cx, y - s, cx + hx, y - s + hy, t, c);
        NeoPaint.stroke(cx + hx, y - s + hy, cx, y, t, c);
        NeoPaint.stroke(cx, y, cx - hx, y - s + hy, t, c);
        NeoPaint.stroke(cx - hx, y - s + hy, cx, y - s, t, c);
        NeoPaint.stroke(cx - hx, y - s + hy, cx - hx, y + hy, t, c2);
        NeoPaint.stroke(cx + hx, y - s + hy, cx + hx, y + hy, t, c2);
        NeoPaint.stroke(cx, y, cx, y + s, t, c2);
        NeoPaint.stroke(cx - hx, y + hy, cx, y + s, t, c2);
        NeoPaint.stroke(cx + hx, y + hy, cx, y + s, t, c2);
        NeoGfx.end();
    }
}
