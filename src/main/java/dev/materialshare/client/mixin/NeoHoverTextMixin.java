package dev.materialshare.client.mixin;

import dev.materialshare.client.NeoScreen;
import dev.materialshare.client.NeoTooltip;
import dev.materialshare.client.config.ConfigScreen;
import fi.dy.masa.malilib.render.RenderUtils;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On the screens of this mod, malilib's hover texts (the explanations of the settings) are drawn in the new look too. */
@Mixin(value = RenderUtils.class, remap = false)
public abstract class NeoHoverTextMixin {
    @Inject(method = "drawHoverText", at = @At("HEAD"), cancellable = true)
    private static void materialshare$neo(int x, int y, List<String> lines, MatrixStack matrices, CallbackInfo ci) {
        if (!dev.materialshare.client.NeoTheme.NEON) {
            return;
        }
        var screen = MinecraftClient.getInstance().currentScreen;
        if ((screen instanceof NeoScreen || screen instanceof ConfigScreen) && lines != null && !lines.isEmpty()) {
            ci.cancel();
            NeoTooltip.draw(matrices, lines, x, y);
        }
    }
}
