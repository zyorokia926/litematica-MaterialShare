package dev.materialshare.client;

import dev.materialshare.client.config.Configs;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Time and memory of the animations. The screens of this mod open themselves again whenever the server sends news (and
 * on every tab), so a button is remembered by its screen and place, not by its object: a button that was on the screen a
 * moment ago keeps its hover glow and does not play its entrance again. Only looks; nothing here touches the game.
 *
 * <p>The "reveal" is the line of light that brings a screen in: from the top when a screen opens from Litematica (the
 * screen comes out of the dark), down when going deeper into the screens of this mod, up when going back. Buttons come in
 * when the line passes them.
 */
final class NeoAnim {
    private NeoAnim() {
    }

    /** How long a remembered button may be away before it counts as new (one frame is about 16 ms). */
    private static final long FORGET_MS = 300;

    /** When the reveal started; 0 = no reveal running. */
    static long revealStart;
    static int revealHeight = 1;
    /** 1 = the line runs down, -1 = up. */
    static int revealDir = 1;
    /** True for the transition between two screens of this mod (the line wipes the old screen away). */
    static boolean revealWipe;
    static final long REVEAL_MS = 460;
    static final long WIPE_MS = 620;

    /** While a screen is drawn as the old screen of a transition (or behind a dialog): its class, for the keys. */
    static String keyScreen;

    // the time the drawing of this mod takes, for the measurement (nanoseconds, summed over frames)
    static long perfBackground;
    static long perfScreen;
    static int perfFrames;

    static final class State {
        long born;
        long seen;
        long frame;
        float hover;
        float focus;
        float press;
        float toggle;
        long hoverAt;
        long pressAt;
        float pressX;
        float pressY;
        String label;
        String oldLabel;
        long labelAt;
        boolean wasHovered;
        float enterDelay;
        String kindOf;
        Object kind;
    }

    private static final Map<String, State> STATES = new HashMap<>();
    private static long lastPrune;

    static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    static boolean on() {
        // the plain look never moves
        return NeoTheme.NEON && Configs.Generic.UI_ANIMATIONS.getBooleanValue();
    }

    /** The memory of the thing called {@code key}; {@code fresh[0]} is true when it is new on the screen. */
    static State state(String key, boolean[] fresh) {
        long now = now();
        if (now - lastPrune > 2000) {
            lastPrune = now;
            for (Iterator<State> it = STATES.values().iterator(); it.hasNext(); ) {
                if (now - it.next().seen > 5000) {
                    it.remove();
                }
            }
        }
        State s = STATES.get(key);
        boolean isNew = s == null || now - s.seen > FORGET_MS;
        if (isNew) {
            s = new State();
            s.born = now;
            s.frame = now;
            STATES.put(key, s);
        }
        s.seen = now;
        fresh[0] = isNew;
        return s;
    }

    /** Seconds since the last frame of this state (and remembers this frame). */
    static float tick(State s) {
        long now = now();
        float dt = Math.min(0.1F, (now - s.frame) / 1000.0F);
        s.frame = now;
        return dt;
    }

    /** Moves {@code value} towards {@code target}; {@code speed} 10 = about a tenth of a second. */
    static float approach(float value, float target, float dt, float speed) {
        return value + (target - value) * (1.0F - (float) Math.exp(-dt * speed));
    }

    static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    static float easeOutCubic(float t) {
        t = clamp01(t);
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    static float easeInOutCubic(float t) {
        t = clamp01(t);
        return t < 0.5F ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    }

    /** Overshoots a little and settles (a soft "pop"). */
    static float easeOutBack(float t) {
        t = clamp01(t);
        float c1 = 1.4F;
        float c3 = c1 + 1.0F;
        float u = t - 1.0F;
        return 1.0F + c3 * u * u * u + c1 * u * u;
    }

    static long revealMs() {
        return revealWipe ? WIPE_MS : REVEAL_MS;
    }

    /** 0 to 1 over the reveal of the screen, or 1 when none is running. */
    static float revealProgress() {
        if (revealStart == 0) {
            return 1.0F;
        }
        float p = (now() - revealStart) / (float) revealMs();
        if (p >= 1.0F) {
            revealStart = 0;
            return 1.0F;
        }
        return p;
    }

    /** Where the line of the reveal is at progress {@code p}. */
    static float revealLine(float p) {
        float e = revealWipe ? easeInOutCubic(p) : easeOutCubic(p);
        float down = -30.0F + (revealHeight + 60.0F) * e;
        return revealDir > 0 ? down : revealHeight - down;
    }

    /** Milliseconds after the start of the reveal at which the line passes {@code y}. */
    static float revealReaches(float y) {
        float lo = 0.0F;
        float hi = 1.0F;
        for (int i = 0; i < 18; i++) {
            float mid = (lo + hi) / 2;
            boolean passed = revealDir > 0 ? revealLine(mid) >= y : revealLine(mid) <= y;
            if (passed) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return revealMs() * hi;
    }
}
