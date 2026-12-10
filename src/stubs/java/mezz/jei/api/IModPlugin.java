package mezz.jei.api;

/**
 * Compile-only copy of the part of JEI's plugin interface that {@code dev.materialshare.client.JeiPlugin} uses. It is not in
 * the jar and not on the run-time class path: when JEI is installed, its own interface is used (the real method returns an
 * Identifier, which our implementation returns too).
 */
public interface IModPlugin {
    Object getPluginUid();

    default void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
    }

    default void onRuntimeUnavailable() {
    }
}
