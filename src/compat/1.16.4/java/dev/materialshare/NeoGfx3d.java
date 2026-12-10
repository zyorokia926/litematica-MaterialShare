package dev.materialshare;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.EmptyBlockView;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * The game-version part of the 3D preview (client/Preview3d*): what a block looks like (its model faces, map colour,
 * tint, whether it is solid), sending finished faces to the graphics card, and drawing them in perspective into a
 * rectangle of the screen. Everything else of the preview does not depend on the game version. (1.16: no shaders; the
 * fixed GL state draws the faces, and the colour factor of a pass (fading in, the pulse of the glow) is not applied.)
 */
public final class NeoGfx3d {
    private NeoGfx3d() {
    }

    /** Ints per vertex of textured faces: x, y, z, u, v (float bits), colour (ARGB). */
    public static final int TEX_STRIDE = 6;
    /** Ints per vertex of coloured faces: x, y, z (float bits), colour (ARGB). */
    public static final int COL_STRIDE = 4;

    public static final int PASS_SOLID = 0;
    public static final int PASS_SEE = 1;
    public static final int PASS_GLOW = 2;

    private static final Direction[] DIRS = Direction.values();
    private static final float[] SHADE = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};
    private static BufferBuilder builder;
    private static Matrix4f projection;
    private static final java.nio.FloatBuffer FB = BufferUtils.createFloatBuffer(16);
    private static final net.minecraft.util.math.Matrix4f IDENTITY = identity();
    private static final net.minecraft.util.Identifier ATLAS = new net.minecraft.util.Identifier("textures/atlas/blocks.png");
    /** The buffers already freed (VertexBuffer has no isClosed on 1.16). */
    private static final java.util.Set<VertexBuffer> CLOSED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private static net.minecraft.util.math.Matrix4f identity() {
        net.minecraft.util.math.Matrix4f m = new net.minecraft.util.math.Matrix4f();
        m.loadIdentity();
        return m;
    }

    /** Multiplies the open GL matrix by a JOML matrix. */
    private static void mult(Matrix4f m) {
        m.get(FB);
        GL11.glMultMatrixf(FB);
    }

    /** A growing list of ints (the faces of a chunk while it is built). */
    public static final class Ints {
        public int[] a = new int[1024];
        public int n;

        public void add(int v) {
            if (n == a.length) {
                a = Arrays.copyOf(a, n * 2);
            }
            a[n++] = v;
        }

        public void addF(float f) {
            add(Float.floatToRawIntBits(f));
        }
    }

    // ---- what a block looks like (asked once per kind of block, on the render thread) ----

    public static boolean opaque(BlockState s) {
        try {
            return s.isOpaqueFullCube(EmptyBlockView.INSTANCE, BlockPos.ORIGIN);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean translucentLayer(BlockState s) {
        try {
            return RenderLayers.getBlockLayer(s) == RenderLayer.getTranslucent();
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean hasModel(BlockState s) {
        return s.getRenderType() == BlockRenderType.MODEL;
    }

    /** The colour of the block on a map (ARGB), for the coarse boxes and for blocks without a model (water, chests). */
    public static int mapColor(BlockState s) {
        try {
            var c = s.getTopMaterialColor(EmptyBlockView.INSTANCE, BlockPos.ORIGIN);
            if (c == null || c.color == 0) {
                return 0x80C8D8E8;
            }
            int alpha = !s.getFluidState().isEmpty() && !hasModel(s) ? 0x99 : 0xFF;
            return alpha << 24 | c.color;
        } catch (RuntimeException e) {
            return 0xFF9AA4C2;
        }
    }

    /** The tints (grass, leaves, water ...) of tint index 0..3, -1 = none. */
    public static int[] tints(BlockState s) {
        int[] t = new int[4];
        for (int i = 0; i < 4; i++) {
            try {
                t[i] = MinecraftClient.getInstance().getBlockColors().getColor(s, null, null, i);
            } catch (RuntimeException e) {
                t[i] = -1;
            }
        }
        return t;
    }

    /** The faces of the block's model towards {@code dir} (0..5 = down, up, north, south, west, east; 6 = no side). */
    public static List<?> quads(BlockState s, int dir) {
        try {
            return MinecraftClient.getInstance().getBlockRenderManager().getModel(s).getQuads(s, dir == 6 ? null : DIRS[dir],
                    new java.util.Random(42L));
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    /** True when the side {@code dir} of {@code a} is not drawn next to {@code b} (glass next to glass). */
    public static boolean sideInvisible(BlockState a, BlockState b, int dir) {
        try {
            return a.isSideInvisible(b, DIRS[dir]);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static int mul(int a, int b) {
        int aa = ((a >>> 24) * (b >>> 24) + 127) / 255;
        int r = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF) + 127) / 255;
        int g = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF) + 127) / 255;
        int bl = ((a & 0xFF) * (b & 0xFF) + 127) / 255;
        return aa << 24 | r << 16 | g << 8 | bl;
    }

    /**
     * Adds the model faces of a block at (x, y, z) (chunk coordinates) that are not hidden, as textured vertices,
     * coloured by the face's shade, its tint and {@code color}.
     */
    public static void emitModel(List<?>[] quads, boolean[] hidden, float x, float y, float z, int[] tints, int color, Ints out) {
        for (int d = 0; d < 7; d++) {
            if (d < 6 && hidden[d]) {
                continue;
            }
            for (Object o : quads[d]) {
                BakedQuad q = (BakedQuad) o;
                int c = color;
                if (q.hasColor()) {
                    int t = tints[Math.min(3, Math.max(0, q.getColorIndex()))];
                    if (t != -1) {
                        c = mul(c, 0xFF000000 | t);
                    }
                }
                if (q.hasShade()) {
                    float f = SHADE[q.getFace().ordinal()];
                    c = (c & 0xFF000000) | Math.round(((c >> 16) & 0xFF) * f) << 16 | Math.round(((c >> 8) & 0xFF) * f) << 8
                            | Math.round((c & 0xFF) * f);
                }
                int[] v = q.getVertexData();
                int stride = v.length / 4;
                for (int i = 0; i < 4; i++) {
                    int b = i * stride;
                    out.addF(Float.intBitsToFloat(v[b]) + x);
                    out.addF(Float.intBitsToFloat(v[b + 1]) + y);
                    out.addF(Float.intBitsToFloat(v[b + 2]) + z);
                    out.add(v[b + 4]);
                    out.add(v[b + 5]);
                    out.add(c);
                }
            }
        }
    }

    // ---- the graphics card ----

    /** Sends vertices (see the strides) to the graphics card as quads; returns the handle. */
    public static Object upload(int[] data, int verts, boolean textured) {
        if (builder == null) {
            builder = new BufferBuilder(1 << 20);
        }
        BufferBuilder b = builder;
        b.begin(GL11.GL_QUADS, textured ? VertexFormats.POSITION_TEXTURE_COLOR : VertexFormats.POSITION_COLOR);
        int stride = textured ? TEX_STRIDE : COL_STRIDE;
        for (int i = 0; i < verts; i++) {
            int o = i * stride;
            float x = Float.intBitsToFloat(data[o]);
            float y = Float.intBitsToFloat(data[o + 1]);
            float z = Float.intBitsToFloat(data[o + 2]);
            int c = data[o + stride - 1];
            if (textured) {
                b.vertex(x, y, z).texture(Float.intBitsToFloat(data[o + 3]), Float.intBitsToFloat(data[o + 4]))
                        .color((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, (c >>> 24) & 0xFF).next();
            } else {
                b.vertex(x, y, z).color((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, (c >>> 24) & 0xFF).next();
            }
        }
        b.end();
        VertexBuffer vb = new VertexBuffer(textured ? VertexFormats.POSITION_TEXTURE_COLOR : VertexFormats.POSITION_COLOR);
        vb.upload(b);
        return vb;
    }

    public static void free(Object handle) {
        if (handle instanceof VertexBuffer vb && !CLOSED.contains(vb)) {
            vb.close();
            CLOSED.add(vb);
        }
    }

    // ---- drawing ----

    /**
     * Starts drawing in perspective {@code persp} into the rectangle (x, y, w, h) of the screen, in GUI coordinates
     * (the caller clips to it). The depth buffer is cleared before and after, so the GUI is not touched.
     */
    public static void beginScene(float x, float y, float w, float h, Matrix4f persp) {
        MinecraftClient client = MinecraftClient.getInstance();
        float sw = client.getWindow().getScaledWidth();
        float sh = client.getWindow().getScaledHeight();
        projection = new Matrix4f().translate((x + w / 2.0F) / sw * 2.0F - 1.0F, 1.0F - (y + h / 2.0F) / sh * 2.0F, 0.0F)
                .scale(w / sw, h / sh, 1.0F).mul(persp);
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        mult(projection);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
    }

    /**
     * Draws a handle: {@code pass} = solid, see-through (blended, no depth writes) or glow (added light);
     * {@code r, g, b, a} multiply every colour (fading in, the pulse of the glow).
     */
    public static void draw(Object handle, boolean textured, int pass, Matrix4f modelView, float r, float g, float b, float a) {
        if (!(handle instanceof VertexBuffer vb) || CLOSED.contains(vb)) {
            return;
        }
        if (pass == PASS_SOLID && a >= 1.0F) {
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
        } else if (pass == PASS_GLOW) {
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
            RenderSystem.depthMask(false);
        } else {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(pass == PASS_SOLID);
        }
        net.minecraft.client.render.VertexFormat format;
        if (textured) {
            RenderSystem.enableCull();
            RenderSystem.enableTexture();
            RenderSystem.enableAlphaTest();
            RenderSystem.defaultAlphaFunc();
            MinecraftClient.getInstance().getTextureManager().bindTexture(ATLAS);
            format = VertexFormats.POSITION_TEXTURE_COLOR;
        } else {
            RenderSystem.disableCull();
            RenderSystem.disableTexture();
            RenderSystem.disableAlphaTest();
            format = VertexFormats.POSITION_COLOR;
        }
        RenderSystem.pushMatrix();
        mult(modelView);
        vb.bind();
        format.startDrawing(0L);
        vb.draw(IDENTITY, GL11.GL_QUADS);
        VertexBuffer.unbind();
        format.endDrawing();
        RenderSystem.popMatrix();
    }

    /** Ends the 3D drawing and puts the state back for the GUI. */
    public static void endScene() {
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.popMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.popMatrix();
        RenderSystem.shadeModel(GL11.GL_FLAT);
        RenderSystem.enableTexture();
        RenderSystem.enableAlphaTest();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
    }
}
