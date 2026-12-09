package dev.materialshare.server;

import dev.materialshare.common.Assignments;
import dev.materialshare.common.History;
import dev.materialshare.common.Packets;
import dev.materialshare.common.PlayerNames;
import dev.materialshare.common.ProtocolCheck;
import dev.materialshare.common.Project;
import dev.materialshare.common.ProjectRegistry;
import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ServerNet {
    private ServerNet() {
    }

    /** Tells the player (above the hotbar) why nothing happened. */
    private static void tell(ServerPlayerEntity player, String key) {
        player.sendMessage(dev.materialshare.McCompat.translatable(key), true);
    }

    public static void register() {
        dev.materialshare.McNet.init();
        ServerConfig.load();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server -> ServerConfig.load());
        registerLoginCheck();
        registerPlayerSources();
        StorageTracker.register();
        EnderTracker.register();
        WebServer.register();
        registerStorage();
        registerTasks();
        registerTrades();
        registerPlaced();
        registerTimeline();
        registerExtras();

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Extras extras = Extras.get(server);
            extras.lastSeen.put(handler.getPlayer().getUuid(), System.currentTimeMillis());
            extras.markDirty();
            LAST_CHAT.remove(handler.getPlayer().getUuid());
            WATCHERS.remove(handler.getPlayer().getUuid());
            LAST_TRADE.remove(handler.getPlayer().getUuid());
            LAST_TIMELINE.remove(handler.getPlayer().getUuid());
            PENDING_SYNC.remove(handler.getPlayer());
            LAST_LOOKUP.remove(handler.getPlayer().getUuid());
            LAST_PLAYERS_REQUEST.remove(handler.getPlayer().getUuid());
            LAST_FEED.remove(handler.getPlayer().getUuid());
            LAST_FIND.remove(handler.getPlayer().getUuid());
            LAST_WEB.remove(handler.getPlayer().getUuid());
            PENDING_TASKS.remove(handler.getPlayer().getUuid());
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            MaterialShareState state = MaterialShareState.get(server);
            ServerPlayerEntity player = handler.getPlayer();
            PlayerNames.forcePut(state.names(), player.getUuid(), player.getName().getString());
            state.markDirty();
            sendSnapshot(player, state);
            sendTrash(player, state);
            // the joining player may not be in the player list yet, so send to them directly as well
            sendNames(player, state);
            broadcastNames(server, state);
            if (!dev.materialshare.McNet.canSend(player, Packets.SNAPSHOT)) {
                PENDING_SYNC.add(player);
            }
            sendWelcome(server, player);
            sendEtaAndRules(server, player);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!PENDING_SYNC.isEmpty() && server.getTicks() % 5 == 0) {
                syncPending(server);
            }
        });

        dev.materialshare.McNet.receive(Packets.CREATE, (server, player, handler, buf, responseSender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int n = Math.min(buf.readVarInt(), Project.MAX_ITEMS);
            Map<String, Integer> required = new HashMap<>();
            for (int i = 0; i < n; i++) {
                required.put(buf.readString(Packets.MAX_STRING), buf.readVarInt());
            }
            server.execute(() -> {
                if (!ProjectRegistry.isValidName(name)) {
                    sendCreateFailed(player, name, Packets.FAIL_BAD_NAME);
                    return;
                }
                MaterialShareState state = MaterialShareState.get(server);
                if (!state.registry().canCreate(name, ServerConfig.get().maxProjects())) {
                    sendCreateFailed(player, name, Packets.FAIL_TOO_MANY);
                    return;
                }
                boolean isNew = state.registry().get(name).isEmpty();
                Project project = state.registry().getOrCreate(name);
                project.merge(required);
                if (isNew) {
                    record(project, player.getUuid(), History.Kind.CREATED, "", null, project.items().size());
                }
                state.markDirty();
                broadcastProject(server, project);
            });
        });

        dev.materialshare.McNet.receive(Packets.DELETE, (server, player, handler, buf, responseSender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                ProjectRegistry.TrashResult result = state.registry().moveToTrash(name, player.getUuid(),
                        System.currentTimeMillis());
                if (result == ProjectRegistry.TrashResult.OK) {
                    state.markDirty();
                    broadcast(server, Packets.PROJECT_DELETED, out -> out.writeString(name, Packets.MAX_STRING));
                    broadcastTrash(server, state);
                } else {
                    sendTrashFailed(player, name, failReason(result));
                }
            });
        });

        dev.materialshare.McNet.receive(Packets.TRASH_RESTORE, (server, player, handler, buf, responseSender) -> {
            long id = buf.readLong();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                String name = state.registry().trashed().stream().filter(t -> t.id() == id)
                        .map(t -> t.project().name()).findFirst().orElse("");
                ProjectRegistry.TrashResult result = state.registry().restore(id);
                if (result == ProjectRegistry.TrashResult.OK) {
                    state.registry().get(name).ifPresent(project -> {
                        record(project, player.getUuid(), History.Kind.RESTORED, "", null, 0);
                        broadcastProject(server, project);
                    });
                    state.markDirty();
                    broadcastTrash(server, state);
                } else {
                    sendTrashFailed(player, name, failReason(result));
                }
            });
        });

        dev.materialshare.McNet.receive(Packets.TRASH_PURGE, (server, player, handler, buf, responseSender) -> {
            long id = buf.readLong();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                if (state.registry().purge(id)) {
                    state.markDirty();
                    broadcastTrash(server, state);
                }
            });
        });

        dev.materialshare.McNet.receive(Packets.SET_ITEM_INFO, (server, player, handler, buf, responseSender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            boolean priority = buf.readBoolean();
            String substitute = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    dev.materialshare.common.Entry entry = project.items().get(itemId);
                    String cleanSubstitute = dev.materialshare.common.Entry.cleanText(substitute);
                    if (entry != null && (entry.priority() != priority
                            || !entry.substitute().equals(cleanSubstitute))) {
                        entry.setPriority(priority);
                        entry.setSubstitute(cleanSubstitute);
                        record(project, player.getUuid(), History.Kind.ITEM_INFO, itemId, null, priority ? 1 : 0);
                        state.markDirty();
                        broadcast(server, Packets.ITEM_CHANGED,
                                out -> Packets.writeItem(out, project.name(), itemId, entry));
                    }
                });
            });
        });

        registerShares();

        dev.materialshare.McNet.receive(Packets.SET_ARCHIVED, (server, player, handler, buf, responseSender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            boolean archived = buf.readBoolean();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    if (project.archived() != archived) {
                        project.setArchived(archived);
                        record(project, player.getUuid(), History.Kind.ARCHIVE, "", null, archived ? 1 : 0);
                        state.markDirty();
                        broadcastProject(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.CLAIM, (server, player, handler, buf, responseSender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID target = buf.readUuid();
            boolean on = buf.readBoolean();
            server.execute(() -> edit(server, player, name, target, itemId,
                    project -> project.setClaim(target, itemId, on),
                    on ? History.Kind.CLAIM : History.Kind.UNCLAIM, 0));
        });

        dev.materialshare.McNet.receive(Packets.SET_COLLECTED, (server, player, handler, buf, responseSender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID target = buf.readUuid();
            int n = buf.readVarInt();
            server.execute(() -> edit(server, player, name, target, itemId,
                    project -> project.setCollected(target, itemId, n), History.Kind.COLLECTED, n));
        });

        dev.materialshare.McNet.receive(Packets.BULK_CLAIM, (server, player, handler, buf, sender) -> {
            Packets.Bulk bulk = Packets.readBulk(buf);
            server.execute(() -> bulkClaim(server, player, bulk));
        });

        dev.materialshare.McNet.receive(Packets.BULK_COLLECTED, (server, player, handler, buf, sender) -> {
            Packets.Import imported = Packets.readImport(buf);
            server.execute(() -> bulkCollected(server, player, imported));
        });

        dev.materialshare.McNet.receive(Packets.SET_NOTE, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String note = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    String clean = Project.cleanNote(note);
                    if (!clean.equals(project.note())) {
                        project.setNote(clean);
                        record(project, player.getUuid(), History.Kind.NOTE, "", null, clean.length());
                        state.markDirty();
                        broadcastProject(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.SET_SURPLUS, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            int n = buf.readVarInt();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    if (project.setSurplus(player.getUuid(), itemId, n)) {
                        int shown = project.surplus().getOrDefault(itemId, Map.of()).getOrDefault(player.getUuid(), 0);
                        record(project, player.getUuid(), History.Kind.SURPLUS, itemId, null, shown);
                        state.markDirty();
                        broadcastSurplus(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.TAKE_SURPLUS, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID from = buf.readUuid();
            int n = buf.readVarInt();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    int taken = project.takeSurplus(from, itemId, n);
                    if (taken > 0) {
                        record(project, player.getUuid(), History.Kind.SURPLUS_TAKEN, itemId, from, taken);
                        state.markDirty();
                        broadcastSurplus(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.HISTORY_REQUEST, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            server.execute(() -> MaterialShareState.get(server).registry().get(name).ifPresent(project -> {
                PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                Packets.writeHistory(out, project.name(), project.history().latestFirst());
                send(player, Packets.HISTORY, out);
            }));
        });
    }

    private static final long LOOKUP_COOLDOWN_MS = 3000;
    private static final long PLAYERS_COOLDOWN_MS = 5000;
    private static final Map<UUID, Long> LAST_LOOKUP = new HashMap<>();
    private static final Map<UUID, Long> LAST_PLAYERS_REQUEST = new HashMap<>();

    private static void registerPlayerSources() {
        // The player picker asks for everyone the server has seen before (its usercache).
        dev.materialshare.McNet.receive(Packets.REQUEST_PLAYERS,
                (server, player, handler, buf, responseSender) -> server.execute(() -> {
                    long now = System.currentTimeMillis();
                    Long last = LAST_PLAYERS_REQUEST.get(player.getUuid());
                    if (last != null && now - last < PLAYERS_COOLDOWN_MS) {
                        return; // reading usercache.json on every request would let one client lag the server
                    }
                    LAST_PLAYERS_REQUEST.put(player.getUuid(), now);
                    MaterialShareState state = MaterialShareState.get(server);
                    boolean changed = false;
                    for (Map.Entry<UUID, String> known : readUserCache(server).entrySet()) {
                        changed |= PlayerNames.put(state.names(), known.getKey(), known.getValue());
                    }
                    if (changed) {
                        state.markDirty();
                        broadcastNames(server, state);
                    }
                }));

        // A player who is not known yet can be found by exact name (asks the server's profile lookup).
        dev.materialshare.McNet.receive(Packets.LOOKUP_PLAYER,
                (server, player, handler, buf, responseSender) -> {
                    String name = buf.readString(Packets.MAX_STRING);
                    server.execute(() -> lookup(server, player, name));
                });
    }

    /** Everyone the server has seen before, from its usercache.json (an array of {name, uuid, expiresOn}). */
    private static Map<UUID, String> readUserCache(MinecraftServer server) {
        Map<UUID, String> result = new HashMap<>();
        java.io.File file = server.getFile("usercache.json");
        if (!file.isFile()) {
            return result;
        }
        try (java.io.Reader reader = java.nio.file.Files.newBufferedReader(file.toPath())) {
            for (com.google.gson.JsonElement element : com.google.gson.JsonParser.parseReader(reader).getAsJsonArray()) {
                com.google.gson.JsonObject entry = element.getAsJsonObject();
                try {
                    result.put(UUID.fromString(entry.get("uuid").getAsString()), entry.get("name").getAsString());
                } catch (RuntimeException skipEntry) {
                    // ignore a malformed entry, keep the others
                }
            }
        } catch (java.io.IOException | RuntimeException e) {
            // unreadable cache: the picker simply offers fewer names
        }
        return result;
    }

    private static void lookup(MinecraftServer server, ServerPlayerEntity asker, String name) {
        if (!PlayerNames.isValidLookupName(name)) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_LOOKUP.get(asker.getUuid());
        if (last != null && now - last < LOOKUP_COOLDOWN_MS) {
            return; // protects the profile service from being spammed
        }
        LAST_LOOKUP.put(asker.getUuid(), now);
        MaterialShareState state = MaterialShareState.get(server);
        for (String known : state.names().values()) {
            if (known.equalsIgnoreCase(name)) {
                sendLookupResult(asker, name, true);
                return;
            }
        }
        dev.materialshare.McCompat.findProfile(server, name, result -> server.execute(() -> {
            boolean found = false;
            if (result.isPresent() && result.get().getId() != null) {
                found = PlayerNames.put(state.names(), result.get().getId(), result.get().getName());
                if (found) {
                    state.markDirty();
                    broadcastNames(server, state);
                }
            }
            sendLookupResult(asker, name, found);
        }));
    }

    private static void sendCreateFailed(ServerPlayerEntity player, String name, int reason) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        buf.writeString(name.length() > Packets.MAX_STRING ? name.substring(0, Packets.MAX_STRING) : name,
                Packets.MAX_STRING);
        buf.writeVarInt(reason);
        send(player, Packets.CREATE_FAILED, buf);
    }

    private static void sendLookupResult(ServerPlayerEntity player, String name, boolean found) {
        if (player.networkHandler == null) {
            return;
        }
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        buf.writeString(name, Packets.MAX_STRING);
        buf.writeBoolean(found);
        send(player, Packets.LOOKUP_RESULT, buf);
    }

    private static void registerLoginCheck() {
        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) ->
                sender.sendPacket(Packets.HELLO, helloPacket()));

        ServerLoginNetworking.registerGlobalReceiver(Packets.HELLO,
                (server, handler, understood, buf, synchronizer, responseSender) -> {
                    if (!understood) {
                        // a player without this mod may join: they just do not see anything of it
                        return;
                    }
                    // an old client answers with an empty packet, a current one with its protocol version
                    int client = buf.readableBytes() > 0 ? buf.readVarInt() : ProtocolCheck.UNKNOWN;
                    ProtocolCheck.problem(ProtocolCheck.PROTOCOL_VERSION, client)
                            .ifPresent(message -> handler.disconnect(dev.materialshare.McCompat.literal(message)));
                });
    }

    /**
     * Players whose client had not yet reported its channels when they joined (Fabric API 0.91.1 on Minecraft 1.20.3
     * does that late): what the join sent was dropped, so it is sent again as soon as the channels are known.
     */
    private static final java.util.Set<ServerPlayerEntity> PENDING_SYNC = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void syncPending(MinecraftServer server) {
        PENDING_SYNC.removeIf(player -> {
            if (player.isDisconnected()) {
                return true;
            }
            if (!dev.materialshare.McNet.canSend(player, Packets.SNAPSHOT)) {
                return false;
            }
            MaterialShareState state = MaterialShareState.get(server);
            sendSnapshot(player, state);
            sendTrash(player, state);
            sendNames(player, state);
            PacketByteBuf welcome = PENDING_WELCOME.remove(player.getUuid());
            if (welcome != null) {
                send(player, Packets.WELCOME, welcome);
            }
            return true;
        });
    }

    /** Sends only to players whose client has this mod (a client without it is not sent packets it would not know). */
    private static void send(ServerPlayerEntity player, net.minecraft.util.Identifier channel, PacketByteBuf buf) {
        if (dev.materialshare.McNet.canSend(player, channel)) {
            dev.materialshare.McNet.send(player, channel, buf);
        }
    }

    private static PacketByteBuf helloPacket() {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(ProtocolCheck.PROTOCOL_VERSION);
        return buf;
    }

    private static void record(Project project, UUID actor, History.Kind kind, String itemId, UUID target, int value) {
        long now = System.currentTimeMillis();
        project.history().add(new History.Event(now, actor, kind, itemId, target, value));
        project.touch(actor, now);
    }

    /** Several claims at once ("give me everything nobody has"): the history gets one line, not one per item. */
    private static void bulkClaim(MinecraftServer server, ServerPlayerEntity actor, Packets.Bulk bulk) {
        MaterialShareState state = MaterialShareState.get(server);
        state.registry().get(bulk.project()).ifPresent(project -> {
            java.util.List<String> changed = new java.util.ArrayList<>();
            for (Assignments.Assignment a : bulk.assignments()) {
                dev.materialshare.common.Entry item = project.items().get(a.itemId());
                // bulk handing-out only covers items nobody has taken: a screen opened a while ago may be out of date
                if (item != null && item.claims().isEmpty() && state.names().containsKey(a.player())
                        && project.setClaim(a.player(), a.itemId(), true)) {
                    changed.add(a.itemId());
                }
            }
            if (changed.isEmpty()) {
                return;
            }
            record(project, actor.getUuid(), History.Kind.BULK, "", null, changed.size());
            state.markDirty();
            if (changed.size() > 30) {
                broadcastProject(server, project);
            } else {
                for (String itemId : changed) {
                    broadcast(server, Packets.ITEM_CHANGED,
                            out -> Packets.writeItem(out, project.name(), itemId, project.items().get(itemId)));
                }
            }
        });
    }

    /** A player's own counts from their inventory: one history line for the whole batch. */
    private static void bulkCollected(MinecraftServer server, ServerPlayerEntity actor, Packets.Import imported) {
        MaterialShareState state = MaterialShareState.get(server);
        state.registry().get(imported.project()).ifPresent(project -> {
            java.util.List<String> changed = new java.util.ArrayList<>();
            imported.counts().forEach((itemId, n) -> {
                if (project.setCollected(actor.getUuid(), itemId, n)) {
                    changed.add(itemId);
                }
            });
            if (changed.isEmpty()) {
                return;
            }
            record(project, actor.getUuid(), History.Kind.IMPORT, "", null, changed.size());
            state.markDirty();
            if (changed.size() > 30) {
                broadcastProject(server, project);
            } else {
                for (String itemId : changed) {
                    broadcast(server, Packets.ITEM_CHANGED,
                            out -> Packets.writeItem(out, project.name(), itemId, project.items().get(itemId)));
                }
            }
        });
    }

    private interface Edit {
        boolean apply(Project project);
    }

    /** Applies an edit to a known project for a known player and, if it changed anything, broadcasts the item. */
    private static void edit(MinecraftServer server, ServerPlayerEntity actor, String projectName, UUID target,
            String itemId, Edit edit, History.Kind kind, int value) {
        MaterialShareState state = MaterialShareState.get(server);
        if (!state.names().containsKey(target)) {
            tell(actor, "litematica_materialshare.unknown.player");
            return;
        }
        state.registry().get(projectName).ifPresent(project -> {
            if (edit.apply(project)) {
                int shown = kind == History.Kind.COLLECTED
                        ? project.items().get(itemId).claims().getOrDefault(target, value) : value; // as stored
                record(project, actor.getUuid(), kind, itemId, target, shown);
                state.markDirty();
                // only the changed item is sent, not the whole project (it can have 1500 items)
                broadcast(server, Packets.ITEM_CHANGED,
                        out -> Packets.writeItem(out, project.name(), itemId, project.items().get(itemId)));
            }
        });
    }

    private static void sendSnapshot(ServerPlayerEntity player, MaterialShareState state) {
        // An empty snapshot resets the client; projects follow one per packet to stay under the payload limit.
        PacketByteBuf reset = new PacketByteBuf(Unpooled.buffer());
        reset.writeVarInt(0);
        send(player, Packets.SNAPSHOT, reset);
        for (Project project : state.registry().all()) {
            PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
            Packets.writeProject(buf, project);
            send(player, Packets.PROJECT_CHANGED, buf);
            if (!project.removed().isEmpty()) {
                PacketByteBuf gone = new PacketByteBuf(Unpooled.buffer());
                Packets.writeRemoved(gone, project);
                send(player, Packets.REMOVED_ITEMS, gone);
            }
            if (!project.surplus().isEmpty()) {
                PacketByteBuf offers = new PacketByteBuf(Unpooled.buffer());
                Packets.writeSurplus(offers, project);
                send(player, Packets.SURPLUS, offers);
            }
            if (!project.storage().isEmpty()) {
                PacketByteBuf storage = new PacketByteBuf(Unpooled.buffer());
                Packets.writeStorage(storage, project);
                send(player, Packets.STORAGE, storage);
            }
            if (!project.zones().isEmpty()) {
                PacketByteBuf zones = new PacketByteBuf(Unpooled.buffer());
                Packets.writeZones(zones, project);
                send(player, Packets.ZONES, zones);
            }
            if (!project.tasks().isEmpty()) {
                PacketByteBuf tasks = new PacketByteBuf(Unpooled.buffer());
                Packets.writeTasks(tasks, project);
                send(player, Packets.TASKS, tasks);
            }
            if (!project.placedChunks().isEmpty()) {
                PacketByteBuf placed = new PacketByteBuf(Unpooled.buffer());
                Packets.writePlaced(placed, project);
                send(player, Packets.PLACED, placed);
            }
        }
    }

    private static final Map<UUID, Long> LAST_ACTIVITY = new HashMap<>();
    private static final Map<UUID, Long> LAST_FIND = new HashMap<>();
    private static final Map<UUID, Long> LAST_WEB = new HashMap<>();

    private static void registerStorage() {
        dev.materialshare.McNet.receive(Packets.STORAGE_ADD, (server, player, handler, buf, sender) -> {
            Packets.AreaAdd add = Packets.readAreaAdd(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(add.project()).ifPresent(project -> {
                    if (!project.storage().add(add.area())) {
                        tell(player, "litematica_materialshare.storage.refused");
                        return;
                    }
                    project.touch(player.getUuid(), System.currentTimeMillis());
                    StorageTracker.scanProject(server, state, project);
                    state.markDirty();
                    broadcastStorage(server, project);
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.STORAGE_REMOVE, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int index = buf.readVarInt();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    if (project.storage().remove(index)) {
                        project.touch(player.getUuid(), System.currentTimeMillis());
                        StorageTracker.scanProject(server, state, project);
                        state.markDirty();
                        broadcastStorage(server, project);
                    }
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.FIND, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                long now = System.currentTimeMillis();
                Long last = LAST_FIND.get(player.getUuid());
                if (last != null && now - last < 500) {
                    return;
                }
                LAST_FIND.put(player.getUuid(), now);
                MaterialShareState.get(server).registry().get(name).ifPresent(project -> {
                    PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                    Packets.writeFound(out, new Packets.Found(name, itemId, StorageTracker.find(server, project, itemId)));
                    send(player, Packets.FOUND, out);
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.WEB_REQUEST, (server, player, handler, buf, sender) -> {
            boolean reset = buf.readBoolean();
            server.execute(() -> {
                long now = System.currentTimeMillis();
                Long last = LAST_WEB.get(player.getUuid());
                if (last != null && now - last < 2000) {
                    return;
                }
                LAST_WEB.put(player.getUuid(), now);
                ServerConfig config = ServerConfig.get();
                Packets.WebLink link;
                if (!config.webEnabled() || !WebServer.running()) {
                    link = new Packets.WebLink(Packets.WEB_OFF, 0, "", "");
                } else {
                    link = WebServer.tokenFor(player.getUuid(), reset)
                            .map(key -> new Packets.WebLink(Packets.WEB_OK, config.webPort(), config.webBind(), key))
                            .orElse(new Packets.WebLink(Packets.WEB_FULL, 0, "", ""));
                }
                PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                Packets.writeWebLink(out, link);
                send(player, Packets.WEB_LINK, out);
            });
        });

        dev.materialshare.McNet.receive(Packets.CHEST_ITEMS, (server, player, handler, buf, sender) -> {
            Packets.ChestItems c = Packets.readChestItems(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(c.project()).ifPresent(project -> {
                    if (!project.storage().setChestItems(c.key(), c.items())) {
                        if (!project.storage().chestItemsAt(c.key()).equals(c.items())) {
                            tell(player, "litematica_materialshare.chest.refused");
                        }
                        return;
                    }
                    long now = System.currentTimeMillis();
                    String[] k = c.key().split("\\|");
                    project.history().add(new History.Event(now, player.getUuid(), History.Kind.CHEST_ITEMS, "", null,
                            c.items().size(), k.length == 4 ? k[1] + " " + k[2] + " " + k[3] : c.key()));
                    project.touch(player.getUuid(), now);
                    state.markDirty();
                    broadcastStorage(server, project);
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.DEPOSIT, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            server.execute(() -> MaterialShareState.get(server).registry().get(name).ifPresent(project -> {
                int moved = StorageTracker.depositInto(player, project);
                if (moved < 0) {
                    tell(player, "litematica_materialshare.take.notopen");
                } else if (moved == 0) {
                    tell(player, "litematica_materialshare.deposit.none");
                } else {
                    player.sendMessage(dev.materialshare.McCompat.translatable("litematica_materialshare.deposit.done", moved), true);
                }
            }));
        });
        dev.materialshare.McNet.receive(Packets.TAKE, (server, player, handler, buf, sender) -> {
            Packets.Import take = Packets.readImport(buf);
            server.execute(() -> MaterialShareState.get(server).registry().get(take.project()).ifPresent(project -> {
                int moved = StorageTracker.takeOut(player, project, take.counts());
                if (moved < 0) {
                    tell(player, "litematica_materialshare.take.notopen");
                } else if (moved == 0) {
                    tell(player, "litematica_materialshare.take.none");
                } else {
                    player.sendMessage(dev.materialshare.McCompat.translatable("litematica_materialshare.take.done", moved), true);
                }
            }));
        });
        dev.materialshare.McNet.receive(Packets.ZONE_ADD, (server, player, handler, buf, sender) -> {
            Packets.ZoneAdd add = Packets.readZoneAdd(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(add.project()).ifPresent(project -> {
                    if (!project.putZone(add.zone())) {
                        tell(player, "litematica_materialshare.zone.refused");
                        return;
                    }
                    project.touch(player.getUuid(), System.currentTimeMillis());
                    state.markDirty();
                    broadcastZones(server, project);
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.ZONE_BUILDER, (server, player, handler, buf, sender) -> {
            Packets.ZoneBuilder b = Packets.readZoneBuilder(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(b.project()).ifPresent(project -> {
                    if (project.setBuilder(b.zone(), b.player(), b.on())) {
                        long now = System.currentTimeMillis();
                        project.history().add(new History.Event(now, player.getUuid(),
                                b.on() ? History.Kind.ZONE_BUILDER_ON : History.Kind.ZONE_BUILDER_OFF, "", b.player(), 0, b.zone()));
                        project.touch(player.getUuid(), now);
                        state.markDirty();
                        broadcastZones(server, project);
                    }
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.ZONE_REMOVE, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String zone = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    if (project.removeZone(zone)) {
                        project.touch(player.getUuid(), System.currentTimeMillis());
                        state.markDirty();
                        broadcastZones(server, project);
                    }
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.ACTIVITY_REQUEST, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                long now = System.currentTimeMillis();
                Long last = LAST_ACTIVITY.get(player.getUuid());
                if (last != null && now - last < 1000) {
                    return;
                }
                LAST_ACTIVITY.put(player.getUuid(), now);
                MaterialShareState.get(server).registry().get(name).ifPresent(project -> {
                    PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                    Packets.writeActivity(out, project);
                    send(player, Packets.ACTIVITY, out);
                });
            });
        });
    }

    /** The parts of a new work plan a player is sending (the plan is put in place when the last part arrives). */
    private record PendingTasks(String project, java.util.List<dev.materialshare.common.Task> cards) {
    }

    private static final Map<UUID, PendingTasks> PENDING_TASKS = new HashMap<>();

    private static void registerTasks() {
        dev.materialshare.McNet.receive(Packets.TASKS_SET, (server, player, handler, buf, sender) -> {
            Packets.TaskPart part = Packets.readTaskPart(buf);
            server.execute(() -> {
                UUID who = player.getUuid();
                PendingTasks pending = PENDING_TASKS.get(who);
                if (part.first() || pending == null || !pending.project().equals(part.project())) {
                    if (!part.first()) {
                        PENDING_TASKS.remove(who);
                        return; // a part without its beginning
                    }
                    pending = new PendingTasks(part.project(), new java.util.ArrayList<>());
                    PENDING_TASKS.put(who, pending);
                }
                for (dev.materialshare.common.Task t : part.cards()) {
                    if (pending.cards().size() < dev.materialshare.common.Tasks.MAX) {
                        pending.cards().add(t);
                    }
                }
                if (!part.last()) {
                    return;
                }
                PENDING_TASKS.remove(who);
                MaterialShareState state = MaterialShareState.get(server);
                PendingTasks done = pending;
                state.registry().get(done.project()).ifPresent(project -> {
                    project.tasks().replace(done.cards());
                    project.touch(who, System.currentTimeMillis());
                    state.markDirty();
                    broadcastTasks(server, project);
                });
            });
        });
        dev.materialshare.McNet.receive(Packets.TASK_EDIT, (server, player, handler, buf, sender) -> {
            Packets.TaskEdit edit = Packets.readTaskEdit(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(edit.project()).ifPresent(project -> {
                    boolean changed = edit.what() == Packets.TASK_ASSIGN ? project.tasks().assign(edit.key(), edit.player())
                            : project.tasks().setState(edit.key(), edit.state());
                    if (changed) {
                        project.touch(player.getUuid(), System.currentTimeMillis());
                        state.markDirty();
                        broadcastTasks(server, project);
                    }
                });
            });
        });
    }

    private static final Map<UUID, Long> LAST_TRADE = new HashMap<>();

    /** Sharing materials between projects: the proposals a player may see, and taking some of them. */
    private static void registerTrades() {
        dev.materialshare.McNet.receive(Packets.TRADE_REQUEST, (server, player, handler, buf, sender) -> {
            String first = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                long now = System.currentTimeMillis();
                Long last = LAST_TRADE.get(player.getUuid());
                if (last != null && now - last < 500) {
                    return;
                }
                LAST_TRADE.put(player.getUuid(), now);
                sendTrades(player, MaterialShareState.get(server), first);
            });
        });
        dev.materialshare.McNet.receive(Packets.TRADE_TAKE, (server, player, handler, buf, sender) -> {
            Packets.TradeTake take = Packets.readTradeTake(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                UUID who = player.getUuid();
                Project from = state.registry().get(take.from()).orElse(null);
                Project to = state.registry().get(take.to()).orElse(null);
                // only between projects the player takes part in, as on the list they were shown
                if (from == null || to == null || !dev.materialshare.common.WebReport.takesPart(from, who)
                        || !dev.materialshare.common.WebReport.takesPart(to, who)) {
                    tell(player, "litematica_materialshare.trade.gone");
                    return;
                }
                int moved = dev.materialshare.common.Trade.take(from, to, take.itemId(), take.source(), who, take.count());
                if (moved <= 0) {
                    tell(player, "litematica_materialshare.trade.gone");
                } else {
                    long now = System.currentTimeMillis();
                    from.history().add(new History.Event(now, who, History.Kind.TRADE_GIVE, take.itemId(), take.source(), moved, to.name()));
                    to.history().add(new History.Event(now, who, History.Kind.TRADE_GET, take.itemId(), who, moved, from.name()));
                    from.touch(who, now);
                    to.touch(who, now);
                    state.markDirty();
                    broadcast(server, Packets.ITEM_CHANGED,
                            out -> Packets.writeItem(out, to.name(), take.itemId(), to.items().get(take.itemId())));
                    if (take.source() != null) {
                        broadcastSurplus(server, from);
                    }
                    player.sendMessage(dev.materialshare.McCompat.translatable("litematica_materialshare.trade.done", moved, to.name()), true);
                }
                sendTrades(player, state, take.to());
            });
        });
    }

    /** The placed counts of the site that the players' clients send (each counts the columns it has loaded). */
    private static final Map<UUID, Long> LAST_TIMELINE = new HashMap<>();

    /** The record of progress: written down once a second (only what changed), sent to a player who asks (replay). */
    private static final Map<UUID, Long> LAST_CHAT = new HashMap<>();
    private static DiscordBoard discord;

    /** The project chat, the board in Discord, the summary for players coming back and idle assignments. */
    private static void registerExtras() {
        dev.materialshare.McNet.receive(Packets.CHAT_SEND, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String text = dev.materialshare.common.ProjectChat.clean(buf.readString(Packets.MAX_STRING));
            server.execute(() -> {
                long now = System.currentTimeMillis();
                Long last = LAST_CHAT.get(player.getUuid());
                if (text.isEmpty() || (last != null && now - last < 1000)) {
                    return;
                }
                MaterialShareState state = MaterialShareState.get(server);
                if (state.registry().get(name).isEmpty()) {
                    return;
                }
                LAST_CHAT.put(player.getUuid(), now);
                var message = new dev.materialshare.common.ProjectChat.Message(now, player.getUuid(), text);
                Extras extras = Extras.get(server);
                extras.chat.add(name, message);
                extras.markDirty();
                broadcast(server, Packets.CHAT, out -> Packets.writeChat(out, name, message));
            });
        });
        dev.materialshare.McNet.receive(Packets.CHAT_LOG_REQUEST, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                Packets.writeChatLog(out, name, Extras.get(server).chat.of(name));
                send(player, Packets.CHAT_LOG, out);
            });
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 7) {
                return;
            }
            ServerConfig config = ServerConfig.get();
            MaterialShareState state = MaterialShareState.get(server);
            if (!config.discordWebhook().isEmpty()) {
                Extras extras = Extras.get(server);
                if (discord == null) {
                    discord = DiscordBoard.create(extras.discordIds, extras.announced);
                }
                Map<UUID, String> names = state.names();
                discord.update(config.discordWebhook(), config.discordMinSeconds(), state.registry().all(),
                        id -> names.getOrDefault(id, id.toString().substring(0, 8)), dev.materialshare.McCompat::itemName,
                        ServerLang.of(config.discordLanguage()), System.currentTimeMillis(), server, extras::markDirty);
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            discord = null;
            LAST_ETA.clear();
            WATCHERS.clear();
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 1200 == 27) {
                updateEta(server);
                releaseStale(server);
            }
            if (!WATCHERS.isEmpty() && server.getTicks() % 20 == 11) {
                sendPositions(server);
            }
        });
        dev.materialshare.McNet.receive(Packets.IDLE_DAYS, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int days = Math.max(-1, Math.min(365, buf.readVarInt() - 1));
            server.execute(() -> {
                Project project = MaterialShareState.get(server).registry().get(name).orElse(null);
                if (project == null) {
                    return;
                }
                Extras extras = Extras.get(server);
                if (days < 0) {
                    extras.idleDays.remove(name);
                } else {
                    extras.idleDays.put(name, days);
                }
                extras.markDirty();
                broadcastRules(server, project);
            });
        });
        dev.materialshare.McNet.receive(Packets.DEADLINE, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String item = buf.readString(Packets.MAX_STRING);
            UUID who = buf.readUuid();
            long at = buf.readVarLong();
            server.execute(() -> {
                Project project = MaterialShareState.get(server).registry().get(name).orElse(null);
                if (project == null || project.items().get(item) == null || !project.items().get(item).claims().containsKey(who)) {
                    return;
                }
                Extras extras = Extras.get(server);
                Map<String, Long> map = extras.deadlines.computeIfAbsent(name, k -> new java.util.LinkedHashMap<>());
                if (at <= 0) {
                    map.remove(dev.materialshare.common.Release.key(item, who));
                } else if (map.size() < Project.MAX_ITEMS) {
                    map.put(dev.materialshare.common.Release.key(item, who), at);
                }
                extras.markDirty();
                broadcastRules(server, project);
            });
        });
        dev.materialshare.McNet.receive(Packets.WATCH_POSITIONS, (server, player, handler, buf, sender) -> {
            boolean on = buf.readBoolean();
            server.execute(() -> {
                if (on) {
                    WATCHERS.add(player.getUuid());
                } else {
                    WATCHERS.remove(player.getUuid());
                }
            });
        });
    }

    private static final Map<String, dev.materialshare.common.Eta.Guess> LAST_ETA = new HashMap<>();
    private static final java.util.Set<UUID> WATCHERS = new java.util.HashSet<>();

    static dev.materialshare.common.Eta.Guess etaOf(String project) {
        return LAST_ETA.getOrDefault(project, dev.materialshare.common.Eta.Guess.NONE);
    }

    private static java.util.List<Packets.EtaEntry> etaList() {
        java.util.List<Packets.EtaEntry> out = new java.util.ArrayList<>();
        LAST_ETA.forEach((name, guess) -> out.add(new Packets.EtaEntry(name, guess)));
        return out;
    }

    /** The expected day of completion of every project, sent when one of them moved (by a day or more, or its pace). */
    private static void updateEta(MinecraftServer server) {
        MaterialShareState state = MaterialShareState.get(server);
        MaterialShareState.Timelines timelines = MaterialShareState.Timelines.get(server);
        long now = System.currentTimeMillis();
        boolean changed = LAST_ETA.keySet().removeIf(name -> state.registry().get(name).isEmpty());
        for (Project project : state.registry().all()) {
            var guess = project.archived() ? dev.materialshare.common.Eta.Guess.NONE
                    : dev.materialshare.common.Eta.of(project, timelines.find(project.name()).orElse(null), now);
            var before = LAST_ETA.get(project.name());
            if (before == null || before.perDay() != guess.perDay() || Math.abs(before.at() - guess.at()) > 3_600_000L) {
                LAST_ETA.put(project.name(), guess);
                changed = true;
            }
        }
        if (changed) {
            var list = etaList();
            broadcast(server, Packets.ETA, out -> Packets.writeEta(out, list));
        }
    }

    /** Drops assignments of people idle for too long, or past their deadline, where they collected nothing yet. */
    private static void releaseStale(MinecraftServer server) {
        MaterialShareState state = MaterialShareState.get(server);
        Extras extras = Extras.get(server);
        long now = System.currentTimeMillis();
        for (Project project : state.registry().all()) {
            if (project.archived()) {
                continue;
            }
            int days = extras.idleDays.getOrDefault(project.name(), ServerConfig.get().releaseIdleDays());
            Map<String, Long> deadlines = extras.deadlines.getOrDefault(project.name(), Map.of());
            var drops = dev.materialshare.common.Release.due(project, days, deadlines, now);
            if (drops.isEmpty()) {
                continue;
            }
            for (var drop : drops) {
                if (project.setClaim(drop.who(), drop.item(), false)) {
                    record(project, null, History.Kind.AUTO_RELEASED, drop.item(), drop.who(), drop.days());
                }
                if (extras.deadlines.containsKey(project.name())) {
                    extras.deadlines.get(project.name()).remove(dev.materialshare.common.Release.key(drop.item(), drop.who()));
                }
            }
            state.markDirty();
            extras.markDirty();
            broadcastProject(server, project);
            broadcastRules(server, project);
        }
    }

    private static Packets.ReleaseRules rulesOf(MinecraftServer server, Project project) {
        Extras extras = Extras.get(server);
        return new Packets.ReleaseRules(project.name(), extras.idleDays.getOrDefault(project.name(), -1),
                ServerConfig.get().releaseIdleDays(), extras.deadlines.getOrDefault(project.name(), Map.of()));
    }

    private static void broadcastRules(MinecraftServer server, Project project) {
        var rules = rulesOf(server, project);
        broadcast(server, Packets.RELEASE_RULES, out -> Packets.writeReleaseRules(out, rules));
    }

    private static void sendEtaAndRules(MinecraftServer server, ServerPlayerEntity player) {
        if (!LAST_ETA.isEmpty()) {
            PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
            Packets.writeEta(out, etaList());
            send(player, Packets.ETA, out);
        }
        for (Project project : MaterialShareState.get(server).registry().all()) {
            Extras extras = Extras.get(server);
            if (extras.idleDays.containsKey(project.name()) || extras.deadlines.containsKey(project.name())
                    || ServerConfig.get().releaseIdleDays() > 0) {
                PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                Packets.writeReleaseRules(out, rulesOf(server, project));
                send(player, Packets.RELEASE_RULES, out);
            }
        }
    }

    /** Every second, to each player with the 3D preview open: where the others of the same world (with this mod) are. */
    private static void sendPositions(MinecraftServer server) {
        WATCHERS.removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
        for (UUID id : WATCHERS) {
            ServerPlayerEntity watcher = server.getPlayerManager().getPlayer(id);
            java.util.List<Packets.Position> list = new java.util.ArrayList<>();
            for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
                if (other != watcher && other.getWorld() == watcher.getWorld() && dev.materialshare.McNet.canSend(other, Packets.SNAPSHOT)
                        && !other.isSpectator()) {
                    list.add(new Packets.Position(other.getUuid(), other.getX(), other.getY(), other.getZ()));
                }
            }
            PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
            Packets.writePositions(out, list);
            send(watcher, Packets.POSITIONS, out);
        }
    }

    /** Tells a player who was away for a while what happened meanwhile. */
    private static void sendWelcome(MinecraftServer server, ServerPlayerEntity player) {
        Extras extras = Extras.get(server);
        Long seen = extras.lastSeen.get(player.getUuid());
        long now = System.currentTimeMillis();
        if (seen == null || now - seen < dev.materialshare.common.Welcome.MIN_AWAY_MS) {
            return;
        }
        MaterialShareState state = MaterialShareState.get(server);
        MaterialShareState.Timelines timelines = MaterialShareState.Timelines.get(server);
        var lines = dev.materialshare.common.Welcome.of(state.registry().all(), name -> timelines.find(name).orElse(null),
                player.getUuid(), seen);
        if (lines.isEmpty()) {
            return;
        }
        PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
        Packets.writeWelcome(out, now - seen, lines);
        if (dev.materialshare.McNet.canSend(player, Packets.WELCOME)) {
            dev.materialshare.McNet.send(player, Packets.WELCOME, out);
        } else {
            PENDING_WELCOME.put(player.getUuid(), out);
        }
    }

    /** Summaries waiting for the client to say it can take them (sent with the pending sync). */
    static final Map<UUID, PacketByteBuf> PENDING_WELCOME = new HashMap<>();

    private static void registerTimeline() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 7) {
                return;
            }
            MaterialShareState state = MaterialShareState.get(server);
            MaterialShareState.Timelines timelines = MaterialShareState.Timelines.get(server);
            long now = System.currentTimeMillis();
            boolean changed = false;
            for (Project project : state.registry().all()) {
                if (!project.archived()) {
                    changed |= timelines.of(project.name()).sample(project, now);
                }
            }
            if (changed) {
                timelines.trim(name -> state.registry().get(name).isPresent());
                timelines.markDirty();
            }
        });
        dev.materialshare.McNet.receive(Packets.TIMELINE_REQUEST, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                long now = System.currentTimeMillis();
                Long last = LAST_TIMELINE.get(player.getUuid());
                if (last != null && now - last < 1000) {
                    return;
                }
                LAST_TIMELINE.put(player.getUuid(), now);
                var points = MaterialShareState.Timelines.get(server).find(name)
                        .map(dev.materialshare.common.Timeline::points).orElse(java.util.List.of());
                PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                Packets.writeTimeline(out, name, points);
                send(player, Packets.TIMELINE, out);
            });
        });
    }

    private static void registerPlaced() {
        dev.materialshare.McNet.receive(Packets.PLACED_REPORT, (server, player, handler, buf, sender) -> {
            Packets.PlacedReport report = Packets.readPlacedReport(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(report.project()).ifPresent(project -> {
                    boolean changed = false;
                    for (Map.Entry<String, Map<String, Integer>> c : report.chunks().entrySet()) {
                        changed |= project.setPlacedChunk(c.getKey(), c.getValue());
                    }
                    if (changed) {
                        project.setPlacedStamp(System.currentTimeMillis(), player.getUuid());
                        state.markDirty();
                        broadcastPlaced(server, project);
                    }
                });
            });
        });
    }

    static void broadcastPlaced(MinecraftServer server, Project project) {
        broadcast(server, Packets.PLACED, out -> Packets.writePlaced(out, project));
    }

    private static void sendTrades(ServerPlayerEntity player, MaterialShareState state, String first) {
        PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
        Packets.writeTrades(out, dev.materialshare.common.Trade.find(state.registry().all(), player.getUuid(), first));
        send(player, Packets.TRADES, out);
    }

    static void broadcastTasks(MinecraftServer server, Project project) {
        broadcast(server, Packets.TASKS, out -> Packets.writeTasks(out, project));
    }

    static void broadcastZones(MinecraftServer server, Project project) {
        broadcast(server, Packets.ZONES, out -> Packets.writeZones(out, project));
    }

    public static void broadcastStorage(MinecraftServer server, Project project) {
        broadcast(server, Packets.STORAGE, out -> Packets.writeStorage(out, project));
    }

    /** Sends the current state of some items to everybody (the counts follow a chest being used almost at once). */
    static void broadcastItems(MinecraftServer server, Project project, java.util.List<String> ids) {
        for (String id : ids) {
            dev.materialshare.common.Entry entry = project.items().get(id);
            if (entry != null) {
                broadcast(server, Packets.ITEM_CHANGED, out -> Packets.writeItem(out, project.name(), id, entry));
            }
        }
    }

    /** Items a player put into (or took out of) a storage chest: one history line when the chest is closed. */
    static void recordStorage(MinecraftServer server, Project project, ServerPlayerEntity player, java.util.List<String> changed) {
        changed.removeIf(id -> !project.items().containsKey(id));
        if (changed.isEmpty()) {
            return;
        }
        if (changed.size() == 1) {
            String id = changed.get(0);
            record(project, player.getUuid(), History.Kind.DELIVERED, id, null,
                    project.items().get(id).delivered().getOrDefault(player.getUuid(), 0));
        } else {
            record(project, player.getUuid(), History.Kind.DELIVERED, "", null, changed.size());
        }
        MaterialShareState.get(server).markDirty();
    }

    private static final long FEED_COOLDOWN_MS = 2000;
    private static final Map<UUID, Long> LAST_FEED = new HashMap<>();

    private static void sendActionFailed(ServerPlayerEntity player, String name, int reason) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        buf.writeVarInt(reason);
        buf.writeString(name.length() > Packets.MAX_STRING ? name.substring(0, Packets.MAX_STRING) : name, Packets.MAX_STRING);
        send(player, Packets.ACTION_FAILED, buf);
    }

    private static int changeReason(ProjectRegistry.Change change) {
        return switch (change) {
            case NAME_TAKEN -> Packets.FAIL_NAME_TAKEN;
            case TOO_MANY -> Packets.FAIL_TOO_MANY;
            case BAD_NAME -> Packets.FAIL_BAD_NAME_PROJECT;
            default -> Packets.FAIL_NOT_FOUND;
        };
    }

    /** Targets (promised amounts), handing claims over, delivery, items, names, copies, new required amounts, activity. */
    private static void registerShares() {
        dev.materialshare.McNet.receive(Packets.SET_TARGETS, (server, player, handler, buf, sender) -> {
            Packets.Targets targets = Packets.readTargets(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(targets.project()).ifPresent(project -> {
                    dev.materialshare.common.Entry entry = project.items().get(targets.itemId());
                    if (entry == null) {
                        return;
                    }
                    boolean changed = false;
                    for (UUID who : new java.util.ArrayList<>(entry.targets().keySet())) {
                        if (!targets.targets().containsKey(who)) {
                            changed |= project.setTarget(who, targets.itemId(), 0);
                        }
                    }
                    for (Map.Entry<UUID, Integer> t : targets.targets().entrySet()) {
                        changed |= project.setTarget(t.getKey(), targets.itemId(), t.getValue());
                    }
                    if (changed) {
                        UUID single = targets.targets().size() == 1 ? targets.targets().keySet().iterator().next() : null;
                        int value = single != null ? targets.targets().get(single) : targets.targets().size();
                        record(project, player.getUuid(), History.Kind.TARGET, targets.itemId(), single, value);
                        state.markDirty();
                        broadcast(server, Packets.ITEM_CHANGED,
                                out -> Packets.writeItem(out, project.name(), targets.itemId(), project.items().get(targets.itemId())));
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.TRANSFER, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID from = buf.readUuid();
            UUID to = buf.readUuid();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                if (!state.names().containsKey(to)) {
                    tell(player, "litematica_materialshare.unknown.player");
                    return;
                }
                state.registry().get(name).ifPresent(project -> {
                    if (project.transfer(itemId, from, to)) {
                        record(project, player.getUuid(), History.Kind.TRANSFER, itemId, to, 0);
                        state.markDirty();
                        broadcast(server, Packets.ITEM_CHANGED,
                                out -> Packets.writeItem(out, project.name(), itemId, project.items().get(itemId)));
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.SET_DELIVERED, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID target = buf.readUuid();
            int n = buf.readVarInt();
            server.execute(() -> edit(server, player, name, target, itemId,
                    project -> project.setDelivered(target, itemId, n), History.Kind.DELIVERED, n));
        });

        dev.materialshare.McNet.receive(Packets.BULK_DELIVERED, (server, player, handler, buf, sender) -> {
            Packets.Import delivered = Packets.readImport(buf);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(delivered.project()).ifPresent(project -> {
                    java.util.List<String> changed = new java.util.ArrayList<>();
                    delivered.counts().forEach((itemId, n) -> {
                        if (project.setDelivered(player.getUuid(), itemId, n)) {
                            changed.add(itemId);
                        }
                    });
                    if (changed.isEmpty()) {
                        return;
                    }
                    record(project, player.getUuid(), History.Kind.DELIVERED, "", null, changed.size());
                    state.markDirty();
                    if (changed.size() > 30) {
                        broadcastProject(server, project);
                    } else {
                        for (String itemId : changed) {
                            broadcast(server, Packets.ITEM_CHANGED,
                                    out -> Packets.writeItem(out, project.name(), itemId, project.items().get(itemId)));
                        }
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.REMOVE_ITEM, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    if (project.removeItem(itemId)) {
                        record(project, player.getUuid(), History.Kind.ITEM_REMOVED, itemId, null, 0);
                        state.markDirty();
                        broadcastProject(server, project);
                        broadcastRemoved(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.RESET_CLAIMS, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID who = buf.readBoolean() ? buf.readUuid() : null;
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    if (who != null) {
                        int changed = project.clearPlayer(who);
                        if (changed > 0) {
                            record(project, player.getUuid(), History.Kind.RESET_CLAIMS, "", who, changed);
                            state.markDirty();
                            broadcastProject(server, project);
                        }
                        return;
                    }
                    if (itemId.isEmpty()) {
                        int changed = project.clearAllAssignments();
                        if (changed > 0) {
                            record(project, player.getUuid(), History.Kind.RESET_CLAIMS, "", null, changed);
                            state.markDirty();
                            broadcastProject(server, project);
                        }
                        return;
                    }
                    dev.materialshare.common.Entry item = project.items().get(itemId);
                    if (item != null && item.clearAssignments()) {
                        record(project, player.getUuid(), History.Kind.RESET_CLAIMS, itemId, null, 1);
                        state.markDirty();
                        broadcast(server, Packets.ITEM_CHANGED, out -> Packets.writeItem(out, project.name(), itemId, item));
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.RESTORE_ITEM, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    if (project.restoreItem(itemId)) {
                        record(project, player.getUuid(), History.Kind.ITEM_RESTORED, itemId, null, 0);
                        state.markDirty();
                        broadcastProject(server, project);
                        broadcastRemoved(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.RENAME, (server, player, handler, buf, sender) -> {
            String from = buf.readString(Packets.MAX_STRING);
            String to = buf.readString(Packets.MAX_STRING);
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                ProjectRegistry.Change result = state.registry().rename(from, to);
                if (result != ProjectRegistry.Change.OK) {
                    sendActionFailed(player, to, changeReason(result));
                    return;
                }
                state.registry().get(to).ifPresent(project -> {
                    record(project, player.getUuid(), History.Kind.RENAMED, "", null, 0);
                    state.markDirty();
                    broadcast(server, Packets.PROJECT_DELETED, out -> out.writeString(from, Packets.MAX_STRING));
                    broadcastProject(server, project);
                    if (!project.zones().isEmpty()) {
                        broadcastZones(server, project);
                    }
                    if (!project.tasks().isEmpty()) {
                        broadcastTasks(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.CLONE, (server, player, handler, buf, sender) -> {
            String from = buf.readString(Packets.MAX_STRING);
            String to = buf.readString(Packets.MAX_STRING);
            boolean keepClaims = buf.readBoolean();
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                ProjectRegistry.Change result = state.registry().copy(from, to, keepClaims);
                if (result != ProjectRegistry.Change.OK) {
                    sendActionFailed(player, to, changeReason(result));
                    return;
                }
                state.registry().get(to).ifPresent(project -> {
                    record(project, player.getUuid(), History.Kind.CLONED, "", null, project.items().size());
                    state.markDirty();
                    broadcastProject(server, project);
                    if (!project.zones().isEmpty()) {
                        broadcastZones(server, project);
                    }
                    if (!project.tasks().isEmpty()) {
                        broadcastTasks(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.UPDATE_REQUIRED, (server, player, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int n = Math.min(buf.readVarInt(), Project.MAX_ITEMS);
            Map<String, Integer> required = new HashMap<>();
            for (int i = 0; i < n; i++) {
                required.put(buf.readString(Packets.MAX_STRING), buf.readVarInt());
            }
            server.execute(() -> {
                MaterialShareState state = MaterialShareState.get(server);
                state.registry().get(name).ifPresent(project -> {
                    Project.Update update = project.updateRequired(required);
                    if (update.added() + update.changed() > 0) {
                        record(project, player.getUuid(), History.Kind.UPDATED, "", null, update.added() + update.changed());
                        state.markDirty();
                        broadcastProject(server, project);
                    }
                });
            });
        });

        dev.materialshare.McNet.receive(Packets.FEED_REQUEST, (server, player, handler, buf, sender) ->
                server.execute(() -> {
                    long now = System.currentTimeMillis();
                    Long last = LAST_FEED.get(player.getUuid());
                    if (last != null && now - last < FEED_COOLDOWN_MS) {
                        return;
                    }
                    LAST_FEED.put(player.getUuid(), now);
                    java.util.List<Packets.FeedEntry> all = new java.util.ArrayList<>();
                    for (Project p : MaterialShareState.get(server).registry().all()) {
                        for (History.Event e : p.history().events()) {
                            all.add(new Packets.FeedEntry(p.name(), e));
                        }
                    }
                    all.sort((a, b) -> Long.compare(b.event().time(), a.event().time()));
                    PacketByteBuf out = new PacketByteBuf(Unpooled.buffer());
                    Packets.writeFeed(out, all.subList(0, Math.min(all.size(), Packets.FEED_MAX)));
                    send(player, Packets.FEED, out);
                }));
    }

    private static int failReason(ProjectRegistry.TrashResult result) {
        return switch (result) {
            case FULL -> Packets.FAIL_TRASH_FULL;
            case NAME_TAKEN -> Packets.FAIL_NAME_TAKEN;
            case TOO_MANY -> Packets.FAIL_TOO_MANY;
            default -> Packets.FAIL_NOT_FOUND;
        };
    }

    private static void sendTrashFailed(ServerPlayerEntity player, String name, int reason) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        buf.writeVarInt(reason);
        buf.writeString(name.length() > Packets.MAX_STRING ? name.substring(0, Packets.MAX_STRING) : name,
                Packets.MAX_STRING);
        send(player, Packets.TRASH_FAILED, buf);
    }

    private static void sendTrash(ServerPlayerEntity player, MaterialShareState state) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeTrash(buf, state.registry().trashed());
        send(player, Packets.TRASH_LIST, buf);
    }

    private static void broadcastTrash(MinecraftServer server, MaterialShareState state) {
        broadcast(server, Packets.TRASH_LIST, out -> Packets.writeTrash(out, state.registry().trashed()));
    }

    private static void sendNames(ServerPlayerEntity player, MaterialShareState state) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeNames(buf, state.names());
        send(player, Packets.PLAYER_NAMES, buf);
    }

    private static void broadcastSurplus(MinecraftServer server, Project project) {
        broadcast(server, Packets.SURPLUS, out -> Packets.writeSurplus(out, project));
    }

    private static void broadcastRemoved(MinecraftServer server, Project project) {
        broadcast(server, Packets.REMOVED_ITEMS, out -> Packets.writeRemoved(out, project));
    }

    private static void broadcastProject(MinecraftServer server, Project project) {
        broadcast(server, Packets.PROJECT_CHANGED, out -> Packets.writeProject(out, project));
        if (!project.removed().isEmpty()) {
            broadcastRemoved(server, project);
        }
        if (!project.surplus().isEmpty()) {
            broadcastSurplus(server, project); // a renamed or restored project brings its spare items along
        }
        if (!project.storage().isEmpty()) {
            broadcastStorage(server, project);
        }
    }

    private static void broadcastNames(MinecraftServer server, MaterialShareState state) {
        broadcast(server, Packets.PLAYER_NAMES, out -> Packets.writeNames(out, state.names()));
    }

    private static void broadcast(MinecraftServer server, net.minecraft.util.Identifier channel,
            Consumer<PacketByteBuf> writer) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
            writer.accept(buf);
            send(player, channel, buf);
        }
    }
}
