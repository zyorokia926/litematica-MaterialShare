package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiTextFieldGeneric;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.interfaces.ITextFieldListener;
import fi.dy.masa.malilib.gui.wrappers.TextFieldWrapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;

/**
 * A screen of the new look: the blueprint room behind it ({@link NeoBackground}), the top bar with the way here, the
 * keyboard (Tab / Shift+Tab go through the buttons and text boxes, the arrow keys move to the nearest button that way,
 * Enter or Space presses it), and the way screens come and go:
 *
 * <ul>
 *   <li>coming from Litematica: the screen comes out of the dark behind a line of light that runs down;</li>
 *   <li>going deeper (a button opens another screen of this mod): a line of light wipes down across the screen; above it
 *   the new screen slides in from the right, below it the old one sinks back, slides to the left and darkens;</li>
 *   <li>going back: the same upwards and mirrored, so the way back feels like the way back;</li>
 *   <li>a question (delete?) pops up as a card over the dimmed screen and folds away when answered.</li>
 * </ul>
 *
 * <p>None of this plays when a screen opens itself again with new numbers from the server (that happens all the time
 * while others play), and the button under the keyboard stays chosen across such a reopen. All of it is only looks.
 */
public abstract class NeoScreen extends GuiBase {
    private static NeoScreen lastShown;
    private static long lastFrame;
    private static String lastFocus;
    private static NeoScreen current;
    /** Above 0 while a screen is drawn as the old screen of a transition or behind a dialog. */
    static int ghostDepth;
    /** True while the room and the top bar are drawn by the transition, not by each screen. */
    private static boolean chromeOff;

    private enum Mode { NONE, CURTAIN, WIPE, DIALOG_CLOSE }

    private static final long DIALOG_CLOSE_MS = 240;

    private final List<ButtonBase> navButtons = new ArrayList<>();
    private final List<TextFieldWrapper<? extends GuiTextFieldGeneric>> navFields = new ArrayList<>();
    private ButtonBase focus;
    private String pendingFocus;
    private boolean started;
    private Mode mode = Mode.NONE;
    private NeoScreen ghost;
    private long transStart;
    private int dir = 1;

    /** True when {@code button} is the one chosen with the keyboard on the open screen. */
    static boolean isKeyboardFocus(ButtonBase button) {
        NeoScreen screen = current;
        return ghostDepth == 0 && screen != null && screen.focus == button && MinecraftClient.getInstance().currentScreen == screen;
    }

    /** The height under which the content is still hidden by the reveal (everything shows when there is none). */
    static float contentLine() {
        if (ghostDepth > 0 || NeoAnim.revealWipe || NeoAnim.revealStart == 0) {
            return Float.MAX_VALUE;
        }
        return NeoAnim.revealLine(NeoAnim.revealProgress());
    }

    /** A question shown over the screen it came from (see {@link NeoConfirm}). */
    boolean isDialog() {
        return false;
    }

    private static String place(ButtonBase b) {
        return b.getX() + "," + b.getY();
    }

    /** True when {@code prev} was opened (directly or further down) from a screen like this one: going back. */
    private boolean isBackFrom(NeoScreen prev) {
        Screen s = prev.getParent();
        for (int i = 0; i < 12 && s != null; i++) {
            if (s == this || s.getClass() == getClass()) {
                return true;
            }
            s = s instanceof GuiBase g ? g.getParent() : null;
        }
        return false;
    }

