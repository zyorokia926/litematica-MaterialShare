package dev.materialshare.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import org.junit.jupiter.api.Test;

/** The 3D preview puts the others' faces where they stand: the world point must come back to the right schematic block. */
class Preview3dTurnTest {
    /** Litematica's PositionUtils.getTransformedBlockPos: mirror first, then rotate (block positions). */
    private static int[] place(int x, int z, BlockRotation rotation, BlockMirror mirror) {
        switch (mirror) {
            case LEFT_RIGHT -> z = -z;
            case FRONT_BACK -> x = -x;
            default -> {
            }
        }
        return switch (rotation) {
            case CLOCKWISE_90 -> new int[] {-z, x};
            case COUNTERCLOCKWISE_90 -> new int[] {z, -x};
            case CLOCKWISE_180 -> new int[] {-x, -z};
            default -> new int[] {x, z};
        };
    }

    @Test
    void everyTurnComesBackToTheSameBlock() {
        for (BlockRotation rotation : BlockRotation.values()) {
            for (BlockMirror mirror : BlockMirror.values()) {
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        int[] w = place(x, z, rotation, mirror);
                        // a point inside the placed block (not its centre, so that an off-by-one would show)
                        double[] back = Preview3dModel.unturn(w[0] + 0.3, w[1] + 0.7, rotation, mirror);
                        String what = rotation + " " + mirror + " block " + x + "," + z;
                        assertEquals(x, (int) Math.floor(back[0]), what);
                        assertEquals(z, (int) Math.floor(back[1]), what);
                    }
                }
            }
        }
    }
}
