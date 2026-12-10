package dev.materialshare;

import java.util.ArrayDeque;
import java.util.Arrays;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

/**
 * The few drawing calls the new look (client/Neo*) is made of, for Minecraft 1.21.6 and later: the GUI is no longer drawn
 * at once but collected and drawn at the end of the frame, so a batch of triangles becomes one element of the GUI state
 * (each batch on a layer above the last one, so the order of drawing stays as it was). The draw context comes from
 * McClientCompat.pose, which the screens call before drawing.
 */
public final class NeoGfx {
    private NeoGfx() {
    }

    private static DrawContext ctx;
    private static Matrix3x2f matrix = new Matrix3x2f();
    private static int depth;
    /** x, y (float bits) and colour of every corner of the open batch (or of the baking). */
    private static int[] v = new int[3 * 4096];
    private static int n;
    private static boolean baking;

    /** The draw context of the frame (set by McClientCompat.pose). */
    public static void context(DrawContext g) {
        ctx = g;
    }

    public static void begin(Matrix3x2fStack m) {
        if (depth++ > 0) {
            return;
        }
        matrix = new Matrix3x2f(m);
        n = 0;
    }

    /** A plain matrix stack (the room behind the screens is drawn without one): no move. */
    public static void begin(MatrixStack m) {
        if (depth++ > 0) {
            return;
        }
        matrix = new Matrix3x2f();
        n = 0;
    }

    public static void end() {
        if (--depth > 0) {
            return;
        }
        depth = 0;
        if (n > 0 && ctx != null) {
            ctx.state.goUpLayer();
            ScreenRect scissor = ctx.scissorStack.peekLast();
            ctx.state.addSimpleElement(new Tris(Arrays.copyOf(v, n), scissor));
        }
        n = 0;
    }

    public static void tri(float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        put(x1, y1, c1);
        put(x2, y2, c2);
        put(x3, y3, c3);
    }

    private static void put(float x, float y, int c) {
        if (n + 3 > v.length) {
            v = Arrays.copyOf(v, v.length * 2);
        }
        if (!baking) {
            Vector2f p = matrix.transformPosition(new Vector2f(x, y));
            x = p.x;
            y = p.y;
        }
        v[n++] = Float.floatToRawIntBits(x);
        v[n++] = Float.floatToRawIntBits(y);
        v[n++] = c;
    }

    /** Triangles as quads (the last corner twice) for the GUI pipeline. */
    private record Tris(int[] v, ScreenRect scissor) implements SimpleGuiElementRenderState {
        @Override
        public void setupVertices(VertexConsumer vc, float z) {
            for (int i = 0; i + 8 < v.length; i += 9) {
                for (int k = 0; k < 4; k++) {
                    int o = i + Math.min(k, 2) * 3;
                    vc.vertex(Float.intBitsToFloat(v[o]), Float.intBitsToFloat(v[o + 1]), z).color(v[o + 2]);
                }
            }
        }

        @Override
        public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.empty();
        }

        @Override
        public ScreenRect scissorArea() {
            return scissor;
        }

        @Override
        public ScreenRect bounds() {
            float x1 = Float.MAX_VALUE;
            float y1 = Float.MAX_VALUE;
            float x2 = -Float.MAX_VALUE;
            float y2 = -Float.MAX_VALUE;
            for (int i = 0; i + 2 < v.length; i += 3) {
                float x = Float.intBitsToFloat(v[i]);
                float y = Float.intBitsToFloat(v[i + 1]);
                x1 = Math.min(x1, x);
                y1 = Math.min(y1, y);
                x2 = Math.max(x2, x);
                y2 = Math.max(y2, y);
            }
            ScreenRect r = new ScreenRect((int) Math.floor(x1), (int) Math.floor(y1),
                    Math.max(1, (int) Math.ceil(x2 - Math.floor(x1))), Math.max(1, (int) Math.ceil(y2 - Math.floor(y1))));
            return scissor == null ? r : r.intersection(scissor);
        }
    }

    // ---- baked triangles ----

    /** Starts triangles that are kept (in GUI coordinates, no matrix). */
    public static void beginBake() {
        depth = 0;
        baking = true;
        n = 0;
    }

    public static Object endBake(Object old) {
        baking = false;
        int[] done = Arrays.copyOf(v, n);
        n = 0;
        return done;
    }

    public static void drawBaked(Object handle, Matrix3x2fStack m) {
        if (handle instanceof int[] b && b.length > 0) {
            begin(m);
            addBaked(b);
            end();
        }
    }

    public static void drawBaked(Object handle, MatrixStack m) {
        if (handle instanceof int[] b && b.length > 0) {
            begin(m);
            addBaked(b);
            end();
        }
    }

    private static void addBaked(int[] b) {
        for (int i = 0; i + 2 < b.length; i += 3) {
            put(Float.intBitsToFloat(b[i]), Float.intBitsToFloat(b[i + 1]), b[i + 2]);
        }
    }

    // ---- clipping ----

    private static final ArrayDeque<float[]> CLIPS = new ArrayDeque<>();

    /**
     * Clips drawing to this rectangle, given in the coordinates of {@code m} (so it moves and scales with the drawing).
     * Nested clips are cut to the clip around them; every clip needs its {@link #unclip()}.
     */
    public static void clip(Matrix3x2fStack m, float x, float y, float w, float h) {
        Vector2f a = m.transformPosition(new Vector2f(x, y));
        Vector2f b = m.transformPosition(new Vector2f(x + w, y + h));
        clipRect(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.max(a.x, b.x), Math.max(a.y, b.y));
    }

    public static void clip(MatrixStack m, float x, float y, float w, float h) {
        clipRect(x, y, x + w, y + h);
    }

    private static void clipRect(float x1, float y1, float x2, float y2) {
        float[] r = {x1, y1, x2, y2};
        float[] outer = CLIPS.peek();
        if (outer != null) {
            r[0] = Math.max(r[0], outer[0]);
            r[1] = Math.max(r[1], outer[1]);
            r[2] = Math.max(r[0], Math.min(r[2], outer[2]));
            r[3] = Math.max(r[1], Math.min(r[3], outer[3]));
        }
        CLIPS.push(r);
        if (ctx != null) {
            ctx.enableScissor((int) Math.floor(r[0]), (int) Math.floor(r[1]), (int) Math.ceil(r[2]), (int) Math.ceil(r[3]));
        }
    }

    public static void unclip() {
        if (CLIPS.poll() != null && ctx != null) {
            ctx.disableScissor();
        }
    }

    /** The clip that is open now (null = none). */
    public static float[] openClip() {
        return CLIPS.peek();
    }

    // ---- text ----

    public static void text(net.minecraft.client.font.TextRenderer font, DrawContext g, net.minecraft.text.OrderedText text,
                            float x, float y, int color) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.drawText(font, text, 0, 0, color, true);
        g.getMatrices().popMatrix();
    }
}