    @Override
    public void initGui() {
        navButtons.clear();
        navFields.clear();
        focus = null;
        long now = NeoAnim.now();
        NeoAnim.revealHeight = Math.max(1, this.height);
        if (!started) {
            started = true;
            NeoScreen prev = lastShown != null && lastShown != this && now - lastFrame < 300 ? lastShown : null;
            pendingFocus = null;
            if (prev != null && prev.getClass() == getClass()) {
                // the same screen again (new numbers, another tab): keep what is running, no new entrance
                pendingFocus = lastFocus;
                if (prev.mode != Mode.NONE && prev.ghost != null) {
                    mode = prev.mode;
                    ghost = prev.ghost;
                    transStart = prev.transStart;
                    dir = prev.dir;
                }
            } else if (!NeoAnim.on() || isDialog()) {
                NeoAnim.revealStart = 0;
            } else if (prev != null && prev.isDialog() && prev.getParent() == this) {
                mode = Mode.DIALOG_CLOSE;
                ghost = prev;
                transStart = now;
                NeoAnim.revealStart = 0;
                pendingFocus = lastFocus;
            } else if (prev != null) {
                mode = Mode.WIPE;
                ghost = prev;
                transStart = now;
                dir = isBackFrom(prev) ? -1 : 1;
                NeoAnim.revealStart = now;
                NeoAnim.revealWipe = true;
                NeoAnim.revealDir = dir;
            } else {
                mode = Mode.CURTAIN;
                transStart = now;
                NeoAnim.revealStart = now;
                NeoAnim.revealWipe = false;
                NeoAnim.revealDir = 1;
            }
        } else {
            pendingFocus = lastFocus;
        }
        super.initGui();
    }

    @Override
    public <T extends ButtonBase> T addButton(T button, IButtonActionListener listener) {
        T b = super.addButton(button, listener);
        navButtons.add(b);
        return b;
    }

    @Override
    public <T extends GuiTextFieldGeneric> TextFieldWrapper<T> addTextField(T field, ITextFieldListener<T> listener) {
        TextFieldWrapper<T> w = super.addTextField(field, listener);
        if (NeoTheme.NEON) {
            field.setDrawsBackground(false);
        }
        navFields.add(w);
        return w;
    }

    private float transProgress() {
        long ms = mode == Mode.DIALOG_CLOSE ? DIALOG_CLOSE_MS : NeoAnim.WIPE_MS;
        return NeoAnim.clamp01((NeoAnim.now() - transStart) / (float) ms);
    }

    /** True while this screen is coming in over another one (no hover texts then). */
    boolean inTransition() {
        return (mode == Mode.WIPE || mode == Mode.DIALOG_CLOSE) && ghost != null && transProgress() < 1.0F;
    }

    /** Draws this screen as it is, without the room and the top bar, for a transition or behind a dialog. */
    void renderAsGhost(MatrixStack matrices, float partialTicks) {
        boolean chrome = chromeOff;
        chromeOff = true;
        ghostDepth++;
        String key = NeoAnim.keyScreen;
        NeoAnim.keyScreen = getClass().getName();
        try {
            render(matrices, -10000, -10000, partialTicks);
        } finally {
            NeoAnim.keyScreen = key;
            ghostDepth--;
            chromeOff = chrome;
        }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
        if (ghostDepth > 0) {
            super.render(matrices, mouseX, mouseY, partialTicks);
            return;
        }
        long t0 = System.nanoTime();
        current = this;
        if (pendingFocus != null) {
            for (ButtonBase b : navButtons) {
                if (place(b).equals(pendingFocus)) {
                    focus = b;
                }
            }
            pendingFocus = null;
        }
        if (inTransition() && mode == Mode.WIPE) {
            renderWipe(matrices, mouseX, mouseY, partialTicks, transProgress());
        } else if (inTransition() && mode == Mode.DIALOG_CLOSE && ghost instanceof NeoConfirm dialog) {
            super.render(matrices, mouseX, mouseY, partialTicks);
            dialog.drawClosing(matrices, transProgress(), partialTicks);
        } else {
            ghost = null;
            if (mode != Mode.CURTAIN || NeoAnim.revealStart == 0) {
                mode = Mode.NONE;
            }
            super.render(matrices, mouseX, mouseY, partialTicks);
        }
        afterRender(matrices, mouseX, mouseY, partialTicks);
        lastShown = this;
        lastFrame = NeoAnim.now();
        lastFocus = focus == null ? null : place(focus);
        NeoAnim.perfScreen += System.nanoTime() - t0;
        NeoAnim.perfFrames++;
    }

    /** Drawn on top of everything of the screen, after the transition (dialogs draw themselves here). */
    protected void afterRender(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
    }

