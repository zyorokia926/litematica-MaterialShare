package dev.materialshare;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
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

    public static ItemStack recipeOutput(CraftingRecipe recipe, MinecraftClient client) {
        return recipe.getResult(client.world.getRegistryManager());
    }

    public static void useShaderPositionTex() {
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
    }

    public static void useShaderPositionColor() {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
    }

    public static void useShaderLines() {
        RenderSystem.setShader(GameRenderer::getRenderTypeLinesProgram);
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
        g.drawTexture(texture, x, y, w, h, u, v, regionW, regionH, textureW, textureH);
    }

    public static void tooltip(net.minecraft.client.gui.screen.Screen screen, DrawContext g,
                               java.util.List<? extends net.minecraft.text.OrderedText> lines, int x, int y) {
        g.drawOrderedTooltip(MinecraftClient.getInstance().textRenderer, lines, x, y);
    }

    /** The background of a vanilla button of this size. */
    public static void vanillaButton(DrawContext g, int x, int y, int w, int h, boolean hover) {
        g.drawGuiTexture(new net.minecraft.util.Identifier(hover ? "widget/button_highlighted" : "widget/button"), x, y, w, h);
    }

    /** The stack the zoomed map of the breakdown screen is drawn with. */
    public static DrawContext freshStack(DrawContext matrices) {
        return matrices;
    }

    public static void cursorToEnd(net.minecraft.client.gui.widget.TextFieldWidget field) {
        field.setCursorToEnd(false);
    }

    public static java.util.UUID sessionUuid(MinecraftClient client) {
        return client.getSession().getUuidOrNull();
    }

    public static boolean debugHud(MinecraftClient client) {
        return client.getDebugHud().shouldShowDebugHud();
    }

    public static java.util.List<CraftingRecipe> craftingRecipes(net.minecraft.recipe.RecipeManager manager) {
        return manager.listAllOfType(net.minecraft.recipe.RecipeType.CRAFTING).stream()
                .map(net.minecraft.recipe.RecipeEntry::value).toList();
    }

    public static net.minecraft.util.Identifier entrySkin(net.minecraft.client.network.PlayerListEntry entry) {
        return entry.getSkinTextures().texture();
    }

    public static net.minecraft.util.Identifier defaultSkin(java.util.UUID id) {
        return net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(id).texture();
    }

    /** Fetches the skin of this profile; the callback comes when the picture is downloaded and registered. */
    public static void loadSkin(MinecraftClient client, com.mojang.authlib.GameProfile profile,
                                java.util.function.Consumer<net.minecraft.util.Identifier> then) {
        client.getSkinProvider().fetchSkinTextures(profile).thenAccept(textures -> then.accept(textures.texture()));
    }

    /** Moves and scales everything drawn until {@link #endMapTransform()} (the zoomed map of the breakdown screen). */
    public static void beginMapTransform(float x, float y, float zoom) {
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.translate(x, y, 0.0F);
        modelView.scale(zoom, zoom, 1.0F);
        RenderSystem.applyModelViewMatrix();
    }

    public static void endMapTransform() {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** A vanilla button (for adding to a vanilla screen). */
    public static net.minecraft.client.gui.widget.ButtonWidget button(int x, int y, int w, int h, String text, Runnable onPress) {
        return net.minecraft.client.gui.widget.ButtonWidget.builder(dev.materialshare.McCompat.literal(text), b -> onPress.run()).dimensions(x, y, w, h).build();
    }

    /** The matrix stack of a screen's drawing (DrawContext from 1.20 on). */
    public static net.minecraft.client.util.math.MatrixStack pose(net.minecraft.client.gui.DrawContext g) {
        return g.getMatrices();
    }

    /** A chat text that opens the address in the browser when clicked (the game asks first). */
    public static net.minecraft.text.MutableText link(String text, String url) {
        return net.minecraft.text.Text.literal(text).setStyle(net.minecraft.text.Style.EMPTY
                .withColor(net.minecraft.util.Formatting.AQUA).withUnderline(true)
                .withClickEvent(new net.minecraft.text.ClickEvent(net.minecraft.text.ClickEvent.Action.OPEN_URL, url))
                .withHoverEvent(new net.minecraft.text.HoverEvent(net.minecraft.text.HoverEvent.Action.SHOW_TEXT, net.minecraft.text.Text.literal(url))));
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
        return manager.listAllOfType(net.minecraft.recipe.RecipeType.SMELTING).stream().map(net.minecraft.recipe.RecipeEntry::value).toList();
    }

    public static java.util.List<? extends net.minecraft.recipe.Recipe<?>> stonecuttingRecipes(net.minecraft.recipe.RecipeManager manager) {
        return manager.listAllOfType(net.minecraft.recipe.RecipeType.STONECUTTING).stream().map(net.minecraft.recipe.RecipeEntry::value).toList();
    }

    /** What any recipe makes. */
    public static net.minecraft.item.ItemStack anyRecipeOutput(net.minecraft.recipe.Recipe<?> recipe, net.minecraft.client.MinecraftClient client) {
        return recipe.getResult(client.world.getRegistryManager());
    }

    /** Grass, snow layers, flowers and the like: blocks a player places over without thinking (not "extra" blocks). */
    public static boolean isReplaceable(net.minecraft.block.BlockState state) {
        return state.isReplaceable();
    }

    /** Reads a part of the last frame (pixels, top left origin) and saves it as a PNG file. */
    public static void saveFrameRegion(net.minecraft.client.MinecraftClient client, int x, int y, int w, int h, java.nio.file.Path file) throws java.io.IOException {
        try (net.minecraft.client.texture.NativeImage frame = net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(client.getFramebuffer())) {
            int x0 = Math.max(0, Math.min(x, frame.getWidth() - 1));
            int y0 = Math.max(0, Math.min(y, frame.getHeight() - 1));
            int cw = Math.max(1, Math.min(w, frame.getWidth() - x0));
            int ch = Math.max(1, Math.min(h, frame.getHeight() - y0));
            try (net.minecraft.client.texture.NativeImage part = new net.minecraft.client.texture.NativeImage(cw, ch, false)) {
                frame.copyRect(part, x0, y0, 0, 0, cw, ch, false, false);
                part.writeTo(file);
            }
        }
    }

    /** Whether the 3D preview works here (its drawing is written for the GL of Minecraft up to 1.21.4). */
    public static final boolean HAS_3D = true;

    public static void push(net.minecraft.client.gui.DrawContext g) {
        g.getMatrices().push();
    }

    public static void pop(net.minecraft.client.gui.DrawContext g) {
        g.getMatrices().pop();
    }

    public static void translate(net.minecraft.client.gui.DrawContext g, double x, double y, double z) {
        g.getMatrices().translate((float) x, (float) y, (float) z);
    }

    public static void scale(net.minecraft.client.gui.DrawContext g, double x, double y, double z) {
        g.getMatrices().scale((float) x, (float) y, (float) z);
    }

    /** The GUI matrix as a 4x4 JOML matrix (the 3D preview places its picture with it). */
    public static org.joml.Matrix4f guiMatrix(net.minecraft.client.gui.DrawContext g) {
        return g.getMatrices().peek().getPositionMatrix();
    }

    /** The items each ingredient of a recipe can be (empty ingredients left out). */
    public static java.util.List<net.minecraft.item.ItemStack[]> ingredientChoices(net.minecraft.recipe.Recipe<?> recipe) {
        java.util.List<net.minecraft.item.ItemStack[]> out = new java.util.ArrayList<>();
        for (net.minecraft.recipe.Ingredient ingredient : recipe.getIngredients()) {
            if (!ingredient.isEmpty()) {
                out.add(ingredient.getMatchingStacks());
            }
        }
        return out;
    }

    /** Whether the screen shows its recipe book (the missing-items strip makes room for it). */
    public static boolean recipeBookOpen(Object screen) {
        return screen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen inv && inv.getRecipeBookWidget().isOpen();
    }
}
