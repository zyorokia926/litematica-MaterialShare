package dev.materialshare.server;

import dev.materialshare.common.ProjectChat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/**
 * What the later additions keep, in a file of their own (litematica_materialshare_extras): when each player was last on
 * the server (for the summary when they come back), the Discord board messages, the project chats, and the idle days
 * and deadlines of assignments.
 */
public final class Extras extends PersistentState {
    final Map<UUID, Long> lastSeen = new LinkedHashMap<>();
    final Map<String, String> discordIds = new LinkedHashMap<>();
    final Set<String> announced = new LinkedHashSet<>();
    final ProjectChat chat = new ProjectChat();
    /** project to idle days after which assignments with nothing collected are dropped (0 = never; absent = server's). */
    final Map<String, Integer> idleDays = new LinkedHashMap<>();
    /** project to ("item|player" to deadline in ms). */
    final Map<String, Map<String, Long>> deadlines = new LinkedHashMap<>();

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList seen = new NbtList();
        lastSeen.forEach((who, t) -> {
            NbtCompound c = new NbtCompound();
            c.putUuid("p", who);
            c.putLong("t", t);
            seen.add(c);
        });
        nbt.put("seen", seen);
        NbtList ids = new NbtList();
        discordIds.forEach((project, id) -> {
            NbtCompound c = new NbtCompound();
            c.putString("project", project);
            c.putString("id", id);
            ids.add(c);
        });
        nbt.put("discord", ids);
        NbtList done = new NbtList();
        announced.forEach(name -> done.add(net.minecraft.nbt.NbtString.of(name)));
        nbt.put("announced", done);
        NbtList chats = new NbtList();
        chat.all().forEach((project, list) -> list.forEach(m -> {
            NbtCompound c = new NbtCompound();
            c.putString("project", project);
            c.putLong("t", m.time());
            c.putUuid("p", m.author());
            c.putString("text", m.text());
            chats.add(c);
        }));
        nbt.put("chat", chats);
        NbtList idle = new NbtList();
        idleDays.forEach((project, days) -> {
            NbtCompound c = new NbtCompound();
            c.putString("project", project);
            c.putInt("days", days);
            idle.add(c);
        });
        nbt.put("idle", idle);
        NbtList dl = new NbtList();
        deadlines.forEach((project, map) -> map.forEach((key, t) -> {
            NbtCompound c = new NbtCompound();
            c.putString("project", project);
            c.putString("key", key);
            c.putLong("t", t);
            dl.add(c);
        }));
        nbt.put("deadlines", dl);
        return nbt;
    }

    static Extras fromNbt(NbtCompound nbt) {
        Extras out = new Extras();
        try {
            for (NbtElement e : nbt.getList("seen", NbtElement.COMPOUND_TYPE)) {
                NbtCompound c = (NbtCompound) e;
                out.lastSeen.put(c.getUuid("p"), c.getLong("t"));
            }
            for (NbtElement e : nbt.getList("discord", NbtElement.COMPOUND_TYPE)) {
                NbtCompound c = (NbtCompound) e;
                out.discordIds.put(c.getString("project"), c.getString("id"));
            }
            for (NbtElement e : nbt.getList("announced", NbtElement.STRING_TYPE)) {
                out.announced.add(e.asString());
            }
            for (NbtElement e : nbt.getList("chat", NbtElement.COMPOUND_TYPE)) {
                NbtCompound c = (NbtCompound) e;
                out.chat.add(c.getString("project"), new ProjectChat.Message(c.getLong("t"), c.getUuid("p"), c.getString("text")));
            }
            for (NbtElement e : nbt.getList("idle", NbtElement.COMPOUND_TYPE)) {
                NbtCompound c = (NbtCompound) e;
                out.idleDays.put(c.getString("project"), c.getInt("days"));
            }
            for (NbtElement e : nbt.getList("deadlines", NbtElement.COMPOUND_TYPE)) {
                NbtCompound c = (NbtCompound) e;
                out.deadlines.computeIfAbsent(c.getString("project"), k -> new LinkedHashMap<>()).put(c.getString("key"), c.getLong("t"));
            }
        } catch (RuntimeException e) {
            System.err.println("[Litematica MaterialShare] Skipped broken extra data: " + e);
        }
        return out;
    }

    public static Extras get(MinecraftServer server) {
        return dev.materialshare.McCompat.persistentState(server.getOverworld().getPersistentStateManager(),
                Extras::fromNbt, Extras::new, "litematica_materialshare_extras");
    }
}
