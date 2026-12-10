package dev.materialshare;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;

/** The client-only part of {@link McCompat} (kept apart so a dedicated server never touches client classes). */
public final class McClientCompat {
    private McClientCompat() {
    }

    public static void renderItemIcon(MinecraftClient client, DrawContext matrices, ItemStack stack, int x, int y) {
        matrices.drawItem(stack, x, y);
    }

    /** What the recipe makes: from 1.21.2 on a recipe only tells it through its displays. */
    public static ItemStack recipeOutput(CraftingRecipe recipe, MinecraftClient client) {
        for (net.minecraft.recipe.display.RecipeDisplay display : recipe.getDisplays()) {
            if (display.result() instanceof net.minecraft.recipe.display.SlotDisplay.StackSlotDisplay s) {
                return s.stack().copy();
            }
            if (display.result() instanceof net.minecraft.recipe.display.SlotDisplay.ItemSlotDisplay i) {
                return new ItemStack(i.item());
            }
        }
        return ItemStack.EMPTY;
    }

    /** The ingredients of a crafting recipe (one per filled slot). */
    public static java.util.List<net.minecraft.recipe.Ingredient> ingredients(CraftingRecipe recipe) {
        return recipe.getIngredientPlacement().getIngredients();
    }

    public static boolean isEmpty(net.minecraft.recipe.Ingredient ingredient) {
        return false;
    }

    public static ItemStack[] matchingStacks(net.minecraft.recipe.Ingredient ingredient) {
        return ingredient.getMatchingItems().map(ItemStack::new).toArray(ItemStack[]::new);
    }

    /** From 1.21.5 on every drawing names its own render pipeline: nothing to choose here. */
    public static void useShaderPositionTex() {
    }

    public static void useShaderPositionColor() {
    }

    public static void useShaderLines() {
    }

    /** Litematica gives the schematic file as a Path from 0.22 (1.21.5) on. */
    public static java.io.File file(java.nio.file.Path path) {
        return path == null ? null : path.toFile();
    }

