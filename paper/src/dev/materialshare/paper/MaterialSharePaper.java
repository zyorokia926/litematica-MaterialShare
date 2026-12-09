package dev.materialshare.paper;

import dev.materialshare.common.Assignments;
import dev.materialshare.common.Entry;
import dev.materialshare.common.Eta;
import dev.materialshare.common.History;
import dev.materialshare.common.Packets;
import dev.materialshare.common.Parts;
import dev.materialshare.common.Project;
import dev.materialshare.common.ProjectChat;
import dev.materialshare.common.ProjectRegistry;
import dev.materialshare.common.ProtocolCheck;
import dev.materialshare.common.Release;
import dev.materialshare.common.Timeline;
import dev.materialshare.common.Welcome;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import dev.materialshare.paper.mc.PacketByteBuf;
import dev.materialshare.paper.mc.Identifier;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

/**
 * MaterialShare on a Paper server: keeps the shared projects (assignments, counts, history, notes, spare items, work
 * cards, chat) and relays them between the players who have the mod, through plugin messages on the mod's own
 * channels and with the mod's own packet code. What needs the world (storage boxes, placed counts, the web page, chests)
 * is not there; the plugin tells the clients so ({@link Packets#SERVER_LIMITS}).
 */
public final class MaterialSharePaper extends JavaPlugin implements Listener, PluginMessageListener {
    /** Bukkit refuses plugin messages longer than this. */
    private static final int MAX_MESSAGE = 32766;
    /** 1 = projects, history, spare items, work cards, chat; 2 = also deleted items, progress records, release rules,
     * when each player was last seen, the trash. */
    private static final int SAVE_VERSION = 2;
    /** At most this many progress records are kept for projects that are gone. */
    private static final int MAX_TIMELINES = 64;

    private final ProjectRegistry registry = new ProjectRegistry();
    private final Map<UUID, String> names = new LinkedHashMap<>();
    private final ProjectChat chat = new ProjectChat();
    private final Map<String, Handler> handlers = new HashMap<>();
    private final Map<UUID, Long> lastChat = new HashMap<>();
    private final Map<UUID, List<dev.materialshare.common.Task>> pendingTasks = new HashMap<>();
    private final Map<UUID, String> pendingTasksProject = new HashMap<>();
    private boolean dirty;
    /** The progress records (for the finish estimate and the summary for who comes back), by project. */
    private final Map<String, Timeline> timelines = new LinkedHashMap<>();
    /** Release rules: days without activity per project (absent = the server's setting), deadlines per item and person. */
    private final Map<String, Integer> idleDays = new HashMap<>();
    private final Map<String, Map<String, Long>> deadlines = new HashMap<>();
    private final Map<UUID, Long> lastSeen = new HashMap<>();
    private final Map<String, Eta.Guess> lastEta = new LinkedHashMap<>();
    /** Players with the 3D preview open, who get where the others are every second. */
    private final java.util.Set<UUID> watchers = new java.util.HashSet<>();
    private final Map<String, Long> lastAsked = new HashMap<>();
    private final Map<UUID, PendingWelcome> pendingWelcome = new HashMap<>();
    private int releaseIdleDays;
    private int partId;
    private long seconds;

    private record PendingWelcome(long away, List<Welcome.Line> lines) {
    }

    private interface Handler {
        void handle(Player player, PacketByteBuf buf);
    }

