package dev.materialshare;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

/**
 * The few places where the game's own API differs between Minecraft versions (registries, worlds). This file is for
 * Minecraft 1.21.11 (src/compat/1.21.11); the builds for other versions use the file of the same name under their own
 * directory in src/compat/ (selected with -PmcCompat=<version>, see build.gradle).
 */
public final class McCompat {
    /** The Minecraft version this build is for (shown in messages). */
    public static final String MINECRAFT = "1.21.11";

    /** The Litematica and malilib versions this build was made and tested for: [min, maxExclusive). */
    public static final String[] LITEMATICA_RANGE = {"0.26.0", "0.27.0"};
    public static final String[] MALILIB_RANGE = {"0.27.0", "0.28.0"};

    private McCompat() {
    }

    public static Identifier itemId(Item item) {
        return Registries.ITEM.getId(item);
    }

    public static boolean hasItem(Identifier id) {
        return Registries.ITEM.containsId(id);
    }

    public static Item item(Identifier id) {
        return Registries.ITEM.get(id);
    }

    /** The world with this dimension id (for example "minecraft:overworld"), or null. */
    public static ServerWorld world(MinecraftServer server, String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        return id == null ? null : server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
    }

    public static net.minecraft.text.MutableText literal(String text) {
        return net.minecraft.text.Text.literal(text);
    }

    public static net.minecraft.text.MutableText translatable(String key) {
        return net.minecraft.text.Text.translatable(key);
    }

    public static net.minecraft.text.MutableText translatable(String key, Object... args) {
        return net.minecraft.text.Text.translatable(key, args);
    }

    /** From 1.21.5 on a saved state is read and written with a codec (here: the whole NBT compound, through reader and writer). */
    public static <T extends net.minecraft.world.PersistentState> T persistentState(net.minecraft.world.PersistentStateManager manager,
            java.util.function.Function<net.minecraft.nbt.NbtCompound, T> reader, java.util.function.Supplier<T> factory, String key,
            java.util.function.Function<T, net.minecraft.nbt.NbtCompound> writer) {
        com.mojang.serialization.Codec<T> codec = net.minecraft.nbt.NbtCompound.CODEC.xmap(reader, writer);
        return manager.getOrCreate(new net.minecraft.world.PersistentStateType<>(key, factory, codec, null));
    }

    /** Looks a player up by name at Mojang (through the server's user cache). */
    public static void findProfile(MinecraftServer server, String name,
            java.util.function.Consumer<java.util.Optional<com.mojang.authlib.GameProfile>> then) {
        // from 1.21.9 on the name cache answers at once (and may ask Mojang): off the server thread, like before
        java.util.concurrent.CompletableFuture.supplyAsync(() -> server.getApiServices().nameToIdCache().findByName(name)
                .map(entry -> new com.mojang.authlib.GameProfile(entry.id(), entry.name()))).thenAccept(then);
    }

    /** Passes on the stacks that lie inside a bundle or a shulker box item. */
    public static void forEachInside(net.minecraft.item.ItemStack stack, java.util.function.Consumer<net.minecraft.item.ItemStack> sink) {
        if (stack.getItem() instanceof net.minecraft.item.BundleItem) {
            var contents = stack.get(net.minecraft.component.DataComponentTypes.BUNDLE_CONTENTS);
            if (contents != null) {
                contents.iterate().forEach(sink);
            }
        } else if (net.minecraft.block.Block.getBlockFromItem(stack.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock) {
            var contents = stack.get(net.minecraft.component.DataComponentTypes.CONTAINER);
            if (contents != null) {
                contents.iterateNonEmpty().forEach(sink);
            }
        }
    }

    /** The name of an item id as the server knows it (English on a dedicated server); the id when there is no such item. */
    public static String itemName(String id) {
        net.minecraft.util.Identifier key = net.minecraft.util.Identifier.tryParse(id);
        if (key == null || !net.minecraft.registry.Registries.ITEM.containsId(key)) {
            return id;
        }
        return net.minecraft.registry.Registries.ITEM.get(key).getName().getString();
    }

    /** Whether the player is an operator of the server (they need not be online). */
    public static boolean isOperator(net.minecraft.server.MinecraftServer server, java.util.UUID id, String name) {
        return server.getPlayerManager().isOperator(new net.minecraft.server.PlayerConfigEntry(id, name == null || name.isEmpty() ? "?" : name));
    }

    /** Whether two stacks are the same item with the same data (so one can go onto the other). */
    public static boolean canStack(net.minecraft.item.ItemStack a, net.minecraft.item.ItemStack b) {
        return net.minecraft.item.ItemStack.areItemsAndComponentsEqual(a, b);
    }

    /** The block a chest is known by: the half with the smaller coordinates of a double chest, else the block itself. */
    public static net.minecraft.util.math.BlockPos chestPos(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos) {
        net.minecraft.block.BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof net.minecraft.block.ChestBlock && state.contains(net.minecraft.block.ChestBlock.CHEST_TYPE)
                && state.get(net.minecraft.block.ChestBlock.CHEST_TYPE) != net.minecraft.block.enums.ChestType.SINGLE) {
            net.minecraft.util.math.BlockPos other = pos.offset(net.minecraft.block.ChestBlock.getFacing(state));
            return other.asLong() < pos.asLong() ? other : pos;
        }
        return pos;
    }
}
