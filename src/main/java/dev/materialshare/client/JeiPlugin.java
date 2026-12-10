package dev.materialshare.client;

import net.minecraft.util.Identifier;

/**
 * JEI's way to reach its runtime: JEI finds this class through the "jei_mod_plugin" entrypoint in fabric.mod.json and loads
 * it only when JEI is installed. [Show recipe] uses the runtime through reflection (RecipeViewers).
 */
public final class JeiPlugin implements mezz.jei.api.IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.tryParse("litematica_materialshare:jei");
    }

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
        RecipeViewers.jeiRuntime = runtime;
    }

    @Override
    public void onRuntimeUnavailable() {
        RecipeViewers.jeiRuntime = null;
    }
}
