package dev.materialshare.client;

import dev.materialshare.common.Packets;
import dev.materialshare.common.Project;
import dev.materialshare.client.config.InitHandler;
import fi.dy.masa.malilib.event.InitializationHandler;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.util.InfoUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;

public final class ClientNet implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        register();
        InitializationHandler.getInstance().registerInitializationHandler(new InitHandler());
        var ticks = net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK;
        ticks.register(ProjectNames::tick);
        ticks.register(Notifier::tick);
        ticks.register(Importer::tick);
        ticks.register(Pickup::tick);
        ticks.register(SitePaint::tick);
        ticks.register(ContainerMemory::tick);
        ticks.register(Nudge::tick);
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> ContainerMemory.onScreenInit(client, screen));
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register(Pickup::onScreenInit);
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register(ChestPlan::onScreenInit);
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register(MissingStrip::onScreenInit);
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(HudOverlay::render);
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.LAST.register(StorageRender::render);
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.LAST.register(SitePaint::render);
        dev.materialshare.McClientCompat.registerCommands();
    }

    public static void register() {
        dev.materialshare.McNet.init();
        ClientLoginNetworking.registerGlobalReceiver(Packets.HELLO,
                (client, handler, buf, listenerAdder) -> {
                    PacketByteBuf reply = PacketByteBufs.create();
                    reply.writeVarInt(dev.materialshare.common.ProtocolCheck.PROTOCOL_VERSION);
                    return CompletableFuture.completedFuture(reply);
                });

        receive(Packets.SNAPSHOT, (client, handler, buf, sender) -> {
            int n = buf.readVarInt();
            List<Project> projects = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                projects.add(Packets.readProject(buf));
            }
            client.execute(() -> ClientProjectCache.replaceAll(projects));
        });

        receive(Packets.PROJECT_CHANGED, (client, handler, buf, sender) -> {
            Project project = Packets.readProject(buf);
            client.execute(() -> ClientProjectCache.put(project));
        });

        receive(Packets.ITEM_CHANGED, (client, handler, buf, sender) -> {
            Packets.ItemUpdate update = Packets.readItem(buf);
            client.execute(() -> ClientProjectCache.putItem(update));
        });

        receive(Packets.PROJECT_DELETED, (client, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            client.execute(() -> ClientProjectCache.remove(name));
        });

        receive(Packets.PLAYER_NAMES, (client, handler, buf, sender) -> {
            Map<UUID, String> names = Packets.readNames(buf);
            client.execute(() -> ClientProjectCache.setNames(names));
        });

        receive(Packets.CREATE_FAILED, (client, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int reason = buf.readVarInt();
            client.execute(() -> ProjectNames.onCreateFailed(name, reason));
        });

        receive(Packets.LOOKUP_RESULT, (client, handler, buf, sender) -> {
            String name = buf.readString(Packets.MAX_STRING);
            boolean found = buf.readBoolean();
            client.execute(() -> {
                if (found) {
                    InfoUtils.showGuiMessage(Message.MessageType.SUCCESS, Lang.t("lookup.found", name));
                } else {
                    InfoUtils.showGuiMessage(Message.MessageType.ERROR,
                            Lang.t("lookup.notfound", name));
                }
            });
        });

        receive(Packets.TRASH_LIST, (client, handler, buf, sender) -> {
            var list = Packets.readTrash(buf);
            client.execute(() -> ClientProjectCache.setTrash(list));
        });

        receive(Packets.TRASH_FAILED, (client, handler, buf, sender) -> {
            int reason = buf.readVarInt();
            String name = buf.readString(Packets.MAX_STRING);
            client.execute(() -> InfoUtils.showGuiMessage(Message.MessageType.ERROR,
                    Lang.t(switch (reason) {
                        case Packets.FAIL_TRASH_FULL -> "trash.failed.full";
                        case Packets.FAIL_NAME_TAKEN -> "trash.failed.exists";
                        case Packets.FAIL_TOO_MANY -> "trash.failed.many";
                        default -> "trash.failed.notfound";
                    }, UiText.escapeFormat(name))));
        });

        receive(Packets.FEED, (client, handler, buf, sender) -> {
            var feed = Packets.readFeed(buf);
            client.execute(() -> ClientProjectCache.setFeed(feed));
        });

        receive(Packets.ACTION_FAILED, (client, handler, buf, sender) -> {
            int reason = buf.readVarInt();
            String name = buf.readString(Packets.MAX_STRING);
            client.execute(() -> InfoUtils.showGuiMessage(Message.MessageType.ERROR,
                    Lang.t(switch (reason) {
                        case Packets.FAIL_NAME_TAKEN -> "action.failed.exists";
                        case Packets.FAIL_TOO_MANY -> "action.failed.many";
                        case Packets.FAIL_BAD_NAME_PROJECT -> "action.failed.badname";
                        default -> "action.failed.notfound";
                    }, UiText.escapeFormat(name))));
        });

        receive(Packets.SURPLUS, (client, handler, buf, sender) -> {
            Packets.SurplusList list = Packets.readSurplus(buf);
            client.execute(() -> ClientProjectCache.setSurplus(list));
        });

        receive(Packets.SERVER_LIMITS, (client, handler, buf, sender) -> {
            var list = Packets.readServerLimits(buf);
            client.execute(() -> ClientExtras.setLimits(list));
        });
        // a Paper server cannot ask during the login: it asks once the channels are known, the answer is our version
        receive(Packets.HELLO, (client, handler, buf, sender) -> client.execute(() -> {
            PacketByteBuf out = PacketByteBufs.create();
            out.writeVarInt(dev.materialshare.common.ProtocolCheck.PROTOCOL_VERSION);
            dev.materialshare.McClientNet.send(Packets.HELLO, out);
        }));
        receive(Packets.ETA, (client, handler, buf, sender) -> {
            var list = Packets.readEta(buf);
            client.execute(() -> ClientExtras.setEta(list));
        });
        receive(Packets.RELEASE_RULES, (client, handler, buf, sender) -> {
            var rules = Packets.readReleaseRules(buf);
            client.execute(() -> ClientExtras.setRules(rules));
        });
        receive(Packets.POSITIONS, (client, handler, buf, sender) -> {
            var list = Packets.readPositions(buf);
            client.execute(() -> ClientExtras.setPositions(list));
        });
        receive(Packets.CHAT, (client, handler, buf, sender) -> {
            var line = Packets.readChat(buf);
            client.execute(() -> ProjectChatView.onChat(line));
        });
        receive(Packets.CHAT_LOG, (client, handler, buf, sender) -> {
            var log = Packets.readChatLog(buf);
            client.execute(() -> ProjectChatView.onLog(log));
        });
        receive(Packets.WELCOME, (client, handler, buf, sender) -> {
            var data = Packets.readWelcome(buf);
            client.execute(() -> ProjectChatView.onWelcome(data));
        });
        receive(Packets.TIMELINE, (client, handler, buf, sender) -> {
            var data = Packets.readTimeline(buf);
            client.execute(() -> ClientProjectCache.setTimeline(data));
        });

        receive(Packets.PLACED, (client, handler, buf, sender) -> {
            var data = Packets.readPlaced(buf);
            client.execute(() -> ClientProjectCache.setPlaced(data));
        });

        receive(Packets.TRADES, (client, handler, buf, sender) -> {
            var list = Packets.readTrades(buf);
            client.execute(() -> ClientProjectCache.setTrades(list));
        });

        receive(Packets.STORAGE, (client, handler, buf, sender) -> {
            Packets.StorageData data = Packets.readStorage(buf);
            client.execute(() -> ClientProjectCache.setStorage(data));
        });

        receive(Packets.WEB_LINK, (client, handler, buf, sender) -> {
            Packets.WebLink link = Packets.readWebLink(buf);
            client.execute(() -> ClientCommands.onWebLink(link));
        });

        receive(Packets.FOUND, (client, handler, buf, sender) -> {
            Packets.Found found = Packets.readFound(buf);
            client.execute(() -> Pickup.onFound(found));
        });

        receive(Packets.TASKS, (client, handler, buf, sender) -> {
            Packets.TaskList list = Packets.readTasks(buf);
            client.execute(() -> ClientProjectCache.setTasks(list));
        });
        receive(Packets.ZONES, (client, handler, buf, sender) -> {
            Packets.ZoneList list = Packets.readZones(buf);
            client.execute(() -> ClientProjectCache.setZones(list));
        });

        receive(Packets.ENDER, (client, handler, buf, sender) -> {
            Map<String, Integer> counts = Packets.readCounts(buf);
            client.execute(() -> ClientProjectCache.setEnder(counts));
        });

        receive(Packets.ACTIVITY, (client, handler, buf, sender) -> {
            Packets.ActivityData data = Packets.readActivity(buf);
            client.execute(() -> ClientProjectCache.setActivity(data));
        });

        receive(Packets.REMOVED_ITEMS, (client, handler, buf, sender) -> {
            Packets.RemovedList list = Packets.readRemoved(buf);
            client.execute(() -> ClientProjectCache.setRemoved(list));
        });

        receive(Packets.HISTORY, (client, handler, buf, sender) -> {
            Packets.HistoryReply reply = Packets.readHistory(buf);
            client.execute(() -> ClientProjectCache.setHistory(reply));
        });

        registerParts();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            PARTS.clear();
            ClientProjectCache.clear();
            Undo.clear();
        }));
    }

    /** Every receiver by channel, so a packet that came in pieces ({@link Packets#PART}) reaches its own. */
    private static final java.util.Map<String, dev.materialshare.McClientNet.Receiver> RECEIVERS = new java.util.HashMap<>();
    private static final dev.materialshare.common.Parts PARTS = new dev.materialshare.common.Parts();

    private static void receive(net.minecraft.util.Identifier channel, dev.materialshare.McClientNet.Receiver receiver) {
        RECEIVERS.put(channel.toString(), receiver);
        dev.materialshare.McClientNet.receive(channel, receiver);
    }

    /** A Paper server sends a packet longer than a plugin message may be in pieces: put together, it goes on as if whole. */
    private static void registerParts() {
        dev.materialshare.McClientNet.receive(Packets.PART, (client, handler, buf, sender) -> {
            dev.materialshare.common.Parts.Part part = Packets.readPart(buf);
            dev.materialshare.McClientNet.Receiver receiver = RECEIVERS.get(part.channel());
            if (receiver == null) {
                return;
            }
            PARTS.add(part).ifPresent(whole -> {
                PacketByteBuf packet = PacketByteBufs.create();
                packet.writeBytes(whole);
                receiver.receive(client, handler, packet, sender);
            });
        });
    }

    /** Items per CREATE packet; the server accepts at most 32767 bytes per client payload. */
    private static final int CREATE_CHUNK = 200;

    public static void sendCreate(String project, Map<String, Integer> required) {
        List<Map.Entry<String, Integer>> all = new ArrayList<>(required.entrySet());
        int from = 0;
        do {
            List<Map.Entry<String, Integer>> chunk = all.subList(from, Math.min(all.size(), from + CREATE_CHUNK));
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(project, Packets.MAX_STRING);
            buf.writeVarInt(chunk.size());
            for (Map.Entry<String, Integer> e : chunk) {
                buf.writeString(e.getKey(), Packets.MAX_STRING);
                buf.writeVarInt(e.getValue());
            }
            dev.materialshare.McClientNet.send(Packets.CREATE, buf);
            from += CREATE_CHUNK;
        } while (from < all.size());
    }

    /** Asks the server to add everyone from its usercache to the known players. */
    public static void requestPlayers() {
        dev.materialshare.McClientNet.send(Packets.REQUEST_PLAYERS, PacketByteBufs.create());
    }

    /** Asks the server to find a player by exact name and remember them. */
    public static void sendLookup(String name) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(name, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.LOOKUP_PLAYER, buf);
    }

    public static void sendItemInfo(String project, String itemId, boolean priority) {
        String substitute = ClientProjectCache.projects().stream().filter(p -> p.name().equals(project)).findFirst()
                .map(p -> p.items().get(itemId)).map(dev.materialshare.common.Entry::substitute).orElse("");
        sendItemInfo(project, itemId, priority, substitute);
    }

    public static void sendItemInfo(String project, String itemId, boolean priority, String substitute) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        buf.writeBoolean(priority);
        buf.writeString(dev.materialshare.common.Entry.cleanText(substitute), Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.SET_ITEM_INFO, buf);
    }

    /** Sets what each claimant of an item promises to collect (players not listed lose their promise). */
    public static void sendTargets(String project, String itemId, Map<UUID, Integer> targets) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeTargets(buf, project, itemId, targets);
        dev.materialshare.McClientNet.send(Packets.SET_TARGETS, buf);
    }

    public static void sendTransfer(String project, String itemId, UUID from, UUID to) {
        OwnActions.noteRelease(project, itemId, from);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        buf.writeUuid(from);
        buf.writeUuid(to);
        dev.materialshare.McClientNet.send(Packets.TRANSFER, buf);
    }

    public static void sendDelivered(String project, String itemId, UUID target, int n) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        buf.writeUuid(target);
        buf.writeVarInt(n);
        dev.materialshare.McClientNet.send(Packets.SET_DELIVERED, buf);
    }

    /** The player's own delivered counts for many items (chunked like the other bulk packets). */
    public static void sendBulkDelivered(String project, Map<String, Integer> counts) {
        sendCounts(Packets.BULK_DELIVERED, project, counts);
    }

    private static void sendCounts(net.minecraft.util.Identifier channel, String project, Map<String, Integer> counts) {
        List<Map.Entry<String, Integer>> all = new ArrayList<>(counts.entrySet());
        for (int from = 0; from < all.size(); from += Packets.BULK_CHUNK) {
            Map<String, Integer> chunk = new java.util.LinkedHashMap<>();
            all.subList(from, Math.min(all.size(), from + Packets.BULK_CHUNK)).forEach(e -> chunk.put(e.getKey(), e.getValue()));
            PacketByteBuf buf = PacketByteBufs.create();
            Packets.writeImport(buf, project, chunk);
            dev.materialshare.McClientNet.send(channel, buf);
        }
    }

    /** Takes everybody off every item of the project (the dialog that asks first lives in the tools screen). */
    public static void sendResetClaims(String project) {
        OwnActions.quietFor(5000);
        sendResetClaims(project, "");
    }

    /** Takes one player off every item of the project. */
    public static void sendResetPlayer(String project, UUID player) {
        OwnActions.quietFor(5000);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project);
        buf.writeString("");
        buf.writeBoolean(true);
        buf.writeUuid(player);
        dev.materialshare.McClientNet.send(Packets.RESET_CLAIMS, buf);
    }

    /** An empty item id means every item. */
    public static void sendResetClaims(String project, String itemId) {
        OwnActions.quietFor(5000);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project);
        buf.writeString(itemId);
        buf.writeBoolean(false);
        dev.materialshare.McClientNet.send(Packets.RESET_CLAIMS, buf);
    }

    public static void sendRestoreItem(String project, String itemId) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project);
        buf.writeString(itemId);
        dev.materialshare.McClientNet.send(Packets.RESTORE_ITEM, buf);
    }

    public static void sendRemoveItem(String project, String itemId) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.REMOVE_ITEM, buf);
    }

    public static void sendRename(String from, String to) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(from, Packets.MAX_STRING);
        buf.writeString(to, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.RENAME, buf);
    }

    public static void sendClone(String from, String to, boolean keepClaims) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(from, Packets.MAX_STRING);
        buf.writeString(to, Packets.MAX_STRING);
        buf.writeBoolean(keepClaims);
        dev.materialshare.McClientNet.send(Packets.CLONE, buf);
    }

    /** New required amounts after the design changed (sent in chunks, each one adds and changes items). */
    public static void sendUpdateRequired(String project, Map<String, Integer> required) {
        List<Map.Entry<String, Integer>> all = new ArrayList<>(required.entrySet());
        for (int from = 0; from < all.size() || from == 0; from += CREATE_CHUNK) {
            List<Map.Entry<String, Integer>> chunk = all.subList(Math.min(from, all.size()), Math.min(all.size(), from + CREATE_CHUNK));
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(project, Packets.MAX_STRING);
            buf.writeVarInt(chunk.size());
            for (Map.Entry<String, Integer> e : chunk) {
                buf.writeString(e.getKey(), Packets.MAX_STRING);
                buf.writeVarInt(e.getValue());
            }
            dev.materialshare.McClientNet.send(Packets.UPDATE_REQUIRED, buf);
            if (all.isEmpty()) {
                break;
            }
        }
    }

    public static void requestFeed() {
        dev.materialshare.McClientNet.send(Packets.FEED_REQUEST, PacketByteBufs.create());
    }

    public static void sendArchive(String project, boolean archived) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeBoolean(archived);
        dev.materialshare.McClientNet.send(Packets.SET_ARCHIVED, buf);
    }

    public static void sendTrashRestore(long id) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeLong(id);
        dev.materialshare.McClientNet.send(Packets.TRASH_RESTORE, buf);
    }

    public static void sendTrashPurge(long id) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeLong(id);
        dev.materialshare.McClientNet.send(Packets.TRASH_PURGE, buf);
    }

    public static void sendDelete(String project) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.DELETE, buf);
    }

    /** A claim made by the player: remembered so it can be undone. */
    public static void sendClaim(String project, String itemId, UUID target, boolean on) {
        Undo.recordClaim(project, itemId, target);
        sendClaimRaw(project, itemId, target, on);
    }

    public static void sendCollected(String project, String itemId, UUID target, int n) {
        Undo.recordCollected(project, itemId, target);
        sendCollectedRaw(project, itemId, target, n);
    }

    /** Gives items nobody has taken yet to players (one undo step; sent in chunks that fit the packet limit). */
    public static void sendBulk(String project, java.util.List<dev.materialshare.common.Assignments.Assignment> list) {
        if (list.isEmpty()) {
            return;
        }
        Undo.recordMany(list.stream().map(a -> Undo.before(project, a.itemId(), a.player())).toList());
        list.forEach(a -> OwnActions.noteClaim(project, a.itemId(), a.player()));
        for (int from = 0; from < list.size(); from += Packets.BULK_CHUNK) {
            PacketByteBuf buf = PacketByteBufs.create();
            Packets.writeBulk(buf, project, list.subList(from, Math.min(list.size(), from + Packets.BULK_CHUNK)));
            dev.materialshare.McClientNet.send(Packets.BULK_CLAIM, buf);
        }
    }

    /** The player's own collected counts for many items at once (inventory import). */
    static void sendImport(String project, Map<String, Integer> counts) {
        java.util.List<Map.Entry<String, Integer>> all = new ArrayList<>(counts.entrySet());
        for (int from = 0; from < all.size(); from += Packets.BULK_CHUNK) {
            Map<String, Integer> chunk = new java.util.LinkedHashMap<>();
            all.subList(from, Math.min(all.size(), from + Packets.BULK_CHUNK))
                    .forEach(e -> chunk.put(e.getKey(), e.getValue()));
            PacketByteBuf buf = PacketByteBufs.create();
            Packets.writeImport(buf, project, chunk);
            dev.materialshare.McClientNet.send(Packets.BULK_COLLECTED, buf);
        }
    }

    public static void sendNote(String project, String note) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(note, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.SET_NOTE, buf);
    }

    /** Offers {@code n} spare pieces of an item to the others (0 takes the offer back). */
    public static void sendSurplus(String project, String itemId, int n) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        buf.writeVarInt(n);
        dev.materialshare.McClientNet.send(Packets.SET_SURPLUS, buf);
    }

    /** Takes {@code n} pieces from somebody's offer. */
    public static void sendTakeSurplus(String project, String itemId, UUID from, int n) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        buf.writeUuid(from);
        buf.writeVarInt(n);
        dev.materialshare.McClientNet.send(Packets.TAKE_SURPLUS, buf);
    }

    /** Asks for the record of progress of a project (for the replay). */
    static void requestTimeline(String project) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.TIMELINE_REQUEST, buf);
    }

    /** What this client counted on the site: columns (chunk key to placed pieces), sent in parts. */
    static void sendPlaced(String project, Map<String, Map<String, Integer>> chunks) {
        java.util.List<Map.Entry<String, Map<String, Integer>>> all = new ArrayList<>(chunks.entrySet());
        for (int from = 0; from < all.size(); from += Packets.PLACED_CHUNK) {
            Map<String, Map<String, Integer>> part = new java.util.LinkedHashMap<>();
            all.subList(from, Math.min(all.size(), from + Packets.PLACED_CHUNK)).forEach(e -> part.put(e.getKey(), e.getValue()));
            PacketByteBuf buf = PacketByteBufs.create();
            Packets.writePlacedReport(buf, project, part);
            dev.materialshare.McClientNet.send(Packets.PLACED_REPORT, buf);
        }
    }

    /** Asks for the proposals of sharing between projects; those for {@code first} come at the top. */
    static void sendIdleDays(String project, int days) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeVarInt(days + 1);
        dev.materialshare.McClientNet.send(Packets.IDLE_DAYS, buf);
    }

    static void sendDeadline(String project, String item, java.util.UUID who, long at) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(item, Packets.MAX_STRING);
        buf.writeUuid(who);
        buf.writeVarLong(at);
        dev.materialshare.McClientNet.send(Packets.DEADLINE, buf);
    }

    static void sendWatchPositions(boolean on) {
        if (!dev.materialshare.McClientNet.canSend(Packets.WATCH_POSITIONS)) {
            return;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(on);
        dev.materialshare.McClientNet.send(Packets.WATCH_POSITIONS, buf);
    }

    static void sendChat(String project, String text) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(text, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.CHAT_SEND, buf);
    }

    static void requestChatLog(String project) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.CHAT_LOG_REQUEST, buf);
    }

    public static void requestTrades(String first) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(first == null ? "" : first, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.TRADE_REQUEST, buf);
    }

    /** Takes up to {@code n} pieces of a proposal for the project that misses them. */
    public static void sendTradeTake(dev.materialshare.common.Trade.Proposal p, int n) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeTradeTake(buf, new Packets.TradeTake(p.from(), p.itemId(), p.source(), p.to(), n));
        dev.materialshare.McClientNet.send(Packets.TRADE_TAKE, buf);
    }

    public static void sendStorageAdd(String project, dev.materialshare.common.Area area) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeAreaAdd(buf, project, area);
        dev.materialshare.McClientNet.send(Packets.STORAGE_ADD, buf);
    }

    public static void sendStorageRemove(String project, int index) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeVarInt(index);
        dev.materialshare.McClientNet.send(Packets.STORAGE_REMOVE, buf);
    }

    static void sendFind(String project, String itemId) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.FIND, buf);
    }

    static void sendTake(String project, Map<String, Integer> counts) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeImport(buf, project, counts);
        dev.materialshare.McClientNet.send(Packets.TAKE, buf);
    }

    /** A new work plan, in parts that fit the packet limit. */
    static void sendTasks(String project, java.util.List<dev.materialshare.common.Task> cards) {
        for (Packets.TaskPart part : Packets.taskParts(project, cards)) {
            PacketByteBuf buf = PacketByteBufs.create();
            Packets.writeTaskPart(buf, part);
            dev.materialshare.McClientNet.send(Packets.TASKS_SET, buf);
        }
    }

    /** Gives a card to a player (null: to nobody). */
    static void sendTaskAssign(String project, String key, java.util.UUID who) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeTaskEdit(buf, new Packets.TaskEdit(project, key, Packets.TASK_ASSIGN, who, null));
        dev.materialshare.McClientNet.send(Packets.TASK_EDIT, buf);
    }

    static void sendTaskState(String project, String key, dev.materialshare.common.Task.State state) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeTaskEdit(buf, new Packets.TaskEdit(project, key, Packets.TASK_STATE, null, state));
        dev.materialshare.McClientNet.send(Packets.TASK_EDIT, buf);
    }

    static void sendZoneAdd(String project, dev.materialshare.common.Zone zone) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeZoneAdd(buf, project, zone);
        dev.materialshare.McClientNet.send(Packets.ZONE_ADD, buf);
    }

    /** Puts a player on (or off) placing a zone. */
    static void sendZoneBuilder(String project, String zone, java.util.UUID who, boolean on) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeZoneBuilder(buf, new Packets.ZoneBuilder(project, zone, who, on));
        dev.materialshare.McClientNet.send(Packets.ZONE_BUILDER, buf);
    }

    /** Sets what a storage chest is meant for (an empty list forgets it). */
    static void sendChestItems(String project, String key, java.util.List<String> items) {
        PacketByteBuf buf = PacketByteBufs.create();
        Packets.writeChestItems(buf, new Packets.ChestItems(project, key, items));
        dev.materialshare.McClientNet.send(Packets.CHEST_ITEMS, buf);
    }

    /** Puts what the open storage chest is meant for from your inventory into it. */
    static void sendDeposit(String project) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.DEPOSIT, buf);
    }

    static void sendZoneRemove(String project, String zone) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(zone, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.ZONE_REMOVE, buf);
    }

    static void requestActivity(String project) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.ACTIVITY_REQUEST, buf);
    }

    public static void requestHistory(String project) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        dev.materialshare.McClientNet.send(Packets.HISTORY_REQUEST, buf);
    }

    static void sendClaimRaw(String project, String itemId, UUID target, boolean on) {
        if (on) {
            OwnActions.noteClaim(project, itemId, target);
        } else {
            OwnActions.noteRelease(project, itemId, target);
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        buf.writeUuid(target);
        buf.writeBoolean(on);
        dev.materialshare.McClientNet.send(Packets.CLAIM, buf);
    }

    static void sendCollectedRaw(String project, String itemId, UUID target, int n) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(project, Packets.MAX_STRING);
        buf.writeString(itemId, Packets.MAX_STRING);
        buf.writeUuid(target);
        buf.writeVarInt(n);
        dev.materialshare.McClientNet.send(Packets.SET_COLLECTED, buf);
    }
}
