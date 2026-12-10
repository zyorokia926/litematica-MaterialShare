package dev.materialshare;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayDeque;
import java.util.Arrays;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * The few drawing calls the new look (client/Neo*) is made of, for Minecraft 1.21.5 (no vertex buffers of our own any more:
 * the GUI render layer draws everything). Triangles go out as quads with the last corner twice; "baked" triangles are kept
 * as numbers and drawn again every frame.
 */
public final class NeoGfx {
    private NeoGfx() {
    }

    private static BufferBuilder buf;
    private static Matrix4f matrix;
    private static int depth;
    private static final Matrix4f IDENTITY = new Matrix4f();
    /** While baking: x, y (float bits) and colour of every corner. */
    private static int[] bake;
    private static int bakeN;

    /** Starts a batch of triangles (nested calls join the open batch). */
    public static void begin(MatrixStack matrices) {
        if (depth++ > 0) {
            return;
        }
        matrix = new Matrix4f(matrices.peek().getPositionMatrix());
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    public static void end() {
        if (--depth > 0) {
            return;
        }
        depth = 0;
        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            RenderLayer.getGui().draw(built);
        }
    }

    public static void tri(float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        if (bake != null) {
            put(x1, y1, c1);
            put(x2, y2, c2);
            put(x3, y3, c3);
            return;
        }
        vertex(x1, y1, c1);
        vertex(x2, y2, c2);
        vertex(x3, y3, c3);
        vertex(x3, y3, c3);
    }

    private static void put(float x, float y, int c) {
        if (bakeN + 3 > bake.length) {
            bake = Arrays.copyOf(bake, bake.length * 2);
        }
        bake[bakeN++] = Float.floatToRawIntBits(x);
        bake[bakeN++] = Float.floatToRawIntBits(y);
        bake[bakeN++] = c;
    }

    private static void vertex(float x, float y, int c) {
        buf.vertex(matrix, x, y, 0.0F).color((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, (c >>> 24) & 0xFF);
    }

    // ---- baked triangles ----

    /** Starts triangles that are kept (in GUI coordinates, no matrix). */
    public static void beginBake() {
        depth = 0;
        bake = new int[3 * 4096];
        bakeN = 0;
    }

    /** Ends the baking; {@code old} (a handle from an earlier bake, or null) is dropped. */
    public static Object endBake(Object old) {
        int[] done = Arrays.copyOf(bake, bakeN);
        bake = null;
        return done;
    }

    /** Draws baked triangles under the given matrix. */
    public static void drawBaked(Object handle, MatrixStack matrices) {
        if (!(handle instanceof int[] v) || v.length == 0) {
            return;
        }
        begin(matrices);
        for (int i = 0; i + 8 < v.length; i += 9) {
            tri(Float.intBitsToFloat(v[i]), Float.intBitsToFloat(v[i + 1]), v[i + 2], Float.intBitsToFloat(v[i + 3]),
                    Float.intBitsToFloat(v[i + 4]), v[i + 5], Float.intBitsToFloat(v[i + 6]), Float.intBitsToFloat(v[i + 7]), v[i + 8]);
        }
        end();
    }

    // ---- clipping ----

    private static final ArrayDeque<float[]> CLIPS = new ArrayDeque<>();

    /**
     * Clips drawing to this rectangle, given in the coordinates of {@code matrices} (so it moves and scales with the
     * drawing). Nested clips are cut to the clip around them; every clip needs its {@link #unclip()}.
     */
    public static void clip(MatrixStack matrices, float x, float y, float w, float h) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        Vector4f a = m.transform(new Vector4f(x, y, 0.0F, 1.0F));
        Vector4f b = m.transform(new Vector4f(x + w, y + h, 0.0F, 1.0F));
        float[] r = {Math.min(a.x, b.x), Math.min(a.y, b.y), Math.max(a.x, b.x), Math.max(a.y, b.y)};
        float[] outer = CLIPS.peek();
        if (outer != null) {
            r[0] = Math.max(r[0], outer[0]);
            r[1] = Math.max(r[1], outer[1]);
            r[2] = Math.max(r[0], Math.min(r[2], outer[2]));
            r[3] = Math.max(r[1], Math.min(r[3], outer[3]));
        }
        CLIPS.push(r);
        apply(r);
    }

    public static void unclip() {
        CLIPS.poll();
        float[] outer = CLIPS.peek();
        if (outer == null) {
            RenderSystem.disableScissor();
        } else {
            apply(outer);
        }
    }

    /** Clips with the screen's own scissor calls in mind: the clip that is open now (null = none). */
    public static float[] openClip() {
        return CLIPS.peek();
    }

    private static void apply(float[] r) {
        MinecraftClient client = MinecraftClient.getInstance();
        double scale = client.getWindow().getScaleFactor();
        int fbH = client.getWindow().getFramebufferHeight();
        int x1 = (int) Math.floor(r[0] * scale);
        int y2 = (int) Math.ceil(r[3] * scale);
        RenderSystem.enableScissor(x1, Math.max(0, fbH - y2), Math.max(0, (int) Math.ceil(r[2] * scale) - x1),
                Math.max(0, y2 - (int) Math.floor(r[1] * scale)));
    }

    // ---- text ----

    public static void text(net.minecraft.client.font.TextRenderer font, net.minecraft.client.gui.DrawContext g, net.minecraft.text.OrderedText text,
                            float x, float y, int color) {
        g.getMatrices().push();
        g.getMatrices().translate(x, y, 0.0F);
        g.drawText(font, text, 0, 0, color, true);
        g.getMatrices().pop();
    }
}