    private float lineAt(float p) {
        float e = NeoAnim.easeInOutCubic(p);
        float down = -30.0F + (this.height + 60.0F) * e;
        return dir > 0 ? down : this.height - down;
    }

    /** The wipe between two screens of this mod (see the class comment). */
    private void renderWipe(MatrixStack matrices, int mouseX, int mouseY, float partialTicks, float p) {
        float e = NeoAnim.easeInOutCubic(p);
        int w = this.width;
        int h = this.height;
        float line = lineAt(p);
        NeoBackground.draw(new MatrixStack(), w, h);
        boolean chrome = chromeOff;
        chromeOff = true;
        try {
            // the old screen: sinks back, slides away and darkens
            float oldTop = dir > 0 ? Math.max(0, line) : 0;
            float oldBottom = dir > 0 ? h : Math.min(h, line);
            if (oldBottom > oldTop) {
                NeoGfx.clip(new MatrixStack(), 0, oldTop, w, oldBottom - oldTop);
                dev.materialshare.McClientCompat.push(matrices);
                // the line pushes the old screen ahead of it (down when going deeper, up when going back)
                float shift = -dir * 44.0F * e;
                float push = dir > 0 ? (line + 30.0F) * 0.7F : -(h - line + 30.0F) * 0.7F;
                float scale = 1.0F - 0.08F * e;
                dev.materialshare.McClientCompat.translate(matrices, w / 2.0F + shift, h / 2.0F + push, 0.0F);
                dev.materialshare.McClientCompat.scale(matrices, scale, scale, 1.0F);
                dev.materialshare.McClientCompat.translate(matrices, -w / 2.0F, -h / 2.0F, 0.0F);
                ghost.renderAsGhost(matrices, partialTicks);
                dev.materialshare.McClientCompat.pop(matrices);
                NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
                NeoPaint.rect(0, oldTop, w, oldBottom, NeoTheme.alpha(0xFF070A12, 0.65F * e));
                NeoGfx.end();
                NeoGfx.unclip();
            }
            // the new screen: slides in from the side it comes from
            float newTop = dir > 0 ? 0 : Math.max(0, line);
            float newBottom = dir > 0 ? Math.min(h, line) : h;
            if (newBottom > newTop) {
                NeoGfx.clip(new MatrixStack(), 0, newTop, w, newBottom - newTop);
                dev.materialshare.McClientCompat.push(matrices);
                float shift = dir * 44.0F * (1.0F - e);
                float scale = 1.0F + 0.04F * (1.0F - e);
                dev.materialshare.McClientCompat.translate(matrices, w / 2.0F + shift, h / 2.0F, 0.0F);
                dev.materialshare.McClientCompat.scale(matrices, scale, scale, 1.0F);
                dev.materialshare.McClientCompat.translate(matrices, -w / 2.0F, -h / 2.0F, 0.0F);
                super.render(matrices, mouseX - Math.round(shift), mouseY, partialTicks);
                dev.materialshare.McClientCompat.pop(matrices);
                NeoGfx.unclip();
            }
        } finally {
            chromeOff = chrome;
        }
        NeoBackground.wipeLine(matrices, w, line, e, dir);
        NeoBackground.headerTransition(matrices, this.textRenderer, ghost.getTitleString(), getTitleString(), w, e, dir);
    }

    /** False for a screen that lies over another one (a dialog draws no room and no top bar of its own). */
    protected boolean drawsRoom() {
        return true;
    }

    /** Chooses the button the keyboard starts on. */
    protected void setKeyboardFocus(ButtonBase button) {
        focus = button;
    }

    @Override
    protected void drawScreenBackground(int mouseX, int mouseY) {
        if (!chromeOff && drawsRoom()) {
            NeoBackground.draw(new MatrixStack(), this.width, this.height);
        }
    }

    @Override
    protected void drawTitle(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
        if (!chromeOff && drawsRoom()) {
            NeoBackground.header(matrices, this.textRenderer, getTitleString(), this.width);
        }
    }

    /** Drawn after the text boxes and before the buttons (cards under rows of buttons). */
    protected void drawUnderButtons(MatrixStack matrices, int mouseX, int mouseY) {
    }

