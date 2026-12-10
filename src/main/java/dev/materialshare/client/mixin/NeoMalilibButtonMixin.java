package dev.materialshare.client.mixin;

import dev.materialshare.client.Lang;
import dev.materialshare.client.NeoButton;
import dev.materialshare.client.config.ConfigScreen;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.ConfigButtonBoolean;
import fi.dy.masa.malilib.gui.interfaces.IGuiIcon;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On this mod's settings screen only, malilib's own buttons (the on/off settings, the numbers, the reset buttons) are
 * drawn in the new look, the on/off ones with a sliding switch. Every other mod's screens keep malilib's look.
 * Nothing changes in the plain look ({@code NeoTheme.NEON} false).
 */
@Mixin(value = ButtonGeneric.class, remap = false)
public abstract class NeoMalilibButtonMixin extends ButtonBase {
    @Shadow @Final protected IGuiIcon icon;

    private NeoMalilibButtonMixin(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void materialshare$neo(int mouseX, int mouseY, boolean selected, MatrixStack matrices, CallbackInfo ci) {
        if (!dev.materialshare.client.NeoTheme.NEON || !(MinecraftClient.getInstance().currentScreen instanceof ConfigScreen) || icon != null
                || (Object) this instanceof NeoButton) {
            return;
        }
        ci.cancel();
        if (!visible) {
            return;
        }
        this.hovered = isMouseOver(mouseX, mouseY);
        Boolean toggle = null;
        String shown = displayString;
        if ((Object) this instanceof ConfigButtonBoolean) {
            String plain = net.minecraft.util.Formatting.strip(displayString);
            toggle = "true".equalsIgnoreCase(plain == null ? "" : plain.trim());
            // the switch shows the state; the words say it in the player's language (instead of true / false)
            shown = toggle ? Lang.t("neo.on") : "§7" + Lang.t("neo.off");
        }
        NeoButton.paint(matrices, textRenderer, x, y, width, height, shown, enabled, hovered, false, mouseX, mouseY, toggle);
    }
}
