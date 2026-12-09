package dev.materialshare.client;

import dev.materialshare.common.Project;
import dev.materialshare.common.Task;
import dev.materialshare.common.TaskPlanner;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;

/** Gives {@link TaskPlanner} the recipes of the crafting table, the furnace and the stonecutter of the game. */
final class TaskRecipes {
    private TaskRecipes() {
    }

    /** Where a recipe accepts several items (any planks), one the project needs is taken, as on the raw materials map. */
    static TaskPlanner.Recipes recipes(Set<String> preferred) {
        MinecraftClient client = MinecraftClient.getInstance();
        Map<String, List<TaskPlanner.Recipe>> byOutput = new HashMap<>();
        if (client.world != null) {
            var manager = client.world.getRecipeManager();
            for (var recipe : dev.materialshare.McClientCompat.craftingRecipes(manager)) {
                add(byOutput, Task.Kind.CRAFT, recipe, client, preferred);
            }
            for (var recipe : dev.materialshare.McClientCompat.stonecuttingRecipes(manager)) {
                add(byOutput, Task.Kind.CUT, recipe, client, preferred);
            }
            for (var recipe : dev.materialshare.McClientCompat.smeltingRecipes(manager)) {
                add(byOutput, Task.Kind.SMELT, recipe, client, preferred);
            }
        }
        return id -> byOutput.getOrDefault(id, List.of());
    }

    private static void add(Map<String, List<TaskPlanner.Recipe>> byOutput, Task.Kind kind, net.minecraft.recipe.Recipe<?> recipe,
            MinecraftClient client, Set<String> preferred) {
        ItemStack out = dev.materialshare.McClientCompat.anyRecipeOutput(recipe, client);
        if (out.isEmpty()) {
            return;
        }
        Map<String, Integer> ingredients = new LinkedHashMap<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                continue;
            }
            String chosen = null;
            for (ItemStack stack : ingredient.getMatchingStacks()) {
                String id = dev.materialshare.McCompat.itemId(stack.getItem()).toString();
                if (chosen == null) {
                    chosen = id;
                }
                if (preferred.contains(id)) {
                    chosen = id;
                    break;
                }
            }
            if (chosen == null) {
                return;
            }
            ingredients.merge(chosen, 1, Integer::sum);
        }
        if (!ingredients.isEmpty()) {
            byOutput.computeIfAbsent(dev.materialshare.McCompat.itemId(out.getItem()).toString(), k -> new ArrayList<>())
                    .add(new TaskPlanner.Recipe(kind, out.getCount(), ingredients));
        }
    }

    /** Works out a new plan for a project from what is still missing, and sends it to the server. Returns the cards. */
    static List<Task> rebuild(Project project) {
        Map<String, Integer> stock = ClientProjectCache.storage(project.name()).stock();
        List<Task> plan = TaskPlanner.plan(TaskPlanner.missing(project, stock), TaskPlanner.spare(project, stock),
                recipes(project.items().keySet()));
        ClientNet.sendTasks(project.name(), plan);
        return plan;
    }
}
