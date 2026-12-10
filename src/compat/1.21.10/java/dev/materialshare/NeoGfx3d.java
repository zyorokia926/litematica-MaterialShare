package dev.materialshare;

import java.util.Arrays;
import java.util.List;
import net.minecraft.block.BlockState;
import org.joml.Matrix4f;

/**
 * The 3D preview is not drawn on this Minecraft version yet (its drawing was written for the GL of Minecraft up to 1.21.4;
 * see McClientCompat.HAS_3D, which keeps its button grey). This keeps the same methods so the shared code compiles.
 */
public final class NeoGfx3d {
    private NeoGfx3d() {
    }

    public static final int TEX_STRIDE = 6;
    public static final int COL_STRIDE = 4;
    public static final int PASS_SOLID = 0;
    public static final int PASS_SEE = 1;
    public static final int PASS_GLOW = 2;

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

    public static boolean opaque(BlockState s) {
        return false;
    }

    public static boolean translucentLayer(BlockState s) {
        return false;
    }

    public static boolean hasModel(BlockState s) {
        return false;
    }

    public static int mapColor(BlockState s) {
        return 0xFF9AA4C2;
    }

    public static int[] tints(BlockState s) {
        return new int[] {-1, -1, -1, -1};
    }

    public static List<?> quads(BlockState s, int dir) {
        return List.of();
    }

    public static boolean sideInvisible(BlockState a, BlockState b, int dir) {
        return false;
    }

    public static void emitModel(List<?>[] quads, boolean[] hidden, float x, float y, float z, int[] tints, int color, Ints out) {
    }

    public static Object upload(int[] data, int verts, boolean textured) {
        return null;
    }

    public static void free(Object handle) {
    }

    public static void beginScene(float x, float y, float w, float h, Matrix4f persp) {
    }

    public static void draw(Object handle, boolean textured, int pass, Matrix4f modelView, float r, float g, float b, float a) {
    }

    public static void endScene() {
    }
}
