package dev.materialshare.client;

/**
 * The colours of the new look ("blueprint aurora": a dark drafting table, a faint dot grid like a blueprint, and soft
 * teal and violet light). All colours are ARGB.
 */
final class NeoTheme {
    private NeoTheme() {
    }

    // the room
    static final int BG_TOP = 0xE60A0E19;
    static final int BG_BOTTOM = 0xF0101727;
    static final int CURTAIN = 0xFA0A0E19;
    static final int HEADER = 0xC80E1424;

    // the light
    static final int TEAL = 0xFF38E1C9;
    static final int VIOLET = 0xFF7E6CFF;
    static final int PINK = 0xFFFF6FB3;
    static final int RED = 0xFFFF5C7A;
    static final int GREEN = 0xFF4BE38A;
    static final int GOLD = 0xFFFFD36B;
    /** The colour of the way back (only the Back buttons have it, so they are found at a glance). */
    static final int SKY = 0xFF4FB4FF;

    // the buttons and cards
    static final int SURFACE_TOP = 0xFF252E47;
    static final int SURFACE_BOTTOM = 0xFF1A2035;
    static final int SURFACE_HOVER_TOP = 0xFF31406A;
    static final int SURFACE_HOVER_BOTTOM = 0xFF222D4E;
    static final int SURFACE_OFF_TOP = 0xFF191E2D;
    static final int SURFACE_OFF_BOTTOM = 0xFF151926;
    static final int EDGE = 0xFF343F62;
    static final int EDGE_OFF = 0xFF232A3E;
    static final int CARD = 0x9A161D30;
    static final int CARD_HOVER = 0xC0202A46;

    // the words
    static final int TEXT = 0xFFF2F5FF;
    static final int TEXT_DIM = 0xFF9AA4C2;
    static final int TEXT_OFF = 0xFF5D6684;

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
