package dev.materialshare;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vector4f;
import org.lwjgl.opengl.GL11;

/**
 * The few drawing calls the new look (client/Neo*) is made of: coloured triangles in one batch, triangles baked once
 * into the graphics card (for what never moves, like the grid of the background), clip rectangles that nest and follow
 * the moved and scaled drawing of the screen transitions, and the text of tooltips. Everything round, soft or glowing is
 * built from these triangles, so a new Minecraft version only needs this file. (1.16: no shaders, the fixed GL state.)
 */
public final class NeoGfx {
    private NeoGfx() {
    }

    /** The buffers already freed (VertexBuffer has no isClosed on 1.16). */
    private static final java.util.Set<VertexBuffer> CLOSED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private static BufferBuilder buf;
    private static Matrix4f matrix;
    private static int depth;
    private static final Matrix4f IDENTITY = identity();

    private static Matrix4f identity() {
        Matrix4f m = new Matrix4f();
        m.loadIdentity();
        return m;
    }

    /** Starts a batch of triangles (nested calls join the open batch). */
    public static void begin(MatrixStack matrices) {
        if (depth++ > 0) {
            return;
        }
        matrix = matrices.peek().getModel();
        buf = Tessellator.getInstance().getBuffer();
        buf.begin(GL11.GL_TRIANGLES, VertexFormats.POSITION_COLOR);
    }

    public static void end() {
        if (--depth > 0) {
            return;
        }
        depth = 0;
        state();
        Tessellator.getInstance().draw();
        unstate();
    }

    private static void state() {
        RenderSystem.disableTexture();
        RenderSystem.enableBlend();
        RenderSystem.disableAlphaTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void unstate() {
        RenderSystem.shadeModel(GL11.GL_FLAT);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableAlphaTest();
        RenderSystem.enableTexture();
    }

    public static void tri(float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        vertex(x1, y1, c1);
        vertex(x2, y2, c2);
        vertex(x3, y3, c3);
    }

    private static void vertex(float x, float y, int c) {
        buf.vertex(matrix, x, y, 0.0F).color((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, (c >>> 24) & 0xFF).next();
    }

    // ---- baked triangles ----

    /** Starts triangles that are kept on the graphics card (in GUI coordinates, no matrix). */
    public static void beginBake() {
        depth = 1;
        matrix = IDENTITY;
        buf = Tessellator.getInstance().getBuffer();
        buf.begin(GL11.GL_TRIANGLES, VertexFormats.POSITION_COLOR);
    }

    /** Ends the baking; {@code old} (a handle from an earlier bake, or null) is freed. */
    public static Object endBake(Object old) {
        depth = 0;
        if (old instanceof VertexBuffer) {
            ((VertexBuffer) old).close();
            CLOSED.add((VertexBuffer) old);
        }
        buf.end();
        VertexBuffer vb = new VertexBuffer(VertexFormats.POSITION_COLOR);
        vb.upload(buf);
        return vb;
    }

    /** Draws baked triangles under the given matrix. */
    public static void drawBaked(Object handle, MatrixStack matrices) {
        if (!(handle instanceof VertexBuffer) || CLOSED.contains(handle)) {
            return;
        }
        VertexBuffer vb = (VertexBuffer) handle;
        state();
        vb.bind();
        VertexFormats.POSITION_COLOR.startDrawing(0L);
        vb.draw(matrices.peek().getModel(), GL11.GL_TRIANGLES);
        VertexBuffer.unbind();
        VertexFormats.POSITION_COLOR.endDrawing();
        unstate();
    }

    // ---- clipping ----

    private static final ArrayDeque<float[]> CLIPS = new ArrayDeque<>();

    /**
     * Clips drawing to this rectangle, given in the coordinates of {@code matrices} (so it moves and scales with the
     * drawing). Nested clips are cut to the clip around them; every clip needs its {@link #unclip()}.
     */
    public static void clip(MatrixStack matrices, float x, float y, float w, float h) {
        Matrix4f m = matrices.peek().getModel();
        Vector4f a = new Vector4f(x, y, 0.0F, 1.0F);
        a.transform(m);
        Vector4f b = new Vector4f(x + w, y + h, 0.0F, 1.0F);
        b.transform(m);
        float[] r = {Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY())};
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

    public static void text(net.minecraft.client.font.TextRenderer font, MatrixStack matrices, net.minecraft.text.OrderedText text,
                            float x, float y, int color) {
        font.drawWithShadow(matrices, text, x, y, color);
    }
}
