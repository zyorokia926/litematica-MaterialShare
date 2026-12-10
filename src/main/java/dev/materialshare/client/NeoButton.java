package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Formatting;

/**
 * A button of the new look: a soft rounded key with a shadow, that lights up towards the cursor, lifts and glows in
 * the colours of the light when hovered, sends a wave from where it was clicked, rolls its text when the text changes
 * (a count going up) and comes in with the scan line when its screen opens. Same size, place and behaviour as the
 * malilib button it replaces, so no layout changes.
 *
 * <p>Kinds come from the label: "Back" is a quiet button with an arrow, deleting buttons glow red, a label starting
 * with §e (the chosen tab, the current mode) is lit. {@link #paint} also draws plain malilib buttons in this look (the
 * settings screen), with a sliding switch for on/off settings.
 */
public class NeoButton extends ButtonGeneric {
    private static final float R = 4.0F;
    private static final long ENTER_MS = 300;
    private static final long SHINE_MS = 650;
    private static final long WAVE_MS = 560;
    private static final long ROLL_MS = 220;

    private static final String[] DANGER_KEYS = {"proj.delete", "iteminfo.delete", "trash.purge", "split.remove",
            "storage.remove", "zone.remove", "storage.clear"};

    enum Kind { NORMAL, BACK, DANGER, LIT }

    private static final boolean[] FRESH = new boolean[1];
    /** The kind of the button being drawn when it was set by hand (see {@link #forceKind}). */
    private static Kind forcedNow;
    private Kind forced;

    public NeoButton(int x, int y, int width, int height, String text, String... hoverStrings) {
        super(x, y, width, height, text, hoverStrings);
    }

    private static String key(int x, int y, int w, int h) {
        String owner = NeoAnim.keyScreen;
        if (owner == null) {
            Screen screen = MinecraftClient.getInstance().currentScreen;
            owner = screen == null ? "" : screen.getClass().getName();
        }
        return owner + "|" + x + "," + y + "," + w + "," + h;
    }

    private static Kind kind(String display, String plain) {
        if (display.startsWith("§e")) {
            return Kind.LIT;
        }
        if (plain.equals(Lang.t("common.back"))) {
            return Kind.BACK;
        }
        for (String k : DANGER_KEYS) {
            if (plain.equals(Lang.t(k))) {
                return Kind.DANGER;
            }
        }
        return Kind.NORMAL;
    }

    /** Gives the button its kind by hand (a dialog's confirm button is red when it deletes). */
    void forceKind(Kind kind) {
        this.forced = kind;
    }

    boolean usable() {
        return enabled && visible;
    }

    /** Presses the button as a click in its middle would (for the keyboard). */
    void press() {
        if (enabled && visible) {
            onMouseClickedImpl(x + width / 2, y + height / 2, 0);
        }
    }

    @Override
    protected boolean onMouseClickedImpl(int mouseX, int mouseY, int mouseButton) {
        if (enabled) {
            pressed(x, y, width, height, mouseX, mouseY);
        }
        return super.onMouseClickedImpl(mouseX, mouseY, mouseButton);
    }

    /** Starts the wave of a click on the button at this place. */
    public static void pressed(int x, int y, int w, int h, int mouseX, int mouseY) {
        NeoAnim.State s = NeoAnim.state(key(x, y, w, h), FRESH);
        s.pressAt = NeoAnim.now();
        s.pressX = mouseX;
        s.pressY = mouseY;
        s.press = 1.0F;
    }

