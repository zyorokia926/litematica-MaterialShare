package dev.materialshare.client;

import dev.materialshare.common.Breakdown;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeType;
import net.minecraft.util.Identifier;

/** Gives {@link Breakdown} the crafting recipes of the game the player is in. */
final class RecipeAdapter {
    private RecipeAdapter() {
    }

    static int stackSize(String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        return id == null || !dev.materialshare.McCompat.hasItem(id) ? 64 : dev.materialshare.McCompat.item(id).getMaxCount();
    }

    /**
     * {@code preferred} are the items the project needs: where a recipe accepts several items (any planks), one that
     * is in the project is taken, so the result stays in the kinds the build uses.
     */
    /** The slots that take any of several items seen by the last look at the recipes: first item to all of them. */
    private static final Map<String, List<String>> GROUPS = new LinkedHashMap<>();

    static Map<String, List<String>> groups() {
        return GROUPS;
    }

    static Breakdown.Recipes recipes(Set<String> preferred) {
        return recipes(preferred, null);
    }

    /** With the player's options of a project: their choices in such slots, and the items they left out. */
    static Breakdown.Recipes recipes(Set<String> preferred, dev.materialshare.common.BreakdownOptions options) {
        dev.materialshare.common.BreakdownOptions use = options == null ? new dev.materialshare.common.BreakdownOptions() : options;
        MinecraftClient client = MinecraftClient.getInstance();
        Map<String, List<Breakdown.Recipe>> byOutput = new HashMap<>();
        if (client.world != null) {
            var manager = client.world.getRecipeManager();
            for (CraftingRecipe recipe : dev.materialshare.McClientCompat.craftingRecipes(manager)) {
                ItemStack out = dev.materialshare.McClientCompat.recipeOutput(recipe, client);
                if (out.isEmpty()) {
                    continue;
                }
                Map<String, Integer> ingredients = new LinkedHashMap<>();
                boolean usable = true;
                for (Ingredient ingredient : recipe.getIngredients()) {
                    if (ingredient.isEmpty()) {
                        continue;
                    }
                    List<String> ids = new ArrayList<>();
                    for (ItemStack stack : ingredient.getMatchingStacks()) {
                        String id = dev.materialshare.McCompat.itemId(stack.getItem()).toString();
                        if (!ids.contains(id)) {
                            ids.add(id);
                        }
                    }
                    if (ids.size() > 1) {
                        GROUPS.putIfAbsent(ids.get(0), List.copyOf(ids));
                    }
                    String chosen = use.pick(ids, preferred);
                    if (chosen == null) {
                        usable = false;
                        break;
                    }
                    ingredients.merge(chosen, 1, Integer::sum);
                }
                if (usable && !ingredients.isEmpty()) {
                    byOutput.computeIfAbsent(dev.materialshare.McCompat.itemId(out.getItem()).toString(), k -> new ArrayList<>())
                            .add(new Breakdown.Recipe(out.getCount(), ingredients));
                }
            }
        }
        Breakdown.Recipes base = id -> byOutput.getOrDefault(id, List.of());
        return options == null ? base : options.wrap(base);
    }
}
