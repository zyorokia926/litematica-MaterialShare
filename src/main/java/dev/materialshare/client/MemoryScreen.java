package dev.materialshare.client;

import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

/** The containers you opened and what they held (newest first), searchable by item; each can be forgotten. */
class MemoryScreen extends SearchListScreen<ContainerMemory.Box> {
    private final int shownVersion = ContainerMemory.version();

    MemoryScreen(Screen parent, int page, String query) {
        super(Lang.t("memory.title"), parent, page, query);
    }

    @Override
    List<ContainerMemory.Box> candidates() {
        return ContainerMemory.all();
    }

    @Override
    String nameOf(ContainerMemory.Box b) {
        var player = MinecraftClient.getInstance().player;
        String where = b.x() + " " + b.y() + " " + b.z();
        String dim = b.dim().replace("minecraft:", "");
        if (player != null && MinecraftClient.getInstance().world != null
                && MinecraftClient.getInstance().world.getRegistryKey().getValue().toString().equals(b.dim())) {
            int d = (int) Math.round(Math.sqrt(player.squaredDistanceTo(b.x() + 0.5, b.y() + 0.5, b.z() + 0.5)));
            return Lang.t("memory.name", where, d);
        }
        return Lang.t("memory.name.far", where, dim);
    }

    @Override
    String detailOf(ContainerMemory.Box b) {
        StringBuilder s = new StringBuilder();
        int shown = 0;
        for (Map.Entry<String, Integer> e : b.items().entrySet()) {
            if (shown == 6) {
                s.append(" §7").append(Lang.t("memory.more", b.items().size() - shown));
                break;
            }
            if (shown > 0) {
                s.append("§7, §r");
            }
            s.append(UiText.escapeFormat(UiText.itemName(e.getKey()))).append(" §e×").append(e.getValue()).append("§r");
            shown++;
        }
        long minutes = Math.max(0, (System.currentTimeMillis() - b.time()) / 60000);
        return s + "  §8" + (minutes < 60 ? Lang.t("memory.ago.min", minutes)
                : minutes < 60 * 48 ? Lang.t("memory.ago.hour", minutes / 60) : Lang.t("memory.ago.day", minutes / 1440));
    }

    /** The search also finds a container by the names of what it held. */
    @Override
    String searchTextOf(ContainerMemory.Box b) {
        StringBuilder s = new StringBuilder(nameOf(b));
        b.items().keySet().forEach(id -> s.append(' ').append(UiText.itemName(id)).append(' ').append(id));
        return s.toString();
    }

    @Override
    List<Act<ContainerMemory.Box>> actionsFor(ContainerMemory.Box b) {
        return List.of(new Act<>(Lang.t("memory.forget"), Lang.t("memory.forget.tip"), ContainerMemory::forget));
    }

    @Override
    List<Head> headerButtons() {
        return List.of(new Head(Lang.t("memory.forget.all"), Lang.t("memory.forget.all.tip"), ContainerMemory::forgetAll));
    }

    @Override
    String helpText() {
        return Lang.t("memory.help");
    }

    @Override
    String emptyText() {
        return Lang.t("memory.empty");
    }

    @Override
    SearchListScreen<ContainerMemory.Box> reopen(int page, String query) {
        return new MemoryScreen(getParent(), page, query);
    }

    @Override
    public void tick() {
        super.tick();
        if (shownVersion != ContainerMemory.version()) {
            openGui(reopen(page, query));
        }
    }
}