    /** The hover text in the new look ({@link NeoTooltip}), not malilib's box. */
    @Override
    public void postRenderHovered(int mouseX, int mouseY, boolean selected, MatrixStack matrices) {
        if (!NeoTheme.NEON) {
            super.postRenderHovered(mouseX, mouseY, selected, matrices);
            return;
        }
        if (hasHoverText() && isMouseOver()) {
            NeoTooltip.draw(matrices, getHoverStrings(), mouseX, mouseY);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, boolean selected, MatrixStack matrices) {
        if (!NeoTheme.NEON) {
            // the plain look: malilib's own button (the game's button), with the keyboard's choice framed in white
            super.render(mouseX, mouseY, selected, matrices);
            if (visible && NeoScreen.isKeyboardFocus(this)) {
                plainFocus(matrices, x, y, width, height);
            }
            return;
        }
        if (!visible) {
            return;
        }
        this.hovered = isMouseOver(mouseX, mouseY);
        forcedNow = forced;
        try {
            paint(matrices, textRenderer, x, y, width, height, displayString, enabled, hovered, NeoScreen.isKeyboardFocus(this),
                    mouseX, mouseY, null);
        } finally {
            forcedNow = null;
        }
    }

    /**
     * Draws a button of the new look. {@code toggle} is null for a normal button, or the state of an on/off setting
     * (then a switch slides inside the button).
     */
    public static void paint(MatrixStack matrices, TextRenderer font, int x, int y, int width, int height, String display,
                             boolean enabled, boolean hovered, boolean focused, int mouseX, int mouseY, Boolean toggle) {
        paint(matrices, font, x, y, width, height, display, enabled, hovered, focused, mouseX, mouseY, toggle, true);
    }

    /** A small button inside a row of Litematica's material list (no entrance: the rows scroll). */
    public static void chip(MatrixStack matrices, TextRenderer font, int x, int y, int width, int height, String display,
                            boolean hovered, int mouseX, int mouseY) {
        paint(matrices, font, x, y, width, height, display, true, hovered, false, mouseX, mouseY, null, false);
    }

    /** A white frame around the button chosen with the keyboard (the plain look). */
    private static void plainFocus(MatrixStack matrices, int x, int y, int width, int height) {
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.frame(x - 1, y - 1, x + width + 1, y + height + 1, 1, 0xFFFFFFFF, 0xFFFFFFFF);
        NeoGfx.end();
    }

    /** A button in the plain look anywhere (a chip in a row of Litematica's list): malilib's own button drawn there. */
    private static void plain(MatrixStack matrices, int x, int y, int width, int height, String display, boolean enabled,
                              boolean focused, int mouseX, int mouseY) {
        ButtonGeneric b = new ButtonGeneric(x, y, width, height, display);
        b.setEnabled(enabled);
        b.render(mouseX, mouseY, false, matrices);
        if (focused) {
            plainFocus(matrices, x, y, width, height);
        }
    }

    private static void paint(MatrixStack matrices, TextRenderer font, int x, int y, int width, int height, String display,
                              boolean enabled, boolean hovered, boolean focused, int mouseX, int mouseY, Boolean toggle, boolean entrance) {
        if (!NeoTheme.NEON) {
            plain(matrices, x, y, width, height, display, enabled, focused, mouseX, mouseY);
            return;
        }
        long now = NeoAnim.now();
        boolean anim = NeoAnim.on();
        NeoAnim.State s = NeoAnim.state(key(x, y, width, height), FRESH);
        float dt = NeoAnim.tick(s);
        if (FRESH[0]) {
            // a new button comes in when the scan line of its screen passes it (or at once, when no reveal runs)
            s.enterDelay = NeoAnim.revealStart != 0 ? Math.max(0.0F, NeoAnim.revealStart + NeoAnim.revealReaches(y) - 40 - now) : 0.0F;
            s.label = display;
            s.toggle = toggle != null && toggle ? 1.0F : 0.0F;
        }
        if (!display.equals(s.label)) {
            s.oldLabel = s.label;
            s.label = display;
            s.labelAt = now;
        }
        if (hovered && !s.wasHovered && enabled) {
            s.hoverAt = now;
        }
        s.wasHovered = hovered;
        float hoverTarget = hovered && enabled ? 1.0F : 0.0F;
        s.hover = anim ? NeoAnim.approach(s.hover, hoverTarget, dt, 16.0F) : hoverTarget;
        s.focus = anim ? NeoAnim.approach(s.focus, focused ? 1.0F : 0.0F, dt, 14.0F) : (focused ? 1.0F : 0.0F);
        s.press = anim ? NeoAnim.approach(s.press, 0.0F, dt, 12.0F) : 0.0F;
        if (toggle != null) {
            s.toggle = anim ? NeoAnim.approach(s.toggle, toggle ? 1.0F : 0.0F, dt, 16.0F) : (toggle ? 1.0F : 0.0F);
        }

        float t = entrance ? (now - s.born - s.enterDelay) / (float) ENTER_MS : 1.0F;
        float enter = anim ? NeoAnim.easeOutCubic(t) : 1.0F;
        if (enter <= 0.0F) {
            return;
        }
        float pop = anim ? NeoAnim.easeOutBack(t) : 1.0F;
        float dy = (1.0F - pop) * 7.0F;
        float a = enter;
        String plain = Formatting.strip(display);
        plain = plain == null ? "" : plain;
        // the kind is looked up once per label (the language lookups are not free every frame)
        if (!display.equals(s.kindOf)) {
            s.kindOf = display;
            s.kind = kind(display, plain);
        }
        Kind kind = forcedNow != null ? forcedNow : (Kind) s.kind;
        boolean off = !enabled && kind != Kind.LIT;
        float glowAmt = Math.max(s.hover, s.focus);
        float lift = enabled ? s.hover * 1.5F - s.press * 2.0F : 0.0F;

        int accentL = kind == Kind.DANGER ? NeoTheme.RED : kind == Kind.BACK ? NeoTheme.SKY : NeoTheme.TEAL;
        int accentR = kind == Kind.DANGER ? NeoTheme.PINK : kind == Kind.BACK ? NeoTheme.TEAL : NeoTheme.VIOLET;
        // "Back" is a round-ended pill in its own sky blue, so the way back is found at a glance on every screen
        float R = kind == Kind.BACK && !off ? height / 2.0F : NeoButton.R;

        float x1 = x;
        float y1 = y + dy - lift;
        float x2 = x + width;
        float y2 = y + height + dy - lift;

        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        // shadow on the table (softer and further away while lifted)
        NeoPaint.halo(x1, y + dy + 1.5F, x2, y + height + dy + 1.0F, R, 3.0F + lift * 2.0F,
                NeoTheme.alpha(0xFF000000, (0.42F - lift * 0.06F) * a), 0);
        // the glow of the light
        if (glowAmt > 0.01F) {
            int mid = NeoTheme.mix(accentL, accentR, 0.5F);
            NeoPaint.halo(x1, y1, x2, y2, R, 9.0F, NeoTheme.alpha(mid, 0.50F * glowAmt * a), 0);
            NeoPaint.halo(x1, y1, x2, y2, R, 2.5F, NeoTheme.alpha(mid, 0.55F * glowAmt * a), NeoTheme.alpha(mid, 0.15F * glowAmt * a));
        }
        // the edge: dark at rest, the colours of the light when lit
        int edge = off ? NeoTheme.EDGE_OFF : NeoTheme.EDGE;
        // a lit tab is fully lit; a deleting button keeps a red edge even at rest, so it is never pressed by mistake
        float lit = kind == Kind.LIT ? 1.0F : (kind == Kind.DANGER || kind == Kind.BACK) && !off ? Math.max(glowAmt, kind == Kind.BACK ? 0.7F : 0.45F) : glowAmt;
        NeoPaint.roundH(x1, y1, x2, y2, R, NeoTheme.alpha(NeoTheme.mix(edge, accentL, lit), a),
                NeoTheme.alpha(NeoTheme.mix(edge, accentR, lit), a));
        // the face
        int top;
        int bottom;
        if (off) {
            top = NeoTheme.SURFACE_OFF_TOP;
            bottom = NeoTheme.SURFACE_OFF_BOTTOM;
        } else if (kind == Kind.BACK) {
            top = NeoTheme.mix(NeoTheme.mix(0xFF182238, NeoTheme.SKY, 0.22F), NeoTheme.mix(0xFF1E2C48, NeoTheme.SKY, 0.36F), s.hover);
            bottom = NeoTheme.mix(NeoTheme.mix(0xFF111827, NeoTheme.SKY, 0.12F), NeoTheme.mix(0xFF16203A, NeoTheme.SKY, 0.22F), s.hover);
        } else {
            top = NeoTheme.mix(NeoTheme.SURFACE_TOP, NeoTheme.SURFACE_HOVER_TOP, s.hover);
            bottom = NeoTheme.mix(NeoTheme.SURFACE_BOTTOM, NeoTheme.SURFACE_HOVER_BOTTOM, s.hover);
            if (kind == Kind.LIT) {
                top = NeoTheme.mix(top, NeoTheme.TEAL, 0.24F);
                bottom = NeoTheme.mix(bottom, NeoTheme.VIOLET, 0.20F);
            } else if (s.hover > 0.0F) {
                top = NeoTheme.mix(top, accentL, 0.10F * s.hover);
                bottom = NeoTheme.mix(bottom, accentR, 0.10F * s.hover);
            }
        }
        top = NeoTheme.mix(top, bottom, s.press * 0.8F);
        NeoPaint.roundV(x1 + 1, y1 + 1, x2 - 1, y2 - 1, R - 1, NeoTheme.alpha(top, a), NeoTheme.alpha(bottom, a));
        // a line of light along the top of the face
        int sheen = NeoTheme.alpha(0x26FFFFFF, a * (1 - s.press) * (1 + s.hover));
        NeoPaint.hgrad(x1 + R, y1 + 1, (x1 + x2) / 2, y1 + 2, 0x00FFFFFF, sheen);
        NeoPaint.hgrad((x1 + x2) / 2, y1 + 1, x2 - R, y1 + 2, sheen, 0x00FFFFFF);
        NeoGfx.end();

        // what happens on the face: the light that follows the cursor, the shine, the wave of a click, the text
        NeoGfx.clip(dev.materialshare.McClientCompat.pose(matrices), x1 + 1, y1 + 1, width - 2, height - 2);
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        if (s.hover > 0.01F && anim) {
            float mx = Math.max(x1, Math.min(x2, mouseX));
            NeoPaint.disc(mx, y1 + height * 0.3F, height * 2.2F, NeoTheme.alpha(0x3CFFFFFF, s.hover * a), 0x00FFFFFF);
        }
        if (anim && enabled && s.hoverAt != 0 && now - s.hoverAt < SHINE_MS) {
            float p = NeoAnim.easeOutCubic((now - s.hoverAt) / (float) SHINE_MS);
            float sx = x1 - 30 + (width + 60) * p;
            NeoPaint.streak(sx, y1, y2, 28.0F, 9.0F, NeoTheme.alpha(0x55FFFFFF, (1 - p) * a));
        }
        if (anim && s.pressAt != 0 && now - s.pressAt < WAVE_MS) {
            float p = (now - s.pressAt) / (float) WAVE_MS;
            float reach = (float) Math.hypot(Math.max(s.pressX - x1, x2 - s.pressX), height);
            int c = NeoTheme.mix(accentL, accentR, p);
            NeoPaint.disc(s.pressX, s.pressY - lift, reach * NeoAnim.easeOutCubic(p), NeoTheme.alpha(c, 0.12F * (1 - p)),
                    NeoTheme.alpha(c, 0.55F * (1 - p)));
        }
        float textShift = 0.0F;
        if (toggle != null && width >= font.getWidth(plain) + 44) {
            textShift = drawSwitch(x1, y1, height, s.toggle, a, enabled);
        }
        NeoGfx.end();
        if (kind == Kind.BACK && !off && width >= font.getWidth(plain) + 30) {
            textShift = drawBackBadge(matrices, x1, y1, height, s.hover, a);
        }
        drawLabel(matrices, font, s, kind, display, plain, off, x, y1, width, height, a, now, anim, textShift);
        NeoGfx.unclip();

        // the ring of the keyboard focus (breathes)
        if (s.focus > 0.01F) {
            float breathe = 0.65F + 0.35F * (float) Math.sin(now / 260.0);
            NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
            NeoPaint.ring(x1 - 3, y1 - 3, x2 + 3, y2 + 3, R + 3, 1.0F, NeoTheme.alpha(accentL, s.focus * breathe * a),
                    NeoTheme.alpha(accentR, s.focus * breathe * a));
            NeoGfx.end();
        }
    }

    /**
     * The round badge with an arrow at the left of "Back" (drawn on the face, under the text); the arrow slides left when
     * hovered. Returns how far the text moves right to make room.
     */
    private static float drawBackBadge(MatrixStack matrices, float x1, float y1, int height, float hover, float a) {
        float r = Math.min(7.0F, height / 2.0F - 3.0F);
        float cx = x1 + 3 + r;
        float cy = y1 + height / 2.0F;
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.disc(cx, cy, r + 3, NeoTheme.alpha(NeoTheme.SKY, (0.25F + 0.25F * hover) * a), 0);
        NeoPaint.disc(cx, cy, r, NeoTheme.alpha(NeoTheme.mix(NeoTheme.SKY, 0xFFFFFFFF, 0.15F * hover), a),
                NeoTheme.alpha(NeoTheme.TEAL, a));
        float ax = cx + 1.0F - 2.0F * hover;
        int ink = NeoTheme.alpha(0xFF0B1424, a);
        NeoPaint.stroke(ax + 1.8F, cy - 3.2F, ax - 1.6F, cy + 0.2F, 1.6F, ink);
        NeoPaint.stroke(ax - 1.6F, cy - 0.2F, ax + 1.8F, cy + 3.2F, 1.6F, ink);
        NeoGfx.end();
        return r * 2 + 4;
    }

    /** A sliding switch at the left of an on/off button; returns how far the text moves right to make room. */
    private static float drawSwitch(float x1, float y1, int height, float on, float a, boolean enabled) {
        float sw = 20.0F;
        float sh = 10.0F;
        float sx = x1 + 6;
        float sy = y1 + (height - sh) / 2.0F;
        int trackOff = 0xFF0E1220;
        NeoPaint.roundH(sx, sy, sx + sw, sy + sh, sh / 2, NeoTheme.alpha(NeoTheme.mix(trackOff, NeoTheme.TEAL, on), a),
                NeoTheme.alpha(NeoTheme.mix(trackOff, NeoTheme.VIOLET, on), a));
        NeoPaint.ring(sx, sy, sx + sw, sy + sh, sh / 2, 1.0F, NeoTheme.alpha(0x40FFFFFF, a), NeoTheme.alpha(0x20FFFFFF, a));
        float kx = sx + sh / 2 + (sw - sh) * on;
        float ky = sy + sh / 2;
        if (on > 0.05F) {
            NeoPaint.disc(kx, ky, sh * 1.2F, NeoTheme.alpha(NeoTheme.TEAL, 0.35F * on * a), 0x0038E1C9);
        }
        NeoPaint.disc(kx, ky, sh / 2 - 1, NeoTheme.alpha(enabled ? 0xFFF4F7FF : 0xFF8890A8, a), NeoTheme.alpha(enabled ? 0xFFD6DCF0 : 0xFF707890, a));
        return sw + 8.0F;
    }

    private static void drawLabel(MatrixStack matrices, TextRenderer font, NeoAnim.State s, Kind kind, String display, String plain,
                                  boolean off, int x, float y1, int width, int height, float a, long now, boolean anim, float shift) {
        int color = off ? NeoTheme.TEXT_OFF : NeoTheme.TEXT;
        String shown = shown(display, plain, off, kind);
        float roll = anim && s.oldLabel != null && now - s.labelAt < ROLL_MS ? NeoAnim.easeOutCubic((now - s.labelAt) / (float) ROLL_MS) : 1.0F;
        int ty = Math.round(y1 + (height - 8) / 2.0F + 0.5F);
        if (roll < 1.0F) {
            String oldPlain = Formatting.strip(s.oldLabel);
            String old = shown(s.oldLabel, oldPlain == null ? "" : oldPlain, off, kind(s.oldLabel, oldPlain == null ? "" : oldPlain));
            text(matrices, font, old, kind, x, width, ty - Math.round(8 * roll), color, a * (1 - roll), s, shift);
            text(matrices, font, shown, kind, x, width, ty + Math.round(8 * (1 - roll)), color, a * roll, s, shift);
        } else {
            text(matrices, font, shown, kind, x, width, ty, color, a, s, shift);
        }
    }

    private static String shown(String display, String plain, boolean off, Kind kind) {
        return off ? plain : kind == Kind.LIT ? display.substring(2) : display;
    }

    private static void text(MatrixStack matrices, TextRenderer font, String text, Kind kind, int x, int width, int ty, int color,
                             float a, NeoAnim.State s, float shift) {
        if (a < 0.04F) {
            return;
        }
        int tw = font.getWidth(text);
        int left = x + Math.round(shift);
        int tx = left + (width - Math.round(shift) - tw) / 2;
        if (s.hover > 0.3F) {
            color = NeoTheme.mix(color, 0xFFFFFFFF, s.hover);
        }
        dev.materialshare.McClientCompat.text(font, matrices, text, tx, ty, NeoTheme.alpha(color, Math.max(0.04F, a)));
    }
}
