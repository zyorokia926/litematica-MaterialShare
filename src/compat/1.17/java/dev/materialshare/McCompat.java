package dev.materialshare;

import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryKey;

/** The Minecraft 1.17 version of McCompat (see src/main/java/dev/materialshare/McCompat.java). */
public final class McCompat {
    /** The Minecraft version this build is for (shown in messages). */
    public static final String MINECRAFT = "1.17";

    /** The Litematica and malilib versions this build was made and tested for: [min, maxExclusive). */
    public static final String[] LITEMATICA_RANGE = {"0.0.0", "0.1.0"};
    public static final String[] MALILIB_RANGE = {"0.10.0", "0.11.0"};

    private McCompat() {
    }

    public static Identifier itemId(Item item) {
        return Registry.ITEM.getId(item);
    }

    public static boolean hasItem(Identifier id) {
        return Registry.ITEM.containsId(id);
    }

    public static Item item(Identifier id) {
        return Registry.ITEM.get(id);
    }

    public static ServerWorld world(MinecraftServer server, String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        return id == null ? null : server.getWorld(RegistryKey.of(Registry.WORLD_KEY, id));
    }

    public static net.minecraft.text.MutableText literal(String text) {
        return new net.minecraft.text.LiteralText(text);
    }

    public static net.minecraft.text.MutableText translatable(String key) {
        return new net.minecraft.text.TranslatableText(key);
    }

    public static net.minecraft.text.MutableText translatable(String key, Object... args) {
        return new net.minecraft.text.TranslatableText(key, args);
    }

    public static <T extends net.minecraft.world.PersistentState> T persistentState(net.minecraft.world.PersistentStateManager manager,
            java.util.function.Function<net.minecraft.nbt.NbtCompound, T> reader, java.util.function.Supplier<T> factory, String key) {
        return manager.getOrCreate(reader, factory, key);
    }

    /** Looks a player up by name at Mojang (through the server's user cache). */
    public static void findProfile(MinecraftServer server, String name,
            java.util.function.Consumer<java.util.Optional<com.mojang.authlib.GameProfile>> then) {
        // 1.17 has no asynchronous lookup yet: ask on another thread (the lookup may go to Mojang)
        java.util.concurrent.CompletableFuture.runAsync(() -> then.accept(java.util.Optional.ofNullable(server.getUserCache().findByName(name))));
    }

    /** Passes on the stacks that lie inside a bundle or a shulker box item. */
    public static void forEachInside(net.minecraft.item.ItemStack stack, java.util.function.Consumer<net.minecraft.item.ItemStack> sink) {
        net.minecraft.nbt.NbtCompound tag = stack.getItem() instanceof net.minecraft.item.BundleItem ? stack.getTag()
                : net.minecraft.block.Block.getBlockFromItem(stack.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock
                        ? stack.getSubTag("BlockEntityTag") : null;
        if (tag == null) {
            return;
        }
        for (net.minecraft.nbt.NbtElement e : tag.getList("Items", net.minecraft.nbt.NbtElement.COMPOUND_TYPE)) {
            sink.accept(net.minecraft.item.ItemStack.fromNbt((net.minecraft.nbt.NbtCompound) e));
        }
    }

    /** The name of an item id as the server knows it (English on a dedicated server); the id when there is no such item. */
    public static String itemName(String id) {
        net.minecraft.util.Identifier key = net.minecraft.util.Identifier.tryParse(id);
        if (key == null || !net.minecraft.util.registry.Registry.ITEM.containsId(key)) {
            return id;
        }
        return net.minecraft.util.registry.Registry.ITEM.get(key).getName().getString();
    }

    /** Whether the player is an operator of the server (they need not be online). */
    public static boolean isOperator(net.minecraft.server.MinecraftServer server, java.util.UUID id, String name) {
        return server.getPlayerManager().isOperator(new com.mojang.authlib.GameProfile(id, name == null || name.isEmpty() ? "?" : name));
    }

    /** Whether two stacks are the same item with the same data (so one can go onto the other). */
    public static boolean canStack(net.minecraft.item.ItemStack a, net.minecraft.item.ItemStack b) {
        return net.minecraft.item.ItemStack.canCombine(a, b);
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