    @Override
    protected void drawButtons(int mouseX, int mouseY, float partialTicks, MatrixStack matrices) {
        drawUnderButtons(matrices, mouseX, mouseY);
        super.drawButtons(mouseX, mouseY, partialTicks, matrices);
    }

    @Override
    protected void drawTextFields(int mouseX, int mouseY, MatrixStack matrices) {
        if (!NeoTheme.NEON) {
            // the plain look: malilib's (the game's) text boxes
            for (TextFieldWrapper<? extends GuiTextFieldGeneric> w : navFields) {
                w.draw(mouseX, mouseY, matrices);
            }
            return;
        }
        // a text box of the new look: a dark well with a soft edge that lights up while typing, and a magnifier
        float line = contentLine();
        long now = NeoAnim.now();
        for (TextFieldWrapper<? extends GuiTextFieldGeneric> w : navFields) {
            GuiTextFieldGeneric f = w.getTextField();
            if (f.getY() > line) {
                continue;
            }
            int x1 = f.getX();
            int y1 = f.getY();
            int x2 = x1 + f.getWidth();
            int y2 = y1 + f.getHeight();
            boolean focused = w.isFocused() && ghostDepth == 0;
            float glow = focused ? 0.75F + 0.25F * (float) Math.sin(now / 320.0) : 0.0F;
            NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
            if (focused) {
                NeoPaint.halo(x1, y1, x2, y2, 4, 7, NeoTheme.alpha(NeoTheme.TEAL, 0.30F * glow), 0);
            }
            NeoPaint.roundH(x1, y1, x2, y2, 4, focused ? NeoTheme.alpha(NeoTheme.TEAL, glow) : NeoTheme.EDGE,
                    focused ? NeoTheme.alpha(NeoTheme.VIOLET, glow) : NeoTheme.EDGE);
            NeoPaint.roundV(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 3, 0xFF080B14, 0xFF0F1424);
            NeoPaint.vgrad(x1 + 2, y1 + 1, x2 - 2, y1 + 4, 0x50000000, 0);
            // the magnifier at the right end
            float mx = x2 - 11;
            float my = y1 + f.getHeight() / 2.0F - 1;
            int lens = focused ? NeoTheme.TEAL : NeoTheme.TEXT_DIM;
            NeoPaint.ring(mx - 3.5F, my - 3.5F, mx + 3.5F, my + 3.5F, 3.5F, 1.2F, lens, lens);
            NeoPaint.stroke(mx + 2.2F, my + 2.2F, mx + 5.5F, my + 5.5F, 1.3F, lens);
            NeoGfx.end();
            // the box draws only its text (no vanilla frame): moved to where the text sits in a framed box
            NeoGfx.clip(dev.materialshare.McClientCompat.pose(matrices), x1 + 2, y1, f.getWidth() - 20, f.getHeight());
            dev.materialshare.McClientCompat.push(matrices);
            dev.materialshare.McClientCompat.translate(matrices, 4.0, (f.getHeight() - 8) / 2.0, 0.0);
            w.draw(mouseX, mouseY, matrices);
            dev.materialshare.McClientCompat.pop(matrices);
            NeoGfx.unclip();
        }
    }

    @Override
    protected void drawButtonHoverTexts(int mouseX, int mouseY, float partialTicks, MatrixStack matrices) {
        if (ghostDepth > 0 || inTransition()) {
            return;
        }
        float p = NeoAnim.revealProgress();
        if (p < 1.0F && !NeoAnim.revealWipe) {
            NeoBackground.curtain(matrices, this.width, this.height, NeoAnim.revealLine(p));
            return;
        }
        super.drawButtonHoverTexts(mouseX, mouseY, partialTicks, matrices);
    }

