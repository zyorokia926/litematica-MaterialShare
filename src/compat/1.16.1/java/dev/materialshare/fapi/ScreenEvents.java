package dev.materialshare.fapi;

/** A screen was set up (fired by ScreenInitMixin) or drawn (afterRender, fired by GameRendererMixin). */
public final class ScreenEvents {
    public static final Event<AfterInit> AFTER_INIT = new Event<>();
    private static final java.util.Map<net.minecraft.client.gui.screen.Screen, Event<AfterRender>> AFTER_RENDER = new java.util.WeakHashMap<>();

    private ScreenEvents() {
    }

    public interface AfterInit {
        void afterInit(net.minecraft.client.MinecraftClient client, net.minecraft.client.gui.screen.Screen screen, int width, int height);
    }

    public interface AfterRender {
        void afterRender(net.minecraft.client.gui.screen.Screen screen, net.minecraft.client.util.math.MatrixStack matrices, int mouseX, int mouseY,
                         float tickDelta);
    }

    /** The listeners drawn after this screen (cleared when the screen is set up again, as in Fabric API). */
    public static Event<AfterRender> afterRender(net.minecraft.client.gui.screen.Screen screen) {
        return AFTER_RENDER.computeIfAbsent(screen, s -> new Event<>());
    }

    public static void clear(net.minecraft.client.gui.screen.Screen screen) {
        AFTER_RENDER.remove(screen);
    }

    public static void fireAfterRender(net.minecraft.client.gui.screen.Screen screen, net.minecraft.client.util.math.MatrixStack matrices,
                                       int mouseX, int mouseY, float tickDelta) {
        Event<AfterRender> e = AFTER_RENDER.get(screen);
        if (e != null) {
            for (AfterRender l : e.listeners()) {
                l.afterRender(screen, matrices, mouseX, mouseY, tickDelta);
            }
        }
    }
}
