package dev.materialshare.fapi.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 1.16 and 1.16.1: fires ScreenEvents.afterRender right after the open screen is drawn. */
@Mixin(net.minecraft.client.render.GameRenderer.class)
public abstract class GameRendererMixin {
    @Redirect(method = "render(FJZ)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/Screen;render(Lnet/minecraft/client/util/math/MatrixStack;IIF)V"))
    private void materialshare$afterRender(net.minecraft.client.gui.screen.Screen screen, net.minecraft.client.util.math.MatrixStack matrices,
                                           int mouseX, int mouseY, float tickDelta) {
        screen.render(matrices, mouseX, mouseY, tickDelta);
        dev.materialshare.fapi.ScreenEvents.fireAfterRender(screen, matrices, mouseX, mouseY, tickDelta);
    }
}
