package dev.materialshare.client;

/**
 * The colours of the screens. All colours are ARGB.
 *
 * <p>{@link #NEON} chooses the look. False (the owner's choice, 2026-12-10): the plain Minecraft look, as in Litematica
 * and the game itself: malilib's own buttons and text boxes, the game's dimmed background and tooltip boxes, flat
 * shapes in greys and the game's text colours, nothing moving. True: the "blueprint aurora" look of the new UI (a dark
 * drafting table with a dot grid, teal and violet light, glowing rounded buttons and the animations).
 */
public final class NeoTheme {
    private NeoTheme() {
    }

    /** True for the neon look, false for the plain Minecraft look (see the class comment). */
    public static final boolean NEON = false;

    // the room
    static final int BG_TOP = NEON ? 0xE60A0E19 : 0xC0101010;
    static final int BG_BOTTOM = NEON ? 0xF0101727 : 0xD0101010;
    static final int CURTAIN = NEON ? 0xFA0A0E19 : 0xFA101010;
    static final int HEADER = NEON ? 0xC80E1424 : 0x00000000;

    // the light
    static final int TEAL = NEON ? 0xFF38E1C9 : 0xFFFFFFFF;
    static final int VIOLET = NEON ? 0xFF7E6CFF : 0xFFA0A0A0;
    static final int PINK = NEON ? 0xFFFF6FB3 : 0xFFFF5555;
    static final int RED = NEON ? 0xFFFF5C7A : 0xFFFF5555;
    static final int GREEN = NEON ? 0xFF4BE38A : 0xFF55FF55;
    static final int GOLD = NEON ? 0xFFFFD36B : 0xFFFFAA00;
    /** The colour of the way back (only the Back buttons have it, so they are found at a glance). */
    static final int SKY = NEON ? 0xFF4FB4FF : 0xFFA0A0A0;

    // the buttons and cards
    static final int SURFACE_TOP = NEON ? 0xFF252E47 : 0xFF3C3C3C;
    static final int SURFACE_BOTTOM = NEON ? 0xFF1A2035 : 0xFF2C2C2C;
    static final int SURFACE_HOVER_TOP = NEON ? 0xFF31406A : 0xFF505050;
    static final int SURFACE_HOVER_BOTTOM = NEON ? 0xFF222D4E : 0xFF404040;
    static final int SURFACE_OFF_TOP = NEON ? 0xFF191E2D : 0xFF2A2A2A;
    static final int SURFACE_OFF_BOTTOM = NEON ? 0xFF151926 : 0xFF222222;
    static final int EDGE = NEON ? 0xFF343F62 : 0xFF000000;
    static final int EDGE_OFF = NEON ? 0xFF232A3E : 0xFF2A2A2A;
    static final int CARD = NEON ? 0x9A161D30 : 0x40000000;
    static final int CARD_HOVER = NEON ? 0xC0202A46 : 0x30FFFFFF;

    // the words
    static final int TEXT = NEON ? 0xFFF2F5FF : 0xFFFFFFFF;
    static final int TEXT_DIM = NEON ? 0xFF9AA4C2 : 0xFFA0A0A0;
    static final int TEXT_OFF = NEON ? 0xFF5D6684 : 0xFF707070;

    /** The second colour of texts (neon: a cool grey-blue; plain: the game's light grey). */
    static final int TEXT_SOFT = NEON ? 0xFFC9D1E8 : 0xFFE0E0E0;
    /** The dark inside of a frame (a picture, the HUD); plain: the game's dark grey. */
    static final int WELL = NEON ? 0xFF0B101C : 0xFF000000;

    /** The dark track of a progress line. */
    static final int TRACK = NEON ? 0xC0080B14 : 0xC0000000;
    /** The face of a panel over the screen (the HUD, a side panel); plain: the game's see-through black. */
    static final int PANEL_TOP = NEON ? 0xA80D1322 : 0x90000000;
    static final int PANEL_BOTTOM = NEON ? 0xA0080C16 : 0x90000000;

    /** The colour {@code c} with its alpha multiplied by {@code a} (0 to 1). */
    static int alpha(int c, float a) {
        int base = (c >>> 24) & 0xFF;
        int na = Math.max(0, Math.min(255, Math.round(base * a)));
        return (na << 24) | (c & 0xFFFFFF);
    }

    /** Between two colours ({@code t} 0 = a, 1 = b), alpha included. */
    static int mix(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
                | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }
}