    @Override
    public void onEnable() {
        getConfig().addDefault("releaseIdleDays", 0);
        getConfig().options().copyDefaults(true);
        saveConfig();
        releaseIdleDays = Math.max(0, Math.min(365, getConfig().getInt("releaseIdleDays", 0)));
        load();
        for (Identifier channel : channels()) {
            String name = channel.toString();
            getServer().getMessenger().registerOutgoingPluginChannel(this, name);
            getServer().getMessenger().registerIncomingPluginChannel(this, name, this);
        }
        registerHandlers();
        getServer().getPluginManager().registerEvents(this, this);
        // save every minute when something changed (and on stop)
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (dirty) {
                save();
            }
        }, 1200L, 1200L);
        Bukkit.getScheduler().runTaskTimer(this, this::everySecond, 20L, 20L);
        getLogger().info("MaterialShare relay is on: " + registry.all().size() + " projects.");
    }

    @Override
    public void onDisable() {
        save();
    }

    /** Every channel the mod uses: the static Identifier fields of Packets. */
    static List<Identifier> channels() {
        List<Identifier> out = new ArrayList<>();
        for (Field f : Packets.class.getFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == Identifier.class) {
                try {
                    out.add((Identifier) f.get(null));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return out;
    }

    // ---- sending ----

    private void send(Player player, Identifier channel, Consumer<PacketByteBuf> writer) {
        PacketByteBuf buf = new PacketByteBuf();
        writer.accept(buf);
        byte[] bytes = buf.toBytes();
        if (!player.getListeningPluginChannels().contains(channel.toString())) {
            return;
        }
        if (bytes.length <= MAX_MESSAGE) {
            player.sendPluginMessage(this, channel.toString(), bytes);
            return;
        }
        // too long for one plugin message: in pieces, which the client puts together again (protocol 26)
        List<byte[]> pieces = Parts.split(bytes);
        if (pieces.isEmpty() || !player.getListeningPluginChannels().contains(Packets.PART.toString())) {
            getLogger().warning("Not sent (too big, " + bytes.length + " bytes): " + channel);
            return;
        }
        int id = ++partId;
        for (int i = 0; i < pieces.size(); i++) {
            PacketByteBuf part = new PacketByteBuf();
            Packets.writePart(part, new Parts.Part(channel.toString(), id, i, pieces.size(), pieces.get(i)));
            player.sendPluginMessage(this, Packets.PART.toString(), part.toBytes());
        }
    }

    private void broadcast(Identifier channel, Consumer<PacketByteBuf> writer) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            send(p, channel, writer);
        }
    }

    private void broadcastProject(Project project) {
        broadcast(Packets.PROJECT_CHANGED, out -> Packets.writeProject(out, project));
        if (!project.removed().isEmpty()) {
            broadcastRemoved(project);
        }
        if (!project.surplus().isEmpty()) {
            broadcast(Packets.SURPLUS, out -> Packets.writeSurplus(out, project));
        }
    }

    private void broadcastRemoved(Project project) {
        broadcast(Packets.REMOVED_ITEMS, out -> Packets.writeRemoved(out, project));
    }

    private void broadcastTasks(Project project) {
        broadcast(Packets.TASKS, out -> Packets.writeTasks(out, project));
    }

    private void broadcastItem(Project project, String itemId) {
        broadcast(Packets.ITEM_CHANGED, out -> Packets.writeItem(out, project.name(), itemId, project.items().get(itemId)));
    }

    private void broadcastTrash() {
        broadcast(Packets.TRASH_LIST, out -> Packets.writeTrash(out, registry.trashed()));
    }

    private void record(Project project, UUID actor, History.Kind kind, String itemId, UUID target, int value) {
        long now = System.currentTimeMillis();
        project.history().add(new History.Event(now, actor, kind, itemId, target, value));
        project.touch(actor, now);
        dirty = true;
    }

    // ---- joining ----

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        names.put(player.getUniqueId(), player.getName());
        dirty = true;
        // a player who was away for a while is told what happened meanwhile (sent with everything else)
        Long seen = lastSeen.get(player.getUniqueId());
        long now = System.currentTimeMillis();
        if (seen != null && now - seen >= Welcome.MIN_AWAY_MS) {
            List<Welcome.Line> lines = Welcome.of(registry.all(), timelines::get, player.getUniqueId(), seen);
            if (!lines.isEmpty()) {
                pendingWelcome.put(player.getUniqueId(), new PendingWelcome(now - seen, lines));
            }
        }
        // the joining player's channels may not be known yet: onRegister sends them everything then
        if (player.getListeningPluginChannels().contains(Packets.PROJECT_CHANGED.toString())) {
            sendAll(player);
        }
        broadcast(Packets.PLAYER_NAMES, out -> Packets.writeNames(out, names));
    }

    /** The client tells its channels (often after the join): send everything once the project channel is known. */
    @EventHandler
    public void onRegister(org.bukkit.event.player.PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(Packets.PROJECT_CHANGED.toString())) {
            // a tick later: the other channels of the same registration (part, hello) are known by then
            Player player = event.getPlayer();
            Bukkit.getScheduler().runTask(this, () -> {
                if (player.isOnline()) {
                    sendAll(player);
                }
            });
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        lastSeen.put(id, System.currentTimeMillis());
        dirty = true;
        watchers.remove(id);
        pendingWelcome.remove(id);
        lastAsked.keySet().removeIf(k -> k.endsWith(id.toString()));
        lastChat.remove(id);
        pendingTasks.remove(id);
        pendingTasksProject.remove(id);
    }

    private void sendAll(Player player) {
        send(player, Packets.SERVER_LIMITS, out -> Packets.writeServerLimits(out, Packets.PAPER_LIMITS));
        send(player, Packets.SNAPSHOT, out -> out.writeVarInt(0));
        for (Project project : registry.all()) {
            send(player, Packets.PROJECT_CHANGED, out -> Packets.writeProject(out, project));
            if (!project.removed().isEmpty()) {
                send(player, Packets.REMOVED_ITEMS, out -> Packets.writeRemoved(out, project));
            }
            if (!project.surplus().isEmpty()) {
                send(player, Packets.SURPLUS, out -> Packets.writeSurplus(out, project));
            }
            if (!project.tasks().isEmpty()) {
                send(player, Packets.TASKS, out -> Packets.writeTasks(out, project));
            }
        }
        send(player, Packets.TRASH_LIST, out -> Packets.writeTrash(out, registry.trashed()));
        send(player, Packets.PLAYER_NAMES, out -> Packets.writeNames(out, names));
        if (!lastEta.isEmpty()) {
            send(player, Packets.ETA, out -> Packets.writeEta(out, etaList()));
        }
        for (Project project : registry.all()) {
            if (idleDays.containsKey(project.name()) || deadlines.containsKey(project.name()) || releaseIdleDays > 0) {
                send(player, Packets.RELEASE_RULES, out -> Packets.writeReleaseRules(out, rulesOf(project)));
            }
        }
        PendingWelcome welcome = pendingWelcome.remove(player.getUniqueId());
        if (welcome != null) {
            send(player, Packets.WELCOME, out -> Packets.writeWelcome(out, welcome.away(), welcome.lines()));
        }
        // the version check: a Paper server cannot ask during the login as a Fabric server does, so it asks once the
        // client's channels are known (a second later, when all of them are)
        Bukkit.getScheduler().runTaskLater(this, () -> askVersion(player), 20L);
    }

    /** A client of the mod that does not know the question is older than protocol 26: it cannot work with this server. */
    private void askVersion(Player player) {
        if (!player.isOnline()) {
            return;
        }
        if (player.getListeningPluginChannels().contains(Packets.HELLO.toString())) {
            send(player, Packets.HELLO, out -> out.writeVarInt(ProtocolCheck.PROTOCOL_VERSION));
        } else {
            ProtocolCheck.problem(ProtocolCheck.PROTOCOL_VERSION, ProtocolCheck.UNKNOWN)
                    .ifPresent(message -> player.kick(net.kyori.adventure.text.Component.text(message)));
        }
    }

    // ---- receiving ----

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        Handler handler = handlers.get(channel);
        if (handler == null) {
            return;
        }
        try {
            handler.handle(player, new PacketByteBuf(message));
        } catch (RuntimeException e) {
            getLogger().warning("Bad packet on " + channel + " from " + player.getName() + ": " + e);
        }
    }

    private void on(Identifier channel, Handler handler) {
        handlers.put(channel.toString(), handler);
    }

    private void registerHandlers() {
        on(Packets.CREATE, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int n = Math.min(buf.readVarInt(), Project.MAX_ITEMS);
            Map<String, Integer> required = new HashMap<>();
            for (int i = 0; i < n; i++) {
                required.put(buf.readString(Packets.MAX_STRING), buf.readVarInt());
            }
            if (!ProjectRegistry.isValidName(name)) {
                createFailed(player, name, Packets.FAIL_BAD_NAME);
                return;
            }
            if (!registry.canCreate(name, ProjectRegistry.MAX_PROJECTS)) {
                createFailed(player, name, Packets.FAIL_TOO_MANY);
                return;
            }
            boolean isNew = registry.get(name).isEmpty();
            Project project = registry.getOrCreate(name);
            project.merge(required);
            if (isNew) {
                record(project, player.getUniqueId(), History.Kind.CREATED, "", null, project.items().size());
            }
            dirty = true;
            broadcastProject(project);
        });
        on(Packets.DELETE, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            ProjectRegistry.TrashResult result = registry.moveToTrash(name, player.getUniqueId(), System.currentTimeMillis());
            if (result == ProjectRegistry.TrashResult.OK) {
                dirty = true;
                broadcast(Packets.PROJECT_DELETED, out -> out.writeString(name, Packets.MAX_STRING));
                broadcastTrash();
            } else {
                trashFailed(player, name, failReason(result));
            }
        });
        on(Packets.TRASH_RESTORE, (player, buf) -> {
            long id = buf.readLong();
            String name = registry.trashed().stream().filter(t -> t.id() == id).map(t -> t.project().name()).findFirst().orElse("");
            ProjectRegistry.TrashResult result = registry.restore(id);
            if (result == ProjectRegistry.TrashResult.OK) {
                registry.get(name).ifPresent(project -> {
                    record(project, player.getUniqueId(), History.Kind.RESTORED, "", null, 0);
                    broadcastProject(project);
                });
                dirty = true;
                broadcastTrash();
            } else {
                trashFailed(player, name, failReason(result));
            }
        });
        on(Packets.TRASH_PURGE, (player, buf) -> {
            if (registry.purge(buf.readLong())) {
                dirty = true;
                broadcastTrash();
            }
        });
        on(Packets.SET_ITEM_INFO, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            boolean priority = buf.readBoolean();
            String substitute = Entry.cleanText(buf.readString(Packets.MAX_STRING));
            registry.get(name).ifPresent(project -> {
                Entry entry = project.items().get(itemId);
                if (entry != null && (entry.priority() != priority || !entry.substitute().equals(substitute))) {
                    entry.setPriority(priority);
                    entry.setSubstitute(substitute);
                    record(project, player.getUniqueId(), History.Kind.ITEM_INFO, itemId, null, priority ? 1 : 0);
                    broadcastItem(project, itemId);
                }
            });
        });
        on(Packets.SET_ARCHIVED, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            boolean archived = buf.readBoolean();
            registry.get(name).ifPresent(project -> {
                if (project.archived() != archived) {
                    project.setArchived(archived);
                    record(project, player.getUniqueId(), History.Kind.ARCHIVE, "", null, archived ? 1 : 0);
                    broadcastProject(project);
                }
            });
        });
        on(Packets.CLAIM, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID target = buf.readUuid();
            boolean on = buf.readBoolean();
            edit(player, name, target, itemId, p -> p.setClaim(target, itemId, on), on ? History.Kind.CLAIM : History.Kind.UNCLAIM, 0);
        });
        on(Packets.SET_COLLECTED, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID target = buf.readUuid();
            int n = buf.readVarInt();
            edit(player, name, target, itemId, p -> p.setCollected(target, itemId, n), History.Kind.COLLECTED, n);
        });
        on(Packets.BULK_CLAIM, (player, buf) -> {
            Packets.Bulk bulk = Packets.readBulk(buf);
            registry.get(bulk.project()).ifPresent(project -> {
                List<String> changed = new ArrayList<>();
                for (Assignments.Assignment a : bulk.assignments()) {
                    Entry item = project.items().get(a.itemId());
                    if (item != null && item.claims().isEmpty() && names.containsKey(a.player())
                            && project.setClaim(a.player(), a.itemId(), true)) {
                        changed.add(a.itemId());
                    }
                }
                many(player, project, changed, History.Kind.BULK);
            });
        });
        on(Packets.BULK_COLLECTED, (player, buf) -> {
            Packets.Import imported = Packets.readImport(buf);
            registry.get(imported.project()).ifPresent(project -> {
                List<String> changed = new ArrayList<>();
                imported.counts().forEach((itemId, n) -> {
                    if (project.setCollected(player.getUniqueId(), itemId, n)) {
                        changed.add(itemId);
                    }
                });
                many(player, project, changed, History.Kind.IMPORT);
            });
        });
        on(Packets.SET_NOTE, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String note = Project.cleanNote(buf.readString(Packets.MAX_STRING));
            registry.get(name).ifPresent(project -> {
                if (!note.equals(project.note())) {
                    project.setNote(note);
                    record(project, player.getUniqueId(), History.Kind.NOTE, "", null, note.length());
                    broadcastProject(project);
                }
            });
        });
        on(Packets.SET_SURPLUS, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            int n = buf.readVarInt();
            registry.get(name).ifPresent(project -> {
                if (project.setSurplus(player.getUniqueId(), itemId, n)) {
                    int shown = project.surplus().getOrDefault(itemId, Map.of()).getOrDefault(player.getUniqueId(), 0);
                    record(project, player.getUniqueId(), History.Kind.SURPLUS, itemId, null, shown);
                    broadcast(Packets.SURPLUS, out -> Packets.writeSurplus(out, project));
                }
            });
        });
        on(Packets.TAKE_SURPLUS, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID from = buf.readUuid();
            int n = buf.readVarInt();
            registry.get(name).ifPresent(project -> {
                int taken = project.takeSurplus(from, itemId, n);
                if (taken > 0) {
                    record(project, player.getUniqueId(), History.Kind.SURPLUS_TAKEN, itemId, from, taken);
                    broadcast(Packets.SURPLUS, out -> Packets.writeSurplus(out, project));
                }
            });
        });
        on(Packets.HISTORY_REQUEST, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            registry.get(name).ifPresent(project -> send(player, Packets.HISTORY,
                    out -> Packets.writeHistory(out, project.name(), project.history().latestFirst())));
        });
        on(Packets.REQUEST_PLAYERS, (player, buf) -> {
            Map<UUID, String> all = new LinkedHashMap<>(names);
            for (OfflinePlayer p : Bukkit.getOfflinePlayers()) {
                if (p.getName() != null && all.size() < 2000) {
                    all.putIfAbsent(p.getUniqueId(), p.getName());
                }
            }
            send(player, Packets.PLAYER_NAMES, out -> Packets.writeNames(out, all));
        });
        on(Packets.LOOKUP_PLAYER, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            OfflinePlayer found = null;
            for (OfflinePlayer p : Bukkit.getOfflinePlayers()) {
                if (name.equalsIgnoreCase(p.getName())) {
                    found = p;
                    break;
                }
            }
            boolean ok = found != null;
            if (ok) {
                names.put(found.getUniqueId(), found.getName());
                dirty = true;
                broadcast(Packets.PLAYER_NAMES, out -> Packets.writeNames(out, names));
            }
            send(player, Packets.LOOKUP_RESULT, out -> {
                out.writeString(name, Packets.MAX_STRING);
                out.writeBoolean(ok);
            });
        });
        on(Packets.TASKS_SET, (player, buf) -> {
            Packets.TaskPart part = Packets.readTaskPart(buf);
            UUID who = player.getUniqueId();
            if (part.first() || !part.project().equals(pendingTasksProject.get(who))) {
                if (!part.first()) {
                    pendingTasks.remove(who);
                    pendingTasksProject.remove(who);
                    return;
                }
                pendingTasks.put(who, new ArrayList<>());
                pendingTasksProject.put(who, part.project());
            }
            List<dev.materialshare.common.Task> cards = pendingTasks.get(who);
            for (dev.materialshare.common.Task t : part.cards()) {
                if (cards.size() < dev.materialshare.common.Tasks.MAX) {
                    cards.add(t);
                }
            }
            if (!part.last()) {
                return;
            }
            pendingTasks.remove(who);
            pendingTasksProject.remove(who);
            registry.get(part.project()).ifPresent(project -> {
                project.tasks().replace(cards);
                project.touch(who, System.currentTimeMillis());
                dirty = true;
                broadcast(Packets.TASKS, out -> Packets.writeTasks(out, project));
            });
        });
        on(Packets.TASK_EDIT, (player, buf) -> {
            Packets.TaskEdit edit = Packets.readTaskEdit(buf);
            registry.get(edit.project()).ifPresent(project -> {
                boolean changed = edit.what() == Packets.TASK_ASSIGN ? project.tasks().assign(edit.key(), edit.player())
                        : project.tasks().setState(edit.key(), edit.state());
                if (changed) {
                    project.touch(player.getUniqueId(), System.currentTimeMillis());
                    dirty = true;
                    broadcast(Packets.TASKS, out -> Packets.writeTasks(out, project));
                }
            });
        });
        on(Packets.CHAT_SEND, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String text = ProjectChat.clean(buf.readString(Packets.MAX_STRING));
            long now = System.currentTimeMillis();
            Long last = lastChat.get(player.getUniqueId());
            if (text.isEmpty() || (last != null && now - last < 1000) || registry.get(name).isEmpty()) {
                return;
            }
            lastChat.put(player.getUniqueId(), now);
            ProjectChat.Message message = new ProjectChat.Message(now, player.getUniqueId(), text);
            chat.add(name, message);
            dirty = true;
            broadcast(Packets.CHAT, out -> Packets.writeChat(out, name, message));
        });
        on(Packets.CHAT_LOG_REQUEST, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            send(player, Packets.CHAT_LOG, out -> Packets.writeChatLog(out, name, chat.of(name)));
        });
        on(Packets.HELLO, (player, buf) -> {
            int client = buf.readableBytes() > 0 ? buf.readVarInt() : ProtocolCheck.UNKNOWN;
            ProtocolCheck.problem(ProtocolCheck.PROTOCOL_VERSION, client)
                    .ifPresent(message -> player.kick(net.kyori.adventure.text.Component.text(message)));
        });
        registerItemHandlers();
        registerRuleHandlers();
    }

    /** Deleted items, resets, names, copies, promised amounts, handing over, new required amounts, activity, the feed. */
    private void registerItemHandlers() {
        on(Packets.REMOVE_ITEM, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            registry.get(name).ifPresent(project -> {
                if (project.removeItem(itemId)) {
                    record(project, player.getUniqueId(), History.Kind.ITEM_REMOVED, itemId, null, 0);
                    broadcastProject(project);
                    broadcastRemoved(project);
                }
            });
        });
        on(Packets.RESTORE_ITEM, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            registry.get(name).ifPresent(project -> {
                if (project.restoreItem(itemId)) {
                    record(project, player.getUniqueId(), History.Kind.ITEM_RESTORED, itemId, null, 0);
                    broadcastProject(project);
                    broadcastRemoved(project);
                }
            });
        });
        on(Packets.RESET_CLAIMS, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID who = buf.readBoolean() ? buf.readUuid() : null;
            registry.get(name).ifPresent(project -> {
                if (who != null || itemId.isEmpty()) {
                    int changed = who != null ? project.clearPlayer(who) : project.clearAllAssignments();
                    if (changed > 0) {
                        record(project, player.getUniqueId(), History.Kind.RESET_CLAIMS, "", who, changed);
                        broadcastProject(project);
                    }
                    return;
                }
                Entry item = project.items().get(itemId);
                if (item != null && item.clearAssignments()) {
                    record(project, player.getUniqueId(), History.Kind.RESET_CLAIMS, itemId, null, 1);
                    broadcastItem(project, itemId);
                }
            });
        });
        on(Packets.RENAME, (player, buf) -> {
            String from = buf.readString(Packets.MAX_STRING);
            String to = buf.readString(Packets.MAX_STRING);
            ProjectRegistry.Change result = registry.rename(from, to);
            if (result != ProjectRegistry.Change.OK) {
                actionFailed(player, to, changeReason(result));
                return;
            }
            registry.get(to).ifPresent(project -> {
                record(project, player.getUniqueId(), History.Kind.RENAMED, "", null, 0);
                broadcast(Packets.PROJECT_DELETED, out -> out.writeString(from, Packets.MAX_STRING));
                broadcastProject(project);
                if (!project.tasks().isEmpty()) {
                    broadcastTasks(project);
                }
            });
        });
        on(Packets.CLONE, (player, buf) -> {
            String from = buf.readString(Packets.MAX_STRING);
            String to = buf.readString(Packets.MAX_STRING);
            boolean keepClaims = buf.readBoolean();
            ProjectRegistry.Change result = registry.copy(from, to, keepClaims);
            if (result != ProjectRegistry.Change.OK) {
                actionFailed(player, to, changeReason(result));
                return;
            }
            registry.get(to).ifPresent(project -> {
                record(project, player.getUniqueId(), History.Kind.CLONED, "", null, project.items().size());
                broadcastProject(project);
                if (!project.tasks().isEmpty()) {
                    broadcastTasks(project);
                }
            });
        });
        on(Packets.SET_TARGETS, (player, buf) -> {
            Packets.Targets targets = Packets.readTargets(buf);
            registry.get(targets.project()).ifPresent(project -> {
                Entry entry = project.items().get(targets.itemId());
                if (entry == null) {
                    return;
                }
                boolean changed = false;
                for (UUID who : new ArrayList<>(entry.targets().keySet())) {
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
                    record(project, player.getUniqueId(), History.Kind.TARGET, targets.itemId(), single, value);
                    broadcastItem(project, targets.itemId());
                }
            });
        });
        on(Packets.TRANSFER, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String itemId = buf.readString(Packets.MAX_STRING);
            UUID from = buf.readUuid();
            UUID to = buf.readUuid();
            if (!names.containsKey(to)) {
                player.sendActionBar(net.kyori.adventure.text.Component.translatable("litematica_materialshare.unknown.player"));
                return;
            }
            registry.get(name).ifPresent(project -> {
                if (project.transfer(itemId, from, to)) {
                    record(project, player.getUniqueId(), History.Kind.TRANSFER, itemId, to, 0);
                    broadcastItem(project, itemId);
                }
            });
        });
        on(Packets.UPDATE_REQUIRED, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int n = Math.min(buf.readVarInt(), Project.MAX_ITEMS);
            Map<String, Integer> required = new HashMap<>();
            for (int i = 0; i < n; i++) {
                required.put(buf.readString(Packets.MAX_STRING), buf.readVarInt());
            }
            registry.get(name).ifPresent(project -> {
                Project.Update update = project.updateRequired(required);
                if (update.added() + update.changed() > 0) {
                    record(project, player.getUniqueId(), History.Kind.UPDATED, "", null, update.added() + update.changed());
                    broadcastProject(project);
                }
            });
        });
        on(Packets.ACTIVITY_REQUEST, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            if (!tooSoon(player, "activity", 1000)) {
                registry.get(name).ifPresent(project -> send(player, Packets.ACTIVITY, out -> Packets.writeActivity(out, project)));
            }
        });
        on(Packets.FEED_REQUEST, (player, buf) -> {
            if (tooSoon(player, "feed", 2000)) {
                return;
            }
            List<Packets.FeedEntry> all = new ArrayList<>();
            for (Project p : registry.all()) {
                for (History.Event e : p.history().events()) {
                    all.add(new Packets.FeedEntry(p.name(), e));
                }
            }
            all.sort((a, b) -> Long.compare(b.event().time(), a.event().time()));
            List<Packets.FeedEntry> latest = all.subList(0, Math.min(all.size(), Packets.FEED_MAX));
            send(player, Packets.FEED, out -> Packets.writeFeed(out, latest));
        });
    }

    /** Release rules (days without activity, deadlines) and where the others are (for the 3D preview). */
    private void registerRuleHandlers() {
        on(Packets.IDLE_DAYS, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            int days = Math.max(-1, Math.min(365, buf.readVarInt() - 1));
            registry.get(name).ifPresent(project -> {
                if (days < 0) {
                    idleDays.remove(name);
                } else {
                    idleDays.put(name, days);
                }
                dirty = true;
                broadcastRules(project);
            });
        });
        on(Packets.DEADLINE, (player, buf) -> {
            String name = buf.readString(Packets.MAX_STRING);
            String item = buf.readString(Packets.MAX_STRING);
            UUID who = buf.readUuid();
            long at = buf.readVarLong();
            registry.get(name).ifPresent(project -> {
                Entry entry = project.items().get(item);
                if (entry == null || !entry.claims().containsKey(who)) {
                    return;
                }
                Map<String, Long> map = deadlines.computeIfAbsent(name, k -> new LinkedHashMap<>());
                if (at <= 0) {
                    map.remove(Release.key(item, who));
                } else if (map.size() < Project.MAX_ITEMS) {
                    map.put(Release.key(item, who), at);
                }
                dirty = true;
                broadcastRules(project);
            });
        });
        on(Packets.WATCH_POSITIONS, (player, buf) -> {
            if (buf.readBoolean()) {
                watchers.add(player.getUniqueId());
            } else {
                watchers.remove(player.getUniqueId());
            }
        });
    }

    /** True (and nothing to do) when the player asked for the same thing less than {@code ms} ago. */
    private boolean tooSoon(Player player, String what, long ms) {
        long now = System.currentTimeMillis();
        Long last = lastAsked.put(what + player.getUniqueId(), now);
        if (last != null && now - last < ms) {
            lastAsked.put(what + player.getUniqueId(), last);
            return true;
        }
        return false;
    }

    private void actionFailed(Player player, String name, int reason) {
        send(player, Packets.ACTION_FAILED, out -> {
            out.writeVarInt(reason);
            out.writeString(name.length() > Packets.MAX_STRING ? name.substring(0, Packets.MAX_STRING) : name, Packets.MAX_STRING);
        });
    }

    private static int changeReason(ProjectRegistry.Change change) {
        return switch (change) {
            case NAME_TAKEN -> Packets.FAIL_NAME_TAKEN;
            case TOO_MANY -> Packets.FAIL_TOO_MANY;
            case BAD_NAME -> Packets.FAIL_BAD_NAME_PROJECT;
            default -> Packets.FAIL_NOT_FOUND;
        };
    }

    // ---- every second: progress records, where the others are; every minute: finish estimates, releases ----

    private void everySecond() {
        seconds++;
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Project project : registry.all()) {
            if (!project.archived()) {
                changed |= timelines.computeIfAbsent(project.name(), k -> new Timeline()).sample(project, now);
            }
        }
        if (changed) {
            var it = timelines.keySet().iterator();
            while (timelines.size() > MAX_TIMELINES && it.hasNext()) {
                if (registry.get(it.next()).isEmpty()) {
                    it.remove();
                }
            }
            dirty = true;
        }
        if (!watchers.isEmpty()) {
            sendPositions();
        }
        if (seconds % 60 == 1) {
            updateEta(now);
            releaseStale(now);
        }
    }

    private List<Packets.EtaEntry> etaList() {
        List<Packets.EtaEntry> out = new ArrayList<>();
        lastEta.forEach((name, guess) -> out.add(new Packets.EtaEntry(name, guess)));
        return out;
    }

    /** The expected day of completion of every project, sent when one of them moved (by an hour or more, or its pace). */
    private void updateEta(long now) {
        boolean changed = lastEta.keySet().removeIf(name -> registry.get(name).isEmpty());
        for (Project project : registry.all()) {
            Eta.Guess guess = project.archived() ? Eta.Guess.NONE : Eta.of(project, timelines.get(project.name()), now);
            Eta.Guess before = lastEta.get(project.name());
            if (before == null || before.perDay() != guess.perDay() || Math.abs(before.at() - guess.at()) > 3_600_000L) {
                lastEta.put(project.name(), guess);
                changed = true;
            }
        }
        if (changed) {
            List<Packets.EtaEntry> list = etaList();
            broadcast(Packets.ETA, out -> Packets.writeEta(out, list));
        }
    }

    /** Drops assignments of people idle for too long, or past their deadline, where they collected nothing yet. */
    private void releaseStale(long now) {
        for (Project project : registry.all()) {
            if (project.archived()) {
                continue;
            }
            int days = idleDays.getOrDefault(project.name(), releaseIdleDays);
            var drops = Release.due(project, days, deadlines.getOrDefault(project.name(), Map.of()), now);
            if (drops.isEmpty()) {
                continue;
            }
            for (Release.Drop drop : drops) {
                if (project.setClaim(drop.who(), drop.item(), false)) {
                    record(project, null, History.Kind.AUTO_RELEASED, drop.item(), drop.who(), drop.days());
                }
                if (deadlines.containsKey(project.name())) {
                    deadlines.get(project.name()).remove(Release.key(drop.item(), drop.who()));
                }
            }
            dirty = true;
            broadcastProject(project);
            broadcastRules(project);
        }
    }

    private Packets.ReleaseRules rulesOf(Project project) {
        return new Packets.ReleaseRules(project.name(), idleDays.getOrDefault(project.name(), -1), releaseIdleDays,
                deadlines.getOrDefault(project.name(), Map.of()));
    }

    private void broadcastRules(Project project) {
        Packets.ReleaseRules rules = rulesOf(project);
        broadcast(Packets.RELEASE_RULES, out -> Packets.writeReleaseRules(out, rules));
    }

    /** To each player with the 3D preview open: where the others of the same world (with this mod) are. */
    private void sendPositions() {
        watchers.removeIf(id -> Bukkit.getPlayer(id) == null);
        for (UUID id : watchers) {
            Player watcher = Bukkit.getPlayer(id);
            List<Packets.Position> list = new ArrayList<>();
            for (Player other : watcher.getWorld().getPlayers()) {
                if (other != watcher && other.getGameMode() != org.bukkit.GameMode.SPECTATOR
                        && other.getListeningPluginChannels().contains(Packets.SNAPSHOT.toString())) {
                    org.bukkit.Location at = other.getLocation();
                    list.add(new Packets.Position(other.getUniqueId(), at.getX(), at.getY(), at.getZ()));
                }
            }
            send(watcher, Packets.POSITIONS, out -> Packets.writePositions(out, list));
        }
    }

    private interface Edit {
        boolean apply(Project project);
    }

    private void edit(Player actor, String projectName, UUID target, String itemId, Edit edit, History.Kind kind, int value) {
        if (!names.containsKey(target)) {
            actor.sendActionBar(net.kyori.adventure.text.Component.translatable("litematica_materialshare.unknown.player"));
            return;
        }
        registry.get(projectName).ifPresent(project -> {
            if (edit.apply(project)) {
                int shown = kind == History.Kind.COLLECTED ? project.items().get(itemId).claims().getOrDefault(target, value) : value;
                record(project, actor.getUniqueId(), kind, itemId, target, shown);
                broadcastItem(project, itemId);
            }
        });
    }

    private void many(Player actor, Project project, List<String> changed, History.Kind kind) {
        if (changed.isEmpty()) {
            return;
        }
        record(project, actor.getUniqueId(), kind, "", null, changed.size());
        if (changed.size() > 30) {
            broadcastProject(project);
        } else {
            changed.forEach(itemId -> broadcastItem(project, itemId));
        }
    }

    private void createFailed(Player player, String name, int reason) {
        send(player, Packets.CREATE_FAILED, out -> {
            out.writeString(name.length() > Packets.MAX_STRING ? name.substring(0, Packets.MAX_STRING) : name, Packets.MAX_STRING);
            out.writeVarInt(reason);
        });
    }

    private void trashFailed(Player player, String name, int reason) {
        send(player, Packets.TRASH_FAILED, out -> {
            out.writeVarInt(reason);
            out.writeString(name.length() > Packets.MAX_STRING ? name.substring(0, Packets.MAX_STRING) : name, Packets.MAX_STRING);
        });
    }

    private static int failReason(ProjectRegistry.TrashResult result) {
        return switch (result) {
            case FULL -> Packets.FAIL_TRASH_FULL;
            case NAME_TAKEN -> Packets.FAIL_NAME_TAKEN;
            case TOO_MANY -> Packets.FAIL_TOO_MANY;
            default -> Packets.FAIL_NOT_FOUND;
        };
    }

    // ---- saving: the mod's own packet encoding, one record per project ----

    private Path dataFile() {
        return getDataFolder().toPath().resolve("data.bin");
    }

    void save() {
        PacketByteBuf out = new PacketByteBuf();
        out.writeVarInt(SAVE_VERSION);
        Packets.writeNames(out, names);
        List<Project> all = new ArrayList<>(registry.all());
        out.writeVarInt(all.size());
        for (Project p : all) {
            writeRecord(out, p, true);
        }
        out.writeVarInt(lastSeen.size());
        lastSeen.forEach((who, t) -> {
            out.writeUuid(who);
            out.writeLong(t);
        });
        List<ProjectRegistry.Trashed> trash = registry.trashed();
        out.writeVarInt(trash.size());
        for (ProjectRegistry.Trashed t : trash) {
            out.writeLong(t.id());
            out.writeLong(t.time());
            out.writeBoolean(t.by() != null);
            if (t.by() != null) {
                out.writeUuid(t.by());
            }
            writeRecord(out, t.project(), false);
        }
        try {
            Files.createDirectories(getDataFolder().toPath());
            Path tmp = dataFile().resolveSibling("data.bin.tmp");
            Files.write(tmp, out.toBytes());
            Files.move(tmp, dataFile(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            dirty = false;
        } catch (IOException e) {
            getLogger().severe("Could not save the projects: " + e);
        }
    }

    /** One project. {@code live}: one of the registry (a project in the trash keeps no chat, record or rules of its own). */
    private void writeRecord(PacketByteBuf out, Project p, boolean live) {
        Packets.writeProject(out, p);
        Packets.writeHistory(out, p.name(), p.history().latestFirst());
        Packets.writeSurplus(out, p);
        Packets.writeTasks(out, p);
        Packets.writeChatLog(out, p.name(), live ? chat.of(p.name()) : List.of());
        // from 2 on: deleted items that can be brought back, the progress record, the release rules
        out.writeVarInt(p.removed().size());
        p.removed().forEach((itemId, entry) -> Packets.writeItem(out, p.name(), itemId, entry));
        Timeline timeline = live ? timelines.get(p.name()) : null;
        Packets.writeTimeline(out, p.name(), timeline == null ? List.of() : timeline.points());
        out.writeVarInt((live ? idleDays.getOrDefault(p.name(), -1) : -1) + 1);
        Map<String, Long> times = live ? deadlines.getOrDefault(p.name(), Map.of()) : Map.of();
        out.writeVarInt(times.size());
        times.forEach((key, at) -> {
            out.writeString(key, Packets.MAX_STRING);
            out.writeVarLong(at);
        });
    }

    private void load() {
        if (!Files.isRegularFile(dataFile())) {
            return;
        }
        try {
            PacketByteBuf in = new PacketByteBuf(Files.readAllBytes(dataFile()));
            int version = in.readVarInt();
            if (version < 1 || version > SAVE_VERSION) {
                getLogger().warning("Unknown save version " + version + "; starting empty (the file is kept).");
                return;
            }
            names.putAll(Packets.readNames(in));
            int n = in.readVarInt();
            for (int i = 0; i < n; i++) {
                readRecord(in, version, true);
            }
            if (version >= 2) {
                int seen = in.readVarInt();
                for (int i = 0; i < seen; i++) {
                    lastSeen.put(in.readUuid(), in.readLong());
                }
                int trashed = in.readVarInt();
                for (int i = 0; i < trashed; i++) {
                    long id = in.readLong();
                    long time = in.readLong();
                    UUID by = in.readBoolean() ? in.readUuid() : null;
                    registry.addTrashed(new ProjectRegistry.Trashed(id, time, by, readRecord(in, version, false)));
                }
            }
        } catch (IOException | RuntimeException e) {
            getLogger().severe("Could not read the saved projects (the file is kept): " + e);
        }
    }

    /** Reads one project: into the registry ({@code live}) or as a project of the trash. */
    private Project readRecord(PacketByteBuf in, int version, boolean live) {
        Project read = Packets.readProject(in);
        Project project = live ? registry.getOrCreate(read.name()) : new Project(read.name());
        copy(read, project);
        List<History.Event> events = new ArrayList<>(Packets.readHistory(in).events());
        java.util.Collections.reverse(events);
        events.forEach(project.history()::add);
        Packets.readSurplus(in).offers().forEach(o -> project.setSurplus(o.player(), o.itemId(), o.count()));
        project.tasks().load(Packets.readTasks(in).cards());
        List<ProjectChat.Message> messages = Packets.readChatLog(in).messages();
        if (live) {
            messages.forEach(m -> chat.add(project.name(), m));
        }
        if (version < 2) {
            return project;
        }
        int removed = in.readVarInt();
        for (int i = 0; i < removed; i++) {
            Packets.ItemUpdate gone = Packets.readItem(in);
            project.removed().put(gone.itemId(), gone.entry());
        }
        List<Timeline.Point> points = Packets.readTimeline(in).points();
        int days = in.readVarInt() - 1;
        int times = in.readVarInt();
        Map<String, Long> map = new LinkedHashMap<>();
        for (int i = 0; i < times; i++) {
            map.put(in.readString(Packets.MAX_STRING), in.readVarLong());
        }
        if (live) {
            if (!points.isEmpty()) {
                Timeline timeline = new Timeline();
                points.forEach(timeline::add);
                timelines.put(project.name(), timeline);
            }
            if (days >= 0) {
                idleDays.put(project.name(), days);
            }
            if (!map.isEmpty()) {
                deadlines.put(project.name(), map);
            }
        }
        return project;
    }

    /** Puts what a read project holds into the registry's project of that name. */
    private static void copy(Project from, Project to) {
        to.setNote(from.note());
        to.setArchived(from.archived());
        to.items().putAll(from.items());
        from.activity().forEach((who, t) -> to.touch(who, t));
    }
}
