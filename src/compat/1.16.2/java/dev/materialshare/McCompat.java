package dev.materialshare;

import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryKey;

/** The Minecraft 1.16.2 version of McCompat (see src/main/java/dev/materialshare/McCompat.java). */
public final class McCompat {
    /** The Minecraft version this build is for (shown in messages). */
    public static final String MINECRAFT = "1.16.2";

    /** The Litematica and malilib versions this build was made and tested for: [min, maxExclusive). */
    public static final String[] LITEMATICA_RANGE = {"0.0.0", "0.1.0"};
    public static final String[] MALILIB_RANGE = {"0.10.0", "0.11.0"};

    private McCompat() {
    }

    public static Identifier itemId(Item item) {
        return Registry.ITEM.getId(item);
    }

    public static boolean hasItem(Identifier id) {
        return Registry.ITEM.getOrEmpty(id).isPresent(); // containsId is client-only on 1.16 (missing on the server)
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

    /** 1.16 makes the state empty and then lets it read itself (fromTag); the state class gets that method from ports/build.py. */
    public static <T extends net.minecraft.world.PersistentState> T persistentState(net.minecraft.world.PersistentStateManager manager,
            java.util.function.Function<net.minecraft.nbt.NbtCompound, T> reader, java.util.function.Supplier<T> factory, String key) {
        return manager.getOrCreate(factory, key);
    }

    /** Looks a player up by name at Mojang (through the server's user cache). */
    public static void findProfile(MinecraftServer server, String name,
            java.util.function.Consumer<java.util.Optional<com.mojang.authlib.GameProfile>> then) {
        // 1.16 has no asynchronous lookup yet: ask on another thread (the lookup may go to Mojang)
        java.util.concurrent.CompletableFuture.runAsync(() -> then.accept(java.util.Optional.ofNullable(server.getUserCache().findByName(name))));
    }

    /** Passes on the stacks that lie inside a bundle or a shulker box item. */
    public static void forEachInside(net.minecraft.item.ItemStack stack, java.util.function.Consumer<net.minecraft.item.ItemStack> sink) {
        // 1.16 has no bundle
        net.minecraft.nbt.NbtCompound tag = net.minecraft.block.Block.getBlockFromItem(stack.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock
                ? stack.getSubTag("BlockEntityTag") : null;
        if (tag == null) {
            return;
        }
        for (net.minecraft.nbt.NbtElement e : tag.getList("Items", 10 /* compound */)) {
            sink.accept(net.minecraft.item.ItemStack.fromNbt((net.minecraft.nbt.NbtCompound) e));
        }
    }

    /** The name of an item id as the server knows it (English on a dedicated server); the id when there is no such item. */
    public static String itemName(String id) {
        net.minecraft.util.Identifier key = net.minecraft.util.Identifier.tryParse(id);
        if (key == null || !net.minecraft.util.registry.Registry.ITEM.getOrEmpty(key).isPresent()) {
            return id;
        }
        net.minecraft.item.Item item = net.minecraft.util.registry.Registry.ITEM.get(key);
        return item.getName(new net.minecraft.item.ItemStack(item)).getString(); // getName() is client-only on 1.16
    }

    /** Whether the player is an operator of the server (they need not be online). */
    public static boolean isOperator(net.minecraft.server.MinecraftServer server, java.util.UUID id, String name) {
        return server.getPlayerManager().isOperator(new com.mojang.authlib.GameProfile(id, name == null || name.isEmpty() ? "?" : name));
    }

    /** Whether two stacks are the same item with the same data (so one can go onto the other). */
    public static boolean canStack(net.minecraft.item.ItemStack a, net.minecraft.item.ItemStack b) {
        return a.getItem() == b.getItem() && net.minecraft.item.ItemStack.areTagsEqual(a, b);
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

    /** 1.16: fromTag fills a state that exists already; this copies the fields of the state fromNbt read into it. */
    public static void copyState(net.minecraft.world.PersistentState from, net.minecraft.world.PersistentState to) {
        for (Class<?> c = to.getClass(); c != net.minecraft.world.PersistentState.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    f.set(to, f.get(from));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("could not read " + f, e);
                }
            }
        }
    }
}