    /** Registers /materialshare (the client command API of Fabric API from 1.19 on is the "v2" one). */
    public static void registerCommands() {
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> {
                    dispatcher.register(dev.materialshare.client.ClientCommands.tree(
                        net.fabricmc.fabric.api.client.command.v2.ClientCommandManager::literal,
                        net.fabricmc.fabric.api.client.command.v2.ClientCommandManager::argument));
                    dispatcher.register(dev.materialshare.client.ClientCommands.chatTree(
                        net.fabricmc.fabric.api.client.command.v2.ClientCommandManager::literal,
                        net.fabricmc.fabric.api.client.command.v2.ClientCommandManager::argument));
                });
    }

    /** The stream of a file in the resource packs, or null when there is none. */
    public static java.io.InputStream openResource(net.minecraft.util.Identifier id) throws java.io.IOException {
        var resource = MinecraftClient.getInstance().getResourceManager().getResource(id).orElse(null);
        return resource == null ? null : resource.getInputStream();
    }

    // ---- 2D drawing (from 1.20 on the screens draw through a DrawContext) ----

    public static void fill(DrawContext g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y2, color);
    }

    public static void text(net.minecraft.client.font.TextRenderer font, DrawContext g, String text, int x, int y, int color) {
        g.drawTextWithShadow(font, text, x, y, color);
    }

    public static void texture(DrawContext g, net.minecraft.util.Identifier texture, int x, int y, int w, int h, float u, float v,
                               int regionW, int regionH, int textureW, int textureH) {
        g.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, regionW, regionH, textureW, textureH);
    }

    public static void tooltip(net.minecraft.client.gui.screen.Screen screen, DrawContext g,
                               java.util.List<? extends net.minecraft.text.OrderedText> lines, int x, int y) {
        g.drawOrderedTooltip(MinecraftClient.getInstance().textRenderer, lines, x, y);
    }

    /** The background of a vanilla button of this size. */
    public static void vanillaButton(DrawContext g, int x, int y, int w, int h, boolean hover) {
        g.drawGuiTexture(RenderPipelines.GUI_TEXTURED, net.minecraft.util.Identifier.of(hover ? "widget/button_highlighted" : "widget/button"), x, y, w, h);
    }

    /**
     * The stack the zoomed map of the breakdown screen is drawn with. From 1.21.2 on the screen's drawing is collected and
     * drawn later, so the move and the zoom go onto the DrawContext's own matrices (not the model view matrix).
     */
    public static DrawContext freshStack(DrawContext matrices) {
        mapContext = matrices;
        matrices.getMatrices().pushMatrix();
        matrices.getMatrices().translate(mapX, mapY);
        matrices.getMatrices().scale(mapZoom, mapZoom);
        return matrices;
    }

    private static DrawContext mapContext;
    private static float mapX;
    private static float mapY;
    private static float mapZoom = 1.0F;

    public static void cursorToEnd(net.minecraft.client.gui.widget.TextFieldWidget field) {
        field.setCursorToEnd(false);
    }

    public static java.util.UUID sessionUuid(MinecraftClient client) {
        return client.getSession().getUuidOrNull();
    }

    public static boolean debugHud(MinecraftClient client) {
        return client.getDebugHud().shouldShowDebugHud();
    }

    /**
     * The crafting recipes. From 1.21.2 on the server no longer sends the recipes to the players, so they come from the
     * game's own server (single player and the player who opened the world to LAN); elsewhere the list is empty.
     */
    public static java.util.List<CraftingRecipe> craftingRecipes(net.minecraft.recipe.RecipeManager manager) {
        net.minecraft.recipe.RecipeManager all = manager;
        var server = MinecraftClient.getInstance().getServer();
        if (!(all instanceof net.minecraft.recipe.ServerRecipeManager) && server != null) {
            all = server.getRecipeManager();
        }
        if (!(all instanceof net.minecraft.recipe.ServerRecipeManager serverRecipes)) {
            return java.util.List.of();
        }
        return serverRecipes.values().stream().map(net.minecraft.recipe.RecipeEntry::value)
                .filter(r -> r instanceof CraftingRecipe).map(r -> (CraftingRecipe) r).toList();
    }

    public static net.minecraft.util.Identifier entrySkin(net.minecraft.client.network.PlayerListEntry entry) {
        return entry.getSkinTextures().body().texturePath();
    }

    public static net.minecraft.util.Identifier defaultSkin(java.util.UUID id) {
        return net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(id).body().texturePath();
    }

    /** Fetches the skin of this profile; the callback comes when the picture is downloaded and registered. */
    public static void loadSkin(MinecraftClient client, com.mojang.authlib.GameProfile profile,
                                java.util.function.Consumer<net.minecraft.util.Identifier> then) {
        client.getSkinProvider().fetchSkinTextures(profile).thenAccept(found -> found.ifPresent(textures -> then.accept(textures.body().texturePath())));
    }

    /** Moves and scales everything drawn until {@link #endMapTransform()} (the zoomed map; applied in {@link #freshStack}). */
    public static void beginMapTransform(float x, float y, float zoom) {
        mapX = x;
        mapY = y;
        mapZoom = zoom;
    }

    public static void endMapTransform() {
        if (mapContext != null) {
            mapContext.getMatrices().popMatrix();
            mapContext = null;
        }
    }

    /** A vanilla button (for adding to a vanilla screen). */
    public static net.minecraft.client.gui.widget.ButtonWidget button(int x, int y, int w, int h, String text, Runnable onPress) {
        return net.minecraft.client.gui.widget.ButtonWidget.builder(dev.materialshare.McCompat.literal(text), b -> onPress.run()).dimensions(x, y, w, h).build();
    }

    /** Whether the 3D preview works here (its drawing is written for the GL of Minecraft up to 1.21.4). */
    public static final boolean HAS_3D = false;

    /** The matrix stack of a screen's drawing; from 1.21.6 on it also tells NeoGfx the draw context of the frame. */
    public static org.joml.Matrix3x2fStack pose(net.minecraft.client.gui.DrawContext g) {
        dev.materialshare.NeoGfx.context(g);
        return g.getMatrices();
    }

    public static void push(net.minecraft.client.gui.DrawContext g) {
        g.getMatrices().pushMatrix();
    }

    public static void pop(net.minecraft.client.gui.DrawContext g) {
        g.getMatrices().popMatrix();
    }

    public static void translate(net.minecraft.client.gui.DrawContext g, double x, double y, double z) {
        g.getMatrices().translate((float) x, (float) y);
    }

    public static void scale(net.minecraft.client.gui.DrawContext g, double x, double y, double z) {
        g.getMatrices().scale((float) x, (float) y);
    }

    /** The GUI matrix as a 4x4 JOML matrix (the 3D preview places its picture with it). */
    public static org.joml.Matrix4f guiMatrix(net.minecraft.client.gui.DrawContext g) {
        org.joml.Matrix3x2f m = g.getMatrices();
        return new org.joml.Matrix4f(m.m00, m.m01, 0, 0, m.m10, m.m11, 0, 0, 0, 0, 1, 0, m.m20, m.m21, 0, 1);
    }

    /** A chat text that opens the address in the browser when clicked (the game asks first). */
    public static net.minecraft.text.MutableText link(String text, String url) {
        return net.minecraft.text.Text.literal(text).setStyle(net.minecraft.text.Style.EMPTY
                .withColor(net.minecraft.util.Formatting.AQUA).withUnderline(true)
                .withClickEvent(new net.minecraft.text.ClickEvent.OpenUrl(java.net.URI.create(url)))
                .withHoverEvent(new net.minecraft.text.HoverEvent.ShowText(net.minecraft.text.Text.literal(url))));
    }

    /** The host name the player typed to join this server ("localhost" in a world of their own), without the port. */
    public static String serverHost(net.minecraft.client.MinecraftClient client) {
        if (client.isIntegratedServerRunning() || client.getCurrentServerEntry() == null) {
            return "localhost";
        }
        String a = client.getCurrentServerEntry().address.trim();
        if (a.startsWith("[")) {
            int end = a.indexOf(']');
            return end > 0 ? a.substring(0, end + 1) : a;
        }
        int colon = a.indexOf(':');
        return colon >= 0 && a.indexOf(':', colon + 1) < 0 ? a.substring(0, colon) : a;
    }

    public static java.util.List<? extends net.minecraft.recipe.Recipe<?>> smeltingRecipes(net.minecraft.recipe.RecipeManager manager) {
        return java.util.List.of();
    }

    public static java.util.List<? extends net.minecraft.recipe.Recipe<?>> stonecuttingRecipes(net.minecraft.recipe.RecipeManager manager) {
        return java.util.List.of();
    }

    /** What any recipe makes. */
    public static net.minecraft.item.ItemStack anyRecipeOutput(Object recipe, net.minecraft.client.MinecraftClient client) {
        return net.minecraft.item.ItemStack.EMPTY;
    }

    /** The items each ingredient of a recipe can be (empty ingredients left out). */
    public static java.util.List<net.minecraft.item.ItemStack[]> ingredientChoices(net.minecraft.recipe.Recipe<?> recipe) {
        return java.util.List.of(); // the client has no recipes from 1.21.2 on
    }

    /** Whether the screen shows its recipe book (the missing-items strip makes room for it). */
    public static boolean recipeBookOpen(Object screen) {
        return false; // the recipe book of RecipeBookScreen is not reachable
    }

    /** Grass, snow layers, flowers and the like: blocks a player places over without thinking (not "extra" blocks). */
    public static boolean isReplaceable(net.minecraft.block.BlockState state) {
        return state.isReplaceable();
    }

    /** Reads a part of the last frame (pixels, top left origin) and saves it as a PNG file (from 1.21.5 the frame comes a little later). */
    public static void saveFrameRegion(net.minecraft.client.MinecraftClient client, int x, int y, int w, int h, java.nio.file.Path file) throws java.io.IOException {
        net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(client.getFramebuffer(), frame -> {
            try (frame) {
                int x0 = Math.max(0, Math.min(x, frame.getWidth() - 1));
                int y0 = Math.max(0, Math.min(y, frame.getHeight() - 1));
                int cw = Math.max(1, Math.min(w, frame.getWidth() - x0));
                int ch = Math.max(1, Math.min(h, frame.getHeight() - y0));
                try (net.minecraft.client.texture.NativeImage part = new net.minecraft.client.texture.NativeImage(cw, ch, false)) {
                    frame.copyRect(part, x0, y0, 0, 0, cw, ch, false, false);
                    part.writeTo(file);
                }
            } catch (java.io.IOException e) {
                System.err.println("[MaterialShare] could not save " + file + ": " + e);
            }
        });
    }
}