    @Override
    public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
        focus = null;
        return super.onMouseClicked(mouseX, mouseY, mouseButton);
    }

    // ---- the keyboard ----

    private static final int KEY_TAB = 258;
    private static final int KEY_ENTER = 257;
    private static final int KEY_KP_ENTER = 335;
    private static final int KEY_SPACE = 32;
    private static final int KEY_RIGHT = 262;
    private static final int KEY_LEFT = 263;
    private static final int KEY_DOWN = 264;
    private static final int KEY_UP = 265;

    private boolean typing() {
        return navFields.stream().anyMatch(TextFieldWrapper::isFocused);
    }

    private List<Object> stops() {
        List<Object> stops = new ArrayList<>();
        for (ButtonBase b : navButtons) {
            if (usable(b)) {
                stops.add(b);
            }
        }
        stops.addAll(navFields);
        stops.sort(Comparator.comparingInt((Object o) -> y(o)).thenComparingInt(NeoScreen::x));
        return stops;
    }

    private static boolean usable(ButtonBase b) {
        return !(b instanceof NeoButton nb) || nb.usable();
    }

    private static int x(Object o) {
        return o instanceof ButtonBase b ? b.getX() : ((TextFieldWrapper<?>) o).getTextField().getX();
    }

    private static int y(Object o) {
        return o instanceof ButtonBase b ? b.getY() : ((TextFieldWrapper<?>) o).getTextField().getY();
    }

    private void choose(Object stop) {
        for (TextFieldWrapper<? extends GuiTextFieldGeneric> w : navFields) {
            w.setFocused(w == stop);
        }
        focus = stop instanceof ButtonBase b ? b : null;
    }

    private Object chosen() {
        if (focus != null) {
            return focus;
        }
        for (TextFieldWrapper<? extends GuiTextFieldGeneric> w : navFields) {
            if (w.isFocused()) {
                return w;
            }
        }
        return null;
    }

    @Override
    public boolean onKeyTyped(int keyCode, int scanCode, int modifiers) {
        if (keyCode == KEY_TAB) {
            List<Object> stops = stops();
            if (!stops.isEmpty()) {
                int i = stops.indexOf(chosen());
                int step = isShiftDown() ? -1 : 1;
                i = i < 0 ? (step > 0 ? 0 : stops.size() - 1) : Math.floorMod(i + step, stops.size());
                choose(stops.get(i));
                return true;
            }
        }
        if (!typing()) {
            if (focus != null && (keyCode == KEY_ENTER || keyCode == KEY_KP_ENTER || keyCode == KEY_SPACE)) {
                if (focus instanceof NeoButton nb) {
                    nb.press();
                } else {
                    focus.onMouseClicked(focus.getX() + 1, focus.getY() + 1, 0);
                }
                return true;
            }
            int dx = keyCode == KEY_RIGHT ? 1 : keyCode == KEY_LEFT ? -1 : 0;
            int dy = keyCode == KEY_DOWN ? 1 : keyCode == KEY_UP ? -1 : 0;
            if (dx != 0 || dy != 0) {
                if (focus == null) {
                    navButtons.stream().filter(NeoScreen::usable).min(Comparator.comparingInt((ButtonBase b) -> b.getY()).thenComparingInt(ButtonBase::getX))
                            .ifPresent(b -> focus = b);
                } else {
                    ButtonBase next = nearest(focus, dx, dy);
                    if (next != null) {
                        focus = next;
                    }
                }
                return true;
            }
        }
        return super.onKeyTyped(keyCode, scanCode, modifiers);
    }

    /** The button nearest to {@code from} in the direction (dx, dy); straight lines are preferred over diagonals. */
    private ButtonBase nearest(ButtonBase from, int dx, int dy) {
        float fx = from.getX() + from.getWidth() / 2.0F;
        float fy = from.getY() + from.getHeight() / 2.0F;
        ButtonBase best = null;
        float bestScore = Float.MAX_VALUE;
        for (ButtonBase b : navButtons) {
            if (b == from || !usable(b)) {
                continue;
            }
            float bx = b.getX() + b.getWidth() / 2.0F;
            float by = b.getY() + b.getHeight() / 2.0F;
            float along = (bx - fx) * dx + (by - fy) * dy;
            if (along <= 2.0F) {
                continue;
            }
            float across = Math.abs(dx != 0 ? by - fy : bx - fx);
            float score = along + across * 2.5F;
            if (score < bestScore) {
                bestScore = score;
                best = b;
            }
        }
        return best;
    }
}
