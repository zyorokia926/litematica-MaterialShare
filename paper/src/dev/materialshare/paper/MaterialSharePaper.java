package dev.materialshare.paper;

import dev.materialshare.common.Assignments;
import dev.materialshare.common.Entry;
import dev.materialshare.common.History;
import dev.materialshare.common.Packets;
import dev.materialshare.common.Project;
import dev.materialshare.common.ProjectChat;
import dev.materialshare.common.ProjectRegistry;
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
    private static final int SAVE_VERSION = 1;

    private final ProjectRegistry registry = new ProjectRegistry();
    private final Map<UUID, String> names = new LinkedHashMap<>();
    private final ProjectChat chat = new ProjectChat();
    private final Map<String, Handler> handlers = new HashMap<>();
    private final Map<UUID, Long> lastChat = new HashMap<>();
    private final Map<UUID, List<dev.materialshare.common.Task>> pendingTasks = new HashMap<>();
    private final Map<UUID, String> pendingTasksProject = new HashMap<>();
    private boolean dirty;

    private interface Handler {
        void handle(Player player, PacketByteBuf buf);
    }

    @Override
    public void onEnable() {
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
        if (bytes.length > MAX_MESSAGE) {
            getLogger().warning("Not sent (too big for a plugin message, " + bytes.length + " bytes): " + channel);
            return;
        }
        if (player.getListeningPluginChannels().contains(channel.toString())) {
            player.sendPluginMessage(this, channel.toString(), bytes);
        }
    }

    private void broadcast(Identifier channel, Consumer<PacketByteBuf> writer) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            send(p, channel, writer);
        }
    }

    private void broadcastProject(Project project) {
        broadcast(Packets.PROJECT_CHANGED, out -> Packets.writeProject(out, project));
        if (!project.surplus().isEmpty()) {
            broadcast(Packets.SURPLUS, out -> Packets.writeSurplus(out, project));
        }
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
            sendAll(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        lastChat.remove(id);
        pendingTasks.remove(id);
        pendingTasksProject.remove(id);
    }

    private void sendAll(Player player) {
        send(player, Packets.SERVER_LIMITS, out -> Packets.writeServerLimits(out, Packets.PAPER_LIMITS));
        send(player, Packets.SNAPSHOT, out -> out.writeVarInt(0));
        for (Project project : registry.all()) {
            send(player, Packets.PROJECT_CHANGED, out -> Packets.writeProject(out, project));
            if (!project.surplus().isEmpty()) {
                send(player, Packets.SURPLUS, out -> Packets.writeSurplus(out, project));
            }
            if (!project.tasks().isEmpty()) {
                send(player, Packets.TASKS, out -> Packets.writeTasks(out, project));
            }
        }
        send(player, Packets.TRASH_LIST, out -> Packets.writeTrash(out, registry.trashed()));
        send(player, Packets.PLAYER_NAMES, out -> Packets.writeNames(out, names));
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
            Packets.writeProject(out, p);
            Packets.writeHistory(out, p.name(), p.history().latestFirst());
            Packets.writeSurplus(out, p);
            Packets.writeTasks(out, p);
            Packets.writeChatLog(out, p.name(), chat.of(p.name()));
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

    private void load() {
        if (!Files.isRegularFile(dataFile())) {
            return;
        }
        try {
            PacketByteBuf in = new PacketByteBuf(Files.readAllBytes(dataFile()));
            int version = in.readVarInt();
            if (version != SAVE_VERSION) {
                getLogger().warning("Unknown save version " + version + "; starting empty (the file is kept).");
                return;
            }
            names.putAll(Packets.readNames(in));
            int n = in.readVarInt();
            for (int i = 0; i < n; i++) {
                Project read = Packets.readProject(in);
                Project project = registry.getOrCreate(read.name());
                copy(read, project);
                List<History.Event> events = new ArrayList<>(Packets.readHistory(in).events());
                java.util.Collections.reverse(events);
                events.forEach(project.history()::add);
                Packets.readSurplus(in).offers().forEach(o -> project.setSurplus(o.player(), o.itemId(), o.count()));
                project.tasks().load(Packets.readTasks(in).cards());
                Packets.readChatLog(in).messages().forEach(m -> chat.add(project.name(), m));
            }
        } catch (IOException | RuntimeException e) {
            getLogger().severe("Could not read the saved projects (the file is kept): " + e);
        }
    }

    /** Puts what a read project holds into the registry's project of that name. */
    private static void copy(Project from, Project to) {
        to.setNote(from.note());
        to.setArchived(from.archived());
        to.items().putAll(from.items());
        from.activity().forEach((who, t) -> to.touch(who, t));
    }
}
