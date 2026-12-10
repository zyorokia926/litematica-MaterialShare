package dev.materialshare.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.materialshare.client.config.Configs;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

/**
 * Remembers what every container you open holds (chests, barrels, shulker boxes, hoppers, dispensers), per server or
 * world, in a file of your own (materialshare/containers). A hotkey lights up the remembered containers near you that
 * hold items the selected project still misses; a screen lists them, searchable, and forgets them.
 */
public final class ContainerMemory {
    /** One remembered container: where it is, what it held (item to count, box contents included) and when. */
    public record Box(String dim, int x, int y, int z, Map<String, Integer> items, long time) {
        String key() {
            return dim + "|" + x + "|" + y + "|" + z;
        }
    }

    private static final int MAX_BOXES = 4000;
    private static final int RANGE = 96;
    private static final Gson GSON = new GsonBuilder().create();

    private static String world;
    private static final Map<String, Box> BOXES = new LinkedHashMap<>();
    private static boolean dirty;
    private static int ticks;
    private static int version;
    /** The container of the screen that is open now (its position), or null. */
    private static BlockPos openPos;
    private static String openDim;
    private static HandledScreen<?> openScreen;
    /** The containers lit up by the hotkey, or empty. */
    private static List<Box> lit = List.of();
    private static int litTicks;

    private ContainerMemory() {
    }

    public static int version() {
        return version;
    }

