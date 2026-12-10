package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import fi.dy.masa.malilib.interfaces.IConfirmationListener;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;

/**
 * A question before something that cannot be undone (delete, empty the trash, reset, overwrite): a card over the dimmed
 * screen it came from, with a warning sign, the question, and two buttons. It unfolds from its middle when it opens and
 * folds away when answered. The keyboard starts on "Cancel" (Enter there is safe); Esc also cancels.
 * Takes the place of malilib's GuiConfirmAction with the same arguments.
 */
public class NeoConfirm extends NeoScreen {
    private static final long OPEN_MS = 300;

    private final int cardWidth;
    private final String message;
    private final IConfirmationListener listener;
    private final boolean danger;
    private long openedAt;
    private int cx;
    private int cy;
    private int cw;
    private int ch;
    private int messageH;

    public NeoConfirm(int width, String title, IConfirmationListener listener, Screen parent, String message) {
        this(width, title, listener, parent, message, true);
    }

    public NeoConfirm(int width, String title, IConfirmationListener listener, Screen parent, String message, boolean danger) {
        this.cardWidth = width;
        this.listener = listener;
        this.message = message;
        this.danger = danger;
        this.setParent(parent);
        this.setTitle(title);
    }

    @Override
    boolean isDialog() {
        return true;
    }

    @Override
    protected boolean drawsRoom() {
        return false;
    }

    private int accent() {
        return danger ? NeoTheme.RED : NeoTheme.GOLD;
    }

    @Override
    public void initGui() {
        if (openedAt == 0) {
            openedAt = NeoAnim.now();
        }
        super.initGui();
        String yes = Lang.t("neo.confirm.yes");
        String no = Lang.t("neo.confirm.no");
        cw = Math.max(160, Math.min(cardWidth, this.width - 24));
        int textW = cw - 24;
        messageH = UiText.wrappedHeight(message, textW);
        int bw = Math.max(Lang.buttonWidth(this, yes, 80), Lang.buttonWidth(this, no, 80));
        ch = 14 + 12 + 8 + messageH + 12 + 20 + 8 + 10 + 6;
        cx = (this.width - cw) / 2;
        cy = Math.max(4, (this.height - ch) / 2);
        int by = cy + ch - 6 - 10 - 8 - 20;
        int gap = 8;
        int bx = cx + (cw - bw * 2 - gap) / 2;
        NeoButton ok = new NeoButton(bx, by, bw, 20, yes);
        ok.forceKind(danger ? NeoButton.Kind.DANGER : NeoButton.Kind.NORMAL);
        addButton(ok, (b, mb) -> {
            listener.onActionConfirmed();
            openGui(getParent());
        });
        NeoButton cancel = new NeoButton(bx + bw + gap, by, bw, 20, no);
        addButton(cancel, (b, mb) -> {
            listener.onActionCancelled();
            openGui(getParent());
        });
        setKeyboardFocus(cancel);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
        if (ghostDepth > 0) {
            super.render(matrices, mouseX, mouseY, partialTicks);
            return;
        }
        boolean anim = NeoAnim.on();
        float t = (NeoAnim.now() - openedAt) / (float) OPEN_MS;
        float open = anim ? NeoAnim.easeOutCubic(t * 1.3F) : 1.0F;
        float pop = anim ? NeoAnim.easeOutBack(t) : 1.0F;
        // the screen it came from, dimmed
        Screen parent = getParent();
        if (parent instanceof NeoScreen ns) {
            NeoBackground.draw(new MatrixStack(), this.width, this.height);
            ns.renderAsGhost(matrices, partialTicks);
        } else if (parent != null) {
            parent.render(matrices, -10000, -10000, partialTicks);
        } else {
            NeoBackground.draw(new MatrixStack(), this.width, this.height);
        }
        dim(matrices, open);
        float scale = 0.9F + 0.1F * pop;
        dev.materialshare.McClientCompat.push(matrices);
        dev.materialshare.McClientCompat.translate(matrices, cx + cw / 2.0F, cy + ch / 2.0F, 0.0F);
        dev.materialshare.McClientCompat.scale(matrices, scale, scale, 1.0F);
        dev.materialshare.McClientCompat.translate(matrices, -(cx + cw / 2.0F), -(cy + ch / 2.0F), 0.0F);
        float half = (ch / 2.0F + 16) * open;
        NeoGfx.clip(dev.materialshare.McClientCompat.pose(matrices), cx - 20, cy + ch / 2.0F - half, cw + 40, half * 2);
        super.render(matrices, mouseX, mouseY, partialTicks);
        NeoGfx.unclip();
        dev.materialshare.McClientCompat.pop(matrices);
    }

