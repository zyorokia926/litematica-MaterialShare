package dev.materialshare.client;

import dev.materialshare.common.Project;
import dev.materialshare.common.Storage;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.BlockPos;

/**
 * What a storage chest is meant for ("this chest is for stone"): an open chest in a storage box gets buttons to set
 * that from what lies in it now (or the item in your hand when it is empty), to forget it, and to put all those items
 * from your inventory in at once. While the chest is open, the slots of your inventory that hold its items are marked
 * green, the chest's own slots of other items red.
 */
public final class ChestPlan {
    private ChestPlan() {
    }

    /** The key of the open storage chest of the selected project, or null. */
    private static String keyOf(MinecraftClient client, Screen screen) {
        BlockPos pos = ContainerMemory.openPos(screen);
        if (pos == null || client.world == null || !Pickup.inStorage(client)) {
            return null;
        }
        return Storage.chestKey(client.world.getRegistryKey().getValue().toString(), pos.getX(), pos.getY(), pos.getZ());
    }

    static List<String> itemsOf(String project, String key) {
        return ClientProjectCache.storage(project).chestItems().getOrDefault(key, List.of());
    }

    static void onScreenInit(MinecraftClient client, Screen screen, int width, int height) {
        int rows;
        if (screen instanceof net.minecraft.client.gui.screen.ingame.GenericContainerScreen g) {
            rows = g.getScreenHandler().getRows();
        } else if (screen instanceof net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen) {
            rows = 3;
        } else {
            return;
        }
        String key = keyOf(client, screen);
        Project p = ClientProjectCache.selected().orElse(null);
        if (key == null || p == null) {
            return;
        }
        String project = p.name();
        int guiHeight = 114 + rows * 18;
        int y = Math.max(2, (height - guiHeight) / 2 - 22);
        int x = width / 2 + 2;
        var buttons = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen);
        boolean set = !itemsOf(project, key).isEmpty();
        String plan = set ? Lang.t("chest.forget") : Lang.t("chest.set");
        int w = Math.min(86, client.textRenderer.getWidth(plan) + 12);
        buttons.add(dev.materialshare.McClientCompat.button(x, y, w, 20, UiText.fit(plan, w - 8), () -> {
            if (!itemsOf(project, key).isEmpty()) {
                ClientNet.sendChestItems(project, key, List.of());
                return;
            }
            List<String> items = contents(client, screen);
            if (items.isEmpty() && client.player != null && !client.player.getMainHandStack().isEmpty()) {
                items.add(Inventory.idOf(client.player.getMainHandStack()));
            }
            if (items.isEmpty()) {
                client.player.sendMessage(dev.materialshare.McCompat.literal(Lang.t("chest.set.empty")), true);
                return;
            }
            ClientNet.sendChestItems(project, key, items);
            client.player.sendMessage(dev.materialshare.McCompat.literal(Lang.t("chest.set.done", items.size())), true);
        }));
        if (set) {
            String put = Lang.t("chest.deposit");
            buttons.add(dev.materialshare.McClientCompat.button(x + w + 2, y, Math.min(86, client.textRenderer.getWidth(put) + 12), 20, put,
                    () -> ClientNet.sendDeposit(project)));
        }
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, matrices, mx, my, delta) -> mark(client, s, matrices, project, key, rows));
    }

    /** The different items that lie in the open chest now (box contents not counted). */
    private static List<String> contents(MinecraftClient client, Screen screen) {
        Set<String> ids = new LinkedHashSet<>();
        if (screen instanceof HandledScreen<?> h && client.player != null) {
            for (Slot slot : h.getScreenHandler().slots) {
                if (slot.inventory != client.player.getInventory() && !slot.getStack().isEmpty()) {
                    ids.add(Inventory.idOf(slot.getStack()));
                }
            }
        }
        return new ArrayList<>(ids).subList(0, Math.min(ids.size(), Storage.MAX_CHEST_ITEMS));
    }

    private static void mark(MinecraftClient client, Screen screen, MatrixStack matrices, String project, String key, int rows) {
        List<String> items = itemsOf(project, key);
        if (items.isEmpty() || !(screen instanceof HandledScreen<?> h) || client.player == null) {
            return;
        }
        int left = (screen.width - 176) / 2;
        int top = (screen.height - (114 + rows * 18)) / 2;
        for (Slot slot : h.getScreenHandler().slots) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) {
                continue;
            }
            boolean mine = slot.inventory == client.player.getInventory();
            boolean belongs = items.contains(Inventory.idOf(stack));
            int color = mine ? (belongs ? 0x6030E060 : 0) : (belongs ? 0 : 0x50FF4040);
            if (color != 0) {
                dev.materialshare.McClientCompat.fill(matrices, left + slot.x, top + slot.y, left + slot.x + 16, top + slot.y + 16, color);
            }
        }
        String names = items.stream().limit(4).map(UiText::itemName).reduce((a, b) -> a + ", " + b).orElse("")
                + (items.size() > 4 ? " …" : "");
        String text = Lang.t("chest.for", names);
        dev.materialshare.McClientCompat.text(client.textRenderer, matrices, UiText.fit(text, 300), left, top + 114 + rows * 18 + 4, 0xFF80FF90);
    }
}
