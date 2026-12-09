package dev.materialshare.client;

import dev.materialshare.client.config.Configs;
import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;

/**
 * "You carry enough": when your inventory holds at least what is left of an item of the selected project (one you
 * collect, or one nobody collects), you are told once (until the numbers change), with how to record it.
 */
public final class Nudge {
    private static final int EVERY_TICKS = 60;
    private static final Set<String> TOLD = new HashSet<>();
    private static int ticks;

    private Nudge() {
    }

    public static void tick(MinecraftClient client) {
        if (++ticks % EVERY_TICKS != 0 || client.player == null || client.currentScreen != null
                || !Configs.Generic.NUDGE_CARRIED.getBooleanValue()) {
            return;
        }
        Project p = ClientProjectCache.selected().orElse(null);
        UUID self = RowOverlay.selfId();
        if (p == null || self == null) {
            return;
        }
        Map<String, Integer> carried = Inventory.counts(client.player);
        for (Map.Entry<String, Entry> item : p.items().entrySet()) {
            Entry e = item.getValue();
            int left = e.required() - e.collectedTotal();
            int have = carried.getOrDefault(item.getKey(), 0);
            boolean mine = e.claims().containsKey(self);
            if (left <= 0 || have < left || !(mine || e.claims().isEmpty())) {
                continue;
            }
            String key = p.name() + "|" + item.getKey() + "|" + left;
            if (!TOLD.add(key)) {
                continue;
            }
            String name = UiText.itemName(item.getKey());
            String text = mine ? Lang.t("nudge.mine", name, have, left) : Lang.t("nudge.free", name, have, left);
            client.player.sendMessage(dev.materialshare.McCompat.literal("§a[MaterialShare] §f" + text), false);
            fi.dy.masa.malilib.util.InfoUtils.showGuiOrInGameMessage(fi.dy.masa.malilib.gui.Message.MessageType.SUCCESS, text);
            return; // one at a time
        }
    }

    static void clear() {
        TOLD.clear();
    }
}