    /** Where the player looks when a screen opens: the container it belongs to. */
    static BlockPos lookedAt(MinecraftClient client) {
        HitResult hit = client.crosshairTarget;
        if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK && client.world != null) {
            return dev.materialshare.McCompat.chestPos(client.world, b.getBlockPos());
        }
        return null;
    }

    static boolean isContainerScreen(Screen screen) {
        return screen instanceof net.minecraft.client.gui.screen.ingame.GenericContainerScreen
                || screen instanceof net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen
                || screen instanceof net.minecraft.client.gui.screen.ingame.HopperScreen
                || screen instanceof net.minecraft.client.gui.screen.ingame.Generic3x3ContainerScreen;
    }

    static void onScreenInit(MinecraftClient client, Screen screen) {
        if (!isContainerScreen(screen) || client.world == null) {
            return;
        }
        BlockPos pos = lookedAt(client);
        if (pos == null || openScreen == screen) {
            return;
        }
        openScreen = (HandledScreen<?>) screen;
        openPos = pos.toImmutable(); // the hit result may hand out a mutable position
        openDim = client.world.getRegistryKey().getValue().toString();
    }

    /** The open container's position (for the chest buttons), or null. */
    static BlockPos openPos(Screen screen) {
        return screen == openScreen ? openPos : null;
    }

    public static void tick(MinecraftClient client) {
        ticks++;
        if (client.world == null || client.player == null) {
            if (world != null) {
                save();
                world = null;
                BOXES.clear();
                lit = List.of();
            }
            return;
        }
        String here = dev.materialshare.McClientCompat.serverHost(client);
        if (!here.equals(world)) {
            save();
            world = here;
            load();
        }
        if (openScreen != null) {
            if (client.currentScreen != openScreen) {
                openScreen = null;
            } else if (ticks % 10 == 0 && Configs.Generic.REMEMBER_CONTAINERS.getBooleanValue()) {
                remember(client);
            }
        }
        if (dirty && ticks % 200 == 0) {
            save();
        }
        if (!lit.isEmpty() && --litTicks <= 0) {
            lit = List.of();
        }
    }

    private static void remember(MinecraftClient client) {
        Map<String, Integer> items = new LinkedHashMap<>();
        for (Slot slot : openScreen.getScreenHandler().slots) {
            if (slot.inventory == client.player.getInventory()) {
                continue;
            }
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) {
                continue;
            }
            items.merge(Inventory.idOf(stack), stack.getCount(), Integer::sum);
            dev.materialshare.McCompat.forEachInside(stack, inner -> items.merge(Inventory.idOf(inner), inner.getCount(), Integer::sum));
        }
        Box box = new Box(openDim, openPos.getX(), openPos.getY(), openPos.getZ(), items, System.currentTimeMillis());
        Box before = BOXES.get(box.key());
        if (before != null && before.items().equals(items)) {
            return;
        }
        BOXES.remove(box.key());
        if (items.isEmpty()) {
            if (before != null) {
                dirty = true;
                version++;
            }
            return;
        }
        BOXES.put(box.key(), box);
        while (BOXES.size() > MAX_BOXES) {
            BOXES.remove(BOXES.keySet().iterator().next());
        }
        dirty = true;
        version++;
    }

    static List<Box> all() {
        List<Box> list = new ArrayList<>(BOXES.values());
        java.util.Collections.reverse(list); // the newest first
        return list;
    }

    static void forget(Box box) {
        if (BOXES.remove(box.key()) != null) {
            dirty = true;
            version++;
            lit = lit.stream().filter(b -> !b.key().equals(box.key())).toList();
        }
    }

    static void forgetAll() {
        if (!BOXES.isEmpty()) {
            BOXES.clear();
            lit = List.of();
            dirty = true;
            version++;
        }
    }

    /** The hotkey: lights up, for a minute, the remembered containers near you that hold what the project misses. */
    public static void findMissing() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }
        if (!lit.isEmpty()) {
            lit = List.of();
            client.player.sendMessage(dev.materialshare.McCompat.literal(Lang.t("memory.find.off")), true);
            return;
        }
        Map<String, Integer> wish = Pickup.wish();
        if (wish.isEmpty()) {
            client.player.sendMessage(dev.materialshare.McCompat.literal(Lang.t("memory.find.nothing")), true);
            return;
        }
        String dim = client.world.getRegistryKey().getValue().toString();
        List<Box> found = new ArrayList<>();
        double best = Double.MAX_VALUE;
        for (Box b : BOXES.values()) {
            if (!b.dim().equals(dim)) {
                continue;
            }
            double d = Math.sqrt(client.player.squaredDistanceTo(b.x() + 0.5, b.y() + 0.5, b.z() + 0.5));
            if (d > RANGE || b.items().keySet().stream().noneMatch(wish::containsKey)) {
                continue;
            }
            found.add(b);
            best = Math.min(best, d);
        }
        lit = found;
        litTicks = 20 * 60;
        client.player.sendMessage(dev.materialshare.McCompat.literal(found.isEmpty() ? Lang.t("memory.find.none", RANGE)
                : Lang.t("memory.find.some", found.size(), (int) Math.round(best))), true);
    }

    /** The lit containers in this dimension (drawn by {@link StorageRender}). */
    static List<BlockPos> shown(String dimension) {
        List<BlockPos> out = new ArrayList<>();
        for (Box b : lit) {
            if (b.dim().equals(dimension)) {
                out.add(new BlockPos(b.x(), b.y(), b.z()));
            }
        }
        return out;
    }

    private static Path file() {
        String safe = (world == null ? "world" : world).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("materialshare").resolve("containers").resolve(safe + ".json");
    }

    private static void load() {
        BOXES.clear();
        lit = List.of();
        version++;
        Path f = file();
        if (!Files.isRegularFile(f)) {
            return;
        }
        try {
            List<Box> list = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), new TypeToken<List<Box>>() { }.getType());
            if (list != null) {
                for (Box b : list) {
                    if (b != null && b.dim() != null && b.items() != null) {
                        BOXES.put(b.key(), b);
                    }
                }
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("MaterialShare").warn("Could not read the remembered containers {}: {}", f, e.toString());
        }
    }

    static void save() {
        if (!dirty || world == null) {
            return;
        }
        dirty = false;
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(new ArrayList<>(BOXES.values())), StandardCharsets.UTF_8);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("MaterialShare").warn("Could not save the remembered containers: {}", e.toString());
        }
    }
}