    private void dim(MatrixStack matrices, float amount) {
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        NeoPaint.rect(0, 0, this.width, this.height, NeoTheme.alpha(0xFF05070D, 0.62F * amount));
        float r = Math.max(this.width, this.height) * 0.6F;
        NeoPaint.disc(this.width / 2.0F, this.height / 2.0F, r, NeoTheme.alpha(accent(), 0.10F * amount), 0);
        NeoGfx.end();
    }

    /** Folds the card away over the screen it came back to ({@code p} 0 to 1). */
    void drawClosing(MatrixStack matrices, float p, float partialTicks) {
        float e = p * p;
        dim(matrices, 1.0F - p);
        dev.materialshare.McClientCompat.push(matrices);
        float scale = 1.0F - 0.08F * e;
        dev.materialshare.McClientCompat.translate(matrices, cx + cw / 2.0F, cy + ch / 2.0F, 0.0F);
        dev.materialshare.McClientCompat.scale(matrices, scale, scale, 1.0F);
        dev.materialshare.McClientCompat.translate(matrices, -(cx + cw / 2.0F), -(cy + ch / 2.0F), 0.0F);
        float half = (ch / 2.0F + 16) * (1.0F - e);
        if (half > 0.5F) {
            NeoGfx.clip(dev.materialshare.McClientCompat.pose(matrices), cx - 20, cy + ch / 2.0F - half, cw + 40, half * 2);
            renderAsGhost(matrices, partialTicks);
            NeoGfx.unclip();
        }
        dev.materialshare.McClientCompat.pop(matrices);
    }

    @Override
    protected void drawUnderButtons(MatrixStack matrices, int mouseX, int mouseY) {
        int x2 = cx + cw;
        int y2 = cy + ch;
        int a = accent();
        NeoGfx.begin(dev.materialshare.McClientCompat.pose(matrices));
        if (!NeoTheme.NEON) {
            // the plain look: malilib's dialog box (black with a grey frame), no warning sign
            NeoPaint.rect(cx, cy, x2, y2, 0xF0000000);
            NeoPaint.frame(cx, cy, x2, y2, 1, 0xFF999999, 0xFF999999);
        } else {
        NeoPaint.halo(cx, cy + 4, x2, y2 + 2, 8, 14, NeoTheme.alpha(0xFF000000, 0.6F), 0);
        NeoPaint.halo(cx, cy, x2, y2, 8, 6, NeoTheme.alpha(a, 0.22F), 0);
        NeoPaint.roundV(cx, cy, x2, y2, 8, 0xFA141B2E, 0xFA0B101C);
        NeoPaint.ring(cx, cy, x2, y2, 8, 1, NeoTheme.alpha(a, 0.9F), NeoTheme.alpha(NeoTheme.PINK, 0.6F));
        NeoPaint.hgrad(cx + 10, cy + 1, cx + cw / 2.0F, cy + 3, NeoTheme.alpha(a, 0.0F), NeoTheme.alpha(a, 0.9F));
        NeoPaint.hgrad(cx + cw / 2.0F, cy + 1, x2 - 10, cy + 3, NeoTheme.alpha(a, 0.9F), NeoTheme.alpha(a, 0.0F));
        NeoPaint.warning(cx + 20, cy + 20, 13, a, 0xFF141B2E);
        }
        NeoGfx.end();
        int tx = NeoTheme.NEON ? cx + 34 : cx + 12;
        dev.materialshare.McClientCompat.text(this.textRenderer, matrices, UiText.fit(this.title, cw - 46), tx, cy + 16, NeoTheme.TEXT);
        UiText.drawWrapped(matrices, message, cx + 12, cy + 14 + 12 + 8, cw - 24, NeoTheme.TEXT_SOFT);
        String hint = Lang.t("neo.confirm.hint");
        int hw = this.textRenderer.getWidth(hint);
        dev.materialshare.McClientCompat.text(this.textRenderer, matrices, UiText.fit(hint, cw - 16), cx + Math.max(8, (cw - hw) / 2),
                y2 - 6 - 10, NeoTheme.alpha(NeoTheme.TEXT_DIM, 0.8F));
    }
}
