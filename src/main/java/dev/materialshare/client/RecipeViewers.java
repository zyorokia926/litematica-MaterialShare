package dev.materialshare.client;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/**
 * Opens the recipe screen of a recipe mod (REI, EMI or JEI) for an item, through reflection so none of them is needed.
 * When none is installed, the buttons are not shown.
 */
final class RecipeViewers {
    private RecipeViewers() {
    }

    /** JEI's runtime, handed over by JeiPlugin when JEI has started (JEI has no static way to get it). */
    static volatile Object jeiRuntime;

    static boolean available() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("roughlyenoughitems") || loader.isModLoaded("emi") || loader.isModLoaded("jei");
    }

    /** Shows how to make the item; false when no recipe mod could show it. */
    static boolean show(String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        if (id == null || !dev.materialshare.McCompat.hasItem(id)) {
            return false;
        }
        ItemStack stack = new ItemStack(dev.materialshare.McCompat.item(id));
        FabricLoader loader = FabricLoader.getInstance();
        return (loader.isModLoaded("emi") && emi(stack)) || (loader.isModLoaded("roughlyenoughitems") && rei(stack))
                || (loader.isModLoaded("jei") && jei(stack));
    }

    private static boolean emi(ItemStack stack) {
        try {
            Class<?> emiStack = Class.forName("dev.emi.emi.api.stack.EmiStack");
            Object s = emiStack.getMethod("of", ItemStack.class).invoke(null, stack);
            Class<?> ingredient = Class.forName("dev.emi.emi.api.stack.EmiIngredient");
            Class.forName("dev.emi.emi.api.EmiApi").getMethod("displayRecipes", ingredient).invoke(null, s);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static boolean rei(ItemStack stack) {
        try {
            Object entry = Class.forName("me.shedaniel.rei.api.common.util.EntryStacks").getMethod("of", ItemStack.class)
                    .invoke(null, stack);
            Object builder = Class.forName("me.shedaniel.rei.api.client.view.ViewSearchBuilder").getMethod("builder").invoke(null);
            Method add = find(builder.getClass(), "addRecipesFor", 1);
            builder = add.invoke(builder, entry);
            Object opened = find(builder.getClass(), "open", 0).invoke(builder);
            return !(opened instanceof Boolean b) || b;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static boolean jei(ItemStack stack) {
        try {
            Object runtime = jeiRuntime;
            if (runtime == null) {
                return false;
            }
            Object helpers = find(runtime.getClass(), "getJeiHelpers", 0).invoke(runtime);
            Object factory = find(helpers.getClass(), "getFocusFactory", 0).invoke(helpers);
            Class<?> roles = Class.forName("mezz.jei.api.recipe.RecipeIngredientRole");
            Object output = roles.getField("OUTPUT").get(null);
            Object type = Class.forName("mezz.jei.api.constants.VanillaTypes").getField("ITEM_STACK").get(null);
            Object focus = find(factory.getClass(), "createFocus", 3).invoke(factory, output, type, stack);
            Object gui = find(runtime.getClass(), "getRecipesGui", 0).invoke(runtime);
            Class<?> focusType = Class.forName("mezz.jei.api.recipe.IFocus");
            gui.getClass().getMethod("show", focusType).invoke(gui, focus);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** A public method by name and number of parameters, searched on the interfaces too (the classes are often hidden). */
    private static Method find(Class<?> type, String name, int params) throws NoSuchMethodException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) {
                for (Method m : i.getMethods()) {
                    if (m.getName().equals(name) && m.getParameterCount() == params) {
                        return m;
                    }
                }
            }
        }
        for (Method m : type.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == params) {
                m.setAccessible(true);
                return m;
            }
        }
        throw new NoSuchMethodException(name);
    }

    /** Opens it, or says in the corner that no recipe mod could. */
    static void showOrSay(String itemId) {
        if (!show(itemId)) {
            fi.dy.masa.malilib.util.InfoUtils.showGuiOrInGameMessage(fi.dy.masa.malilib.gui.Message.MessageType.WARNING,
                    Lang.t("recipe.none"));
        }
    }
}
