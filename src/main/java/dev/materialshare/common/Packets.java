package dev.materialshare.common;

import dev.materialshare.MaterialShare;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

public final class Packets {
    public static final int MAX_STRING = 256;
    /** How many lines the "recent activity" list has at most. */
    public static final int FEED_MAX = 100;

    public static final Identifier CREATE = id("create");
    public static final Identifier DELETE = id("delete");
    public static final Identifier CLAIM = id("claim");
    public static final Identifier SET_COLLECTED = id("set_collected");
    public static final Identifier SNAPSHOT = id("snapshot");
    public static final Identifier PROJECT_CHANGED = id("project_changed");
    public static final Identifier PROJECT_DELETED = id("project_deleted");
    public static final Identifier PLAYER_NAMES = id("player_names");
    public static final Identifier ITEM_CHANGED = id("item_changed");
    public static final Identifier REQUEST_PLAYERS = id("request_players");
    public static final Identifier LOOKUP_PLAYER = id("lookup_player");
    public static final Identifier LOOKUP_RESULT = id("lookup_result");
    public static final Identifier CREATE_FAILED = id("create_failed");
    public static final Identifier HELLO = id("hello");
    public static final Identifier BULK_CLAIM = id("bulk_claim");
    public static final Identifier SET_NOTE = id("set_note");
    public static final Identifier HISTORY_REQUEST = id("history_request");
    public static final Identifier HISTORY = id("history");
    public static final Identifier BULK_COLLECTED = id("bulk_collected");
    public static final Identifier SET_ARCHIVED = id("set_archived");
    public static final Identifier SET_TARGETS = id("set_targets");
    public static final Identifier TRANSFER = id("transfer");
    public static final Identifier SET_DELIVERED = id("set_delivered");
    public static final Identifier BULK_DELIVERED = id("bulk_delivered");
    public static final Identifier REMOVE_ITEM = id("remove_item");
    /** project + item id (empty = every item of the project). */
    public static final Identifier RESET_CLAIMS = id("reset_claims");
    public static final Identifier RESTORE_ITEM = id("restore_item");
    public static final Identifier REMOVED_ITEMS = id("removed_items");
    public static final Identifier RENAME = id("rename");
    public static final Identifier CLONE = id("clone");
    public static final Identifier UPDATE_REQUIRED = id("update_required");
    public static final Identifier FEED_REQUEST = id("feed_request");
    public static final Identifier FEED = id("feed");
    public static final Identifier ACTION_FAILED = id("action_failed");
    public static final Identifier SET_ITEM_INFO = id("set_item_info");
    public static final Identifier TRASH_LIST = id("trash_list");
    public static final Identifier TRASH_RESTORE = id("trash_restore");
    public static final Identifier TRASH_PURGE = id("trash_purge");
    public static final Identifier TRASH_FAILED = id("trash_failed");
    public static final Identifier SET_SURPLUS = id("set_surplus");
    public static final Identifier TAKE_SURPLUS = id("take_surplus");
    public static final Identifier SURPLUS = id("surplus");
    /** project + one area (the sender is only allowed to add boxes). */
    public static final Identifier STORAGE_ADD = id("storage_add");
    /** project + index of the area. */
    public static final Identifier STORAGE_REMOVE = id("storage_remove");
    public static final Identifier STORAGE = id("storage");
    public static final Identifier ACTIVITY = id("activity");
    public static final Identifier ACTIVITY_REQUEST = id("activity_request");
    /** Server to one player: what lies in their own ender chest (shulker boxes inside included), sent when it changes. */
    public static final Identifier ENDER = id("ender");
    /** project + one zone (a zone with the same name is replaced). */
    public static final Identifier ZONE_ADD = id("zone_add");
    /** project + zone name. */
    public static final Identifier ZONE_REMOVE = id("zone_remove");
    /** Server to everybody: project + all its zones. */
    public static final Identifier ZONES = id("zones");
    /** project + item id: where in the storage boxes the item lies (answered with FOUND). */
    public static final Identifier FIND = id("find");
    public static final Identifier FOUND = id("found");
    /** project + item counts: take up to these amounts out of the storage chest the sender has open. */
    public static final Identifier TAKE = id("take");
    /** boolean: make a new key. Asks for the private link of the web page (answered with WEB_LINK). */
    public static final Identifier WEB_REQUEST = id("web_request");
    /** int status (WEB_*), int port, String bind address, String key. */
    public static final Identifier WEB_LINK = id("web_link");
    /** project, boolean first part, boolean last part, cards: a new work plan, sent in parts (TASKS_CHUNK cards each). */
    public static final Identifier TASKS_SET = id("tasks_set");
    /** project, card key, int what (TASK_ASSIGN + optional player, or TASK_STATE + state). */
    public static final Identifier TASK_EDIT = id("task_edit");
    /** Server to everybody: project + all its cards (with player and state). */
    public static final Identifier TASKS = id("tasks");
    /** String: the project the sender has open. Asks for the proposals of sharing between projects (answered with TRADES). */
    public static final Identifier TRADE_REQUEST = id("trade_request");
    /** Server to one player: the proposals they may see ({@link Trade#find}). */
    public static final Identifier TRADES = id("trades");
    /** from project, item, source player (nobody = the storage), to project, count: take spare items for another project. */
    public static final Identifier TRADE_TAKE = id("trade_take");
    /** project, then columns of the site (chunk key + counts of correctly placed pieces): what the sender counted. */
    public static final Identifier PLACED_REPORT = id("placed_report");
    /** Server to everybody: project, placed pieces per item over the whole site, time and who counted last. */
    public static final Identifier PLACED = id("placed");
    /** Site columns per PLACED_REPORT packet. */
    public static final int PLACED_CHUNK = 32;
    /** Asks for the record of progress of a project (for the replay). */
    public static final Identifier TIMELINE_REQUEST = id("timeline_request");
    public static final Identifier TIMELINE = id("timeline");
    public static final int TASK_ASSIGN = 0;
    public static final int TASK_STATE = 1;
    /** Cards per TASKS_SET packet: even nine long ingredient names each stay far below the 32767-byte client limit. */
    public static final int TASKS_CHUNK = 40;
    public static final int WEB_OK = 0;
    public static final int WEB_OFF = 1;
    public static final int WEB_FULL = 2;

    public record WebLink(int status, int port, String bind, String key) {
    }

    public static void writeWebLink(PacketByteBuf buf, WebLink link) {
        buf.writeVarInt(link.status());
        buf.writeVarInt(link.port());
        buf.writeString(link.bind(), MAX_STRING);
        buf.writeString(link.key(), MAX_STRING);
    }

    public static WebLink readWebLink(PacketByteBuf buf) {
        return new WebLink(buf.readVarInt(), buf.readVarInt(), buf.readString(MAX_STRING), buf.readString(MAX_STRING));
    }

    /** Entries per BULK_CLAIM / BULK_COLLECTED packet, so one packet stays far below the 32767-byte client limit. */
    public static final int BULK_CHUNK = 200;

    /** Why the server refused a CREATE (sent in CREATE_FAILED). */
    public static final int FAIL_BAD_NAME = 0;
    public static final int FAIL_TOO_MANY = 1;
    /** Why the server refused to delete or restore (sent in TRASH_FAILED). */
    public static final int FAIL_TRASH_FULL = 10;
    public static final int FAIL_NAME_TAKEN = 11;
    public static final int FAIL_NOT_FOUND = 12;
    /** Why the server refused a rename or a copy (sent in ACTION_FAILED). */
    public static final int FAIL_BAD_NAME_PROJECT = 20;

    private Packets() {
    }

    private static Identifier id(String path) {
        return new Identifier(MaterialShare.MOD_ID, path);
    }

    private static void writeInfo(PacketByteBuf buf, Entry entry) {
        buf.writeBoolean(entry.priority());
        buf.writeString(entry.substitute(), MAX_STRING);
        writeShares(buf, entry.targets());
        writeShares(buf, entry.delivered());
    }

    private static void readInfo(PacketByteBuf buf, Entry entry) {
        entry.setPriority(buf.readBoolean());
        entry.setSubstitute(buf.readString(MAX_STRING));
        readShares(buf, entry.targets());
        readShares(buf, entry.delivered());
    }

    private static void writeShares(PacketByteBuf buf, Map<UUID, Integer> shares) {
        buf.writeVarInt(shares.size());
        shares.forEach((id, n) -> {
            buf.writeUuid(id);
            buf.writeVarInt(n);
        });
    }

    private static void readShares(PacketByteBuf buf, Map<UUID, Integer> into) {
        int n = Math.min(buf.readVarInt(), Project.MAX_CLAIMANTS);
        for (int i = 0; i < n; i++) {
            into.put(buf.readUuid(), buf.readVarInt());
        }
    }

    public static void writeProject(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        buf.writeString(project.note(), MAX_STRING);
        buf.writeBoolean(project.archived());
        buf.writeVarInt(project.items().size());
        for (Map.Entry<String, Entry> item : project.items().entrySet()) {
            buf.writeString(item.getKey(), MAX_STRING);
            buf.writeVarInt(item.getValue().required());
            writeInfo(buf, item.getValue());
            buf.writeVarInt(item.getValue().claims().size());
            for (Map.Entry<UUID, Integer> claim : item.getValue().claims().entrySet()) {
                buf.writeUuid(claim.getKey());
                buf.writeVarInt(claim.getValue());
            }
        }
    }

    public static Project readProject(PacketByteBuf buf) {
        Project project = new Project(buf.readString(MAX_STRING));
        project.setNote(buf.readString(MAX_STRING));
        project.setArchived(buf.readBoolean());
        int items = buf.readVarInt();
        for (int i = 0; i < items; i++) {
            String itemId = buf.readString(MAX_STRING);
            Entry entry = new Entry(buf.readVarInt());
            readInfo(buf, entry);
            int claims = buf.readVarInt();
            for (int c = 0; c < claims; c++) {
                entry.claims().put(buf.readUuid(), buf.readVarInt());
            }
            project.items().put(itemId, entry);
        }
        return project;
    }

    /** What the trash list shows of a deleted project (not its items). */
    public record TrashEntry(long id, String name, long time, UUID by, int collected, int required) {
    }

    public static void writeTrash(PacketByteBuf buf, java.util.List<ProjectRegistry.Trashed> trash) {
        buf.writeVarInt(trash.size());
        for (ProjectRegistry.Trashed t : trash) {
            buf.writeLong(t.id());
            buf.writeString(t.project().name(), MAX_STRING);
            buf.writeLong(t.time());
            buf.writeUuid(t.by() == null ? NOBODY : t.by());
            buf.writeVarInt(t.project().totalCollected());
            buf.writeVarInt(t.project().totalRequired());
        }
    }

    public static java.util.List<TrashEntry> readTrash(PacketByteBuf buf) {
        int n = buf.readVarInt();
        java.util.List<TrashEntry> list = new java.util.ArrayList<>();
        if (n < 0 || n > ProjectRegistry.MAX_TRASH) {
            return list;
        }
        for (int i = 0; i < n; i++) {
            long id = buf.readLong();
            String name = buf.readString(MAX_STRING);
            long time = buf.readLong();
            UUID by = buf.readUuid();
            list.add(new TrashEntry(id, name, time, NOBODY.equals(by) ? null : by, buf.readVarInt(), buf.readVarInt()));
        }
        return list;
    }

    /** One item of a project: sent instead of the whole project when only a claim or a count changed. */
    public record ItemUpdate(String project, String itemId, Entry entry) {
    }

    public static void writeItem(PacketByteBuf buf, String project, String itemId, Entry entry) {
        buf.writeString(project, MAX_STRING);
        buf.writeString(itemId, MAX_STRING);
        buf.writeVarInt(entry.required());
        writeInfo(buf, entry);
        buf.writeVarInt(entry.claims().size());
        for (Map.Entry<UUID, Integer> claim : entry.claims().entrySet()) {
            buf.writeUuid(claim.getKey());
            buf.writeVarInt(claim.getValue());
        }
    }

    public static ItemUpdate readItem(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        String itemId = buf.readString(MAX_STRING);
        Entry entry = new Entry(buf.readVarInt());
            readInfo(buf, entry);
        int claims = buf.readVarInt();
        for (int i = 0; i < claims; i++) {
            entry.claims().put(buf.readUuid(), buf.readVarInt());
        }
        return new ItemUpdate(project, itemId, entry);
    }

    public static void writeNames(PacketByteBuf buf, Map<UUID, String> names) {
        buf.writeVarInt(names.size());
        names.forEach((uuid, name) -> {
            buf.writeUuid(uuid);
            buf.writeString(name, MAX_STRING);
        });
    }

    public static Map<UUID, String> readNames(PacketByteBuf buf) {
        Map<UUID, String> names = new LinkedHashMap<>();
        int n = buf.readVarInt();
        for (int i = 0; i < n; i++) {
            names.put(buf.readUuid(), buf.readString(MAX_STRING));
        }
        return names;
    }

    private static final UUID NOBODY = new UUID(0L, 0L);

    public record HistoryReply(String project, java.util.List<History.Event> events) {
    }

    public static void writeHistory(PacketByteBuf buf, String project, java.util.List<History.Event> events) {
        buf.writeString(project, MAX_STRING);
        buf.writeVarInt(events.size());
        for (History.Event e : events) {
            buf.writeLong(e.time());
            buf.writeUuid(e.actor() == null ? NOBODY : e.actor());
            buf.writeVarInt(e.kind().ordinal());
            buf.writeString(e.itemId() == null ? "" : e.itemId(), MAX_STRING);
            buf.writeUuid(e.target() == null ? NOBODY : e.target());
            buf.writeVarInt(e.value());
            buf.writeString(e.other(), MAX_STRING);
        }
    }

    public static HistoryReply readHistory(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), History.MAX);
        java.util.List<History.Event> events = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            long time = buf.readLong();
            UUID actor = buf.readUuid();
            History.Kind kind = History.Kind.of(buf.readVarInt());
            String itemId = buf.readString(MAX_STRING);
            UUID target = buf.readUuid();
            int value = buf.readVarInt();
            String other = buf.readString(MAX_STRING);
            events.add(new History.Event(time, NOBODY.equals(actor) ? null : actor, kind, itemId,
                    NOBODY.equals(target) ? null : target, value, other));
        }
        return new HistoryReply(project, events);
    }

    public record Bulk(String project, java.util.List<Assignments.Assignment> assignments) {
    }

    public static void writeBulk(PacketByteBuf buf, String project, java.util.List<Assignments.Assignment> list) {
        buf.writeString(project, MAX_STRING);
        buf.writeVarInt(list.size());
        for (Assignments.Assignment a : list) {
            buf.writeString(a.itemId(), MAX_STRING);
            buf.writeUuid(a.player());
        }
    }

    /** A length above the item limit is refused outright, so a hostile packet cannot make the server read on and on. */
    public static Bulk readBulk(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        int n = buf.readVarInt();
        java.util.List<Assignments.Assignment> list = new java.util.ArrayList<>();
        if (n >= 0 && n <= Project.MAX_ITEMS) {
            for (int i = 0; i < n; i++) {
                list.add(new Assignments.Assignment(buf.readString(MAX_STRING), buf.readUuid()));
            }
        }
        return new Bulk(project, list);
    }

    public record Import(String project, Map<String, Integer> counts) {
    }

    public static void writeImport(PacketByteBuf buf, String project, Map<String, Integer> counts) {
        buf.writeString(project, MAX_STRING);
        buf.writeVarInt(counts.size());
        counts.forEach((itemId, n) -> {
            buf.writeString(itemId, MAX_STRING);
            buf.writeVarInt(n);
        });
    }

    public static Import readImport(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        int n = buf.readVarInt();
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (n >= 0 && n <= Project.MAX_ITEMS) {
            for (int i = 0; i < n; i++) {
                counts.put(buf.readString(MAX_STRING), buf.readVarInt());
            }
        }
        return new Import(project, counts);
    }

    /** Item id and count, at most {@link Project#MAX_ITEMS} kinds (an ender chest holds far fewer). */
    public static void writeCounts(PacketByteBuf buf, Map<String, Integer> counts) {
        int n = Math.min(counts.size(), Project.MAX_ITEMS);
        buf.writeVarInt(n);
        counts.entrySet().stream().limit(n).forEach(c -> {
            buf.writeString(c.getKey(), MAX_STRING);
            buf.writeVarInt(c.getValue());
        });
    }

    public static Map<String, Integer> readCounts(PacketByteBuf buf) {
        int n = buf.readVarInt();
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (n >= 0 && n <= Project.MAX_ITEMS) {
            for (int i = 0; i < n; i++) {
                counts.put(buf.readString(MAX_STRING), buf.readVarInt());
            }
        }
        return counts;
    }

    /** One line of the "recent activity" list: an event and the project it happened in. */
    public record FeedEntry(String project, History.Event event) {
    }

    public static void writeFeed(PacketByteBuf buf, java.util.List<FeedEntry> feed) {
        buf.writeVarInt(feed.size());
        for (FeedEntry f : feed) {
            buf.writeString(f.project(), MAX_STRING);
            History.Event e = f.event();
            buf.writeLong(e.time());
            buf.writeUuid(e.actor() == null ? NOBODY : e.actor());
            buf.writeVarInt(e.kind().ordinal());
            buf.writeString(e.itemId() == null ? "" : e.itemId(), MAX_STRING);
            buf.writeUuid(e.target() == null ? NOBODY : e.target());
            buf.writeVarInt(e.value());
            buf.writeString(e.other(), MAX_STRING);
        }
    }

    public static java.util.List<FeedEntry> readFeed(PacketByteBuf buf) {
        int n = buf.readVarInt();
        java.util.List<FeedEntry> feed = new java.util.ArrayList<>();
        if (n < 0 || n > FEED_MAX) {
            return feed;
        }
        for (int i = 0; i < n; i++) {
            String project = buf.readString(MAX_STRING);
            long time = buf.readLong();
            UUID actor = buf.readUuid();
            History.Kind kind = History.Kind.of(buf.readVarInt());
            String itemId = buf.readString(MAX_STRING);
            UUID target = buf.readUuid();
            int value = buf.readVarInt();
            String other = buf.readString(MAX_STRING);
            feed.add(new FeedEntry(project, new History.Event(time, NOBODY.equals(actor) ? null : actor, kind, itemId,
                    NOBODY.equals(target) ? null : target, value, other)));
        }
        return feed;
    }

    public record RemovedList(String project, java.util.List<String> itemIds) {
    }

    public static void writeRemoved(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        buf.writeVarInt(project.removed().size());
        project.removed().keySet().forEach(id -> buf.writeString(id, MAX_STRING));
    }

    public static RemovedList readRemoved(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), Project.MAX_REMOVED);
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(buf.readString(MAX_STRING));
        }
        return new RemovedList(name, ids);
    }

    public static void writeTrades(PacketByteBuf buf, java.util.List<Trade.Proposal> list) {
        int n = Math.min(list.size(), Trade.MAX);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            Trade.Proposal p = list.get(i);
            buf.writeString(p.from(), MAX_STRING);
            buf.writeString(p.itemId(), MAX_STRING);
            buf.writeUuid(p.source() == null ? NOBODY : p.source());
            buf.writeVarInt(p.spare());
            buf.writeString(p.to(), MAX_STRING);
            buf.writeVarInt(p.missing());
        }
    }

    public static java.util.List<Trade.Proposal> readTrades(PacketByteBuf buf) {
        int n = buf.readVarInt();
        java.util.List<Trade.Proposal> list = new java.util.ArrayList<>();
        if (n < 0 || n > Trade.MAX) {
            return list;
        }
        for (int i = 0; i < n; i++) {
            String from = buf.readString(MAX_STRING);
            String itemId = buf.readString(MAX_STRING);
            UUID source = buf.readUuid();
            int spare = buf.readVarInt();
            String to = buf.readString(MAX_STRING);
            list.add(new Trade.Proposal(from, itemId, NOBODY.equals(source) ? null : source, spare, to, buf.readVarInt()));
        }
        return list;
    }

    public record PlacedReport(String project, Map<String, Map<String, Integer>> chunks) {
    }

    public static void writePlacedReport(PacketByteBuf buf, String project, Map<String, Map<String, Integer>> chunks) {
        buf.writeString(project, MAX_STRING);
        buf.writeVarInt(chunks.size());
        chunks.forEach((key, counts) -> {
            buf.writeString(key, MAX_STRING);
            writeCounts(buf, counts);
        });
    }

    public static PlacedReport readPlacedReport(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        int n = buf.readVarInt();
        Map<String, Map<String, Integer>> chunks = new LinkedHashMap<>();
        if (n >= 0 && n <= PLACED_CHUNK) {
            for (int i = 0; i < n; i++) {
                chunks.put(buf.readString(MAX_STRING), readCounts(buf));
            }
        }
        return new PlacedReport(project, chunks);
    }

    public record TimelineData(String project, java.util.List<Timeline.Point> points) {
    }

    /** The record of a project: the names once, then the points with the time as a difference to the one before. */
    public static void writeTimeline(PacketByteBuf buf, String project, java.util.List<Timeline.Point> points) {
        int from = Math.max(0, points.size() - Timeline.MAX);
        java.util.List<String> items = new java.util.ArrayList<>();
        java.util.List<UUID> people = new java.util.ArrayList<>();
        Map<String, Integer> itemIndex = new java.util.HashMap<>();
        Map<UUID, Integer> personIndex = new java.util.HashMap<>();
        for (int i = from; i < points.size(); i++) {
            Timeline.Point p = points.get(i);
            if (!itemIndex.containsKey(p.item())) {
                itemIndex.put(p.item(), items.size());
                items.add(p.item());
            }
            if (!personIndex.containsKey(p.who())) {
                personIndex.put(p.who(), people.size());
                people.add(p.who());
            }
        }
        buf.writeString(project, MAX_STRING);
        buf.writeVarInt(items.size());
        items.forEach(s -> buf.writeString(s, MAX_STRING));
        buf.writeVarInt(people.size());
        people.forEach(buf::writeUuid);
        buf.writeVarInt(points.size() - from);
        long before = 0;
        for (int i = from; i < points.size(); i++) {
            Timeline.Point p = points.get(i);
            buf.writeVarLong(Math.max(0, p.time() - before));
            before = Math.max(before, p.time());
            buf.writeVarInt(itemIndex.get(p.item()));
            buf.writeVarInt(personIndex.get(p.who()));
            buf.writeVarInt(Math.max(0, p.value()));
        }
    }

    public static TimelineData readTimeline(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        int ni = buf.readVarInt();
        if (ni < 0 || ni > 100_000) {
            throw new IllegalArgumentException("bad timeline");
        }
        java.util.List<String> items = new java.util.ArrayList<>();
        for (int i = 0; i < ni; i++) {
            items.add(buf.readString(MAX_STRING));
        }
        int np = buf.readVarInt();
        if (np < 0 || np > 100_000) {
            throw new IllegalArgumentException("bad timeline");
        }
        java.util.List<UUID> people = new java.util.ArrayList<>();
        for (int i = 0; i < np; i++) {
            people.add(buf.readUuid());
        }
        int n = buf.readVarInt();
        if (n < 0 || n > Timeline.MAX) {
            throw new IllegalArgumentException("bad timeline");
        }
        java.util.List<Timeline.Point> points = new java.util.ArrayList<>(n);
        long time = 0;
        for (int i = 0; i < n; i++) {
            time += buf.readVarLong();
            points.add(new Timeline.Point(time, items.get(buf.readVarInt()), people.get(buf.readVarInt()), buf.readVarInt()));
        }
        return new TimelineData(project, points);
    }

    public record PlacedData(String project, Map<String, Integer> totals, long time, UUID by) {
    }

    public static void writePlaced(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        writeCounts(buf, project.placedTotals());
        buf.writeLong(project.placedTime());
        buf.writeUuid(project.placedBy() == null ? NOBODY : project.placedBy());
    }

    public static PlacedData readPlaced(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        Map<String, Integer> totals = readCounts(buf);
        long time = buf.readLong();
        UUID by = buf.readUuid();
        return new PlacedData(project, totals, time, NOBODY.equals(by) ? null : by);
    }

    /** What a TRADE_TAKE asks for: up to {@code count} pieces of a proposal. */
    public record TradeTake(String from, String itemId, UUID source, String to, int count) {
    }

    public static void writeTradeTake(PacketByteBuf buf, TradeTake take) {
        buf.writeString(take.from(), MAX_STRING);
        buf.writeString(take.itemId(), MAX_STRING);
        buf.writeUuid(take.source() == null ? NOBODY : take.source());
        buf.writeString(take.to(), MAX_STRING);
        buf.writeVarInt(take.count());
    }

    public static TradeTake readTradeTake(PacketByteBuf buf) {
        String from = buf.readString(MAX_STRING);
        String itemId = buf.readString(MAX_STRING);
        UUID source = buf.readUuid();
        String to = buf.readString(MAX_STRING);
        return new TradeTake(from, itemId, NOBODY.equals(source) ? null : source, to, buf.readVarInt());
    }

    /** One offer of spare items. */
    public record Offer(String itemId, UUID player, int count) {
    }

    public record SurplusList(String project, java.util.List<Offer> offers) {
    }

    public static void writeSurplus(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        buf.writeVarInt(project.offerCount());
        project.surplus().forEach((id, m) -> m.forEach((who, n) -> {
            buf.writeString(id, MAX_STRING);
            buf.writeUuid(who);
            buf.writeVarInt(n);
        }));
    }

    public static SurplusList readSurplus(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), Project.MAX_OFFERS);
        java.util.List<Offer> offers = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            offers.add(new Offer(buf.readString(MAX_STRING), buf.readUuid(), buf.readVarInt()));
        }
        return new SurplusList(name, offers);
    }

    /** Targets set for one item at once (an even split among the claimants). */
    public record Targets(String project, String itemId, Map<UUID, Integer> targets) {
    }

    public static void writeTargets(PacketByteBuf buf, String project, String itemId, Map<UUID, Integer> targets) {
        buf.writeString(project, MAX_STRING);
        buf.writeString(itemId, MAX_STRING);
        writeShares(buf, targets);
    }

    public static Targets readTargets(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        String itemId = buf.readString(MAX_STRING);
        Map<UUID, Integer> targets = new LinkedHashMap<>();
        readShares(buf, targets);
        return new Targets(project, itemId, targets);
    }

    public static void writeArea(PacketByteBuf buf, Area a) {
        buf.writeString(a.name(), MAX_STRING);
        buf.writeString(a.dimension(), MAX_STRING);
        buf.writeInt(a.minX());
        buf.writeInt(a.minY());
        buf.writeInt(a.minZ());
        buf.writeInt(a.maxX());
        buf.writeInt(a.maxY());
        buf.writeInt(a.maxZ());
    }

    public static Area readArea(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        String dim = buf.readString(MAX_STRING);
        return Area.between(name, dim, buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(),
                buf.readInt());
    }

    public record AreaAdd(String project, Area area) {
    }

    public static void writeAreaAdd(PacketByteBuf buf, String project, Area area) {
        buf.writeString(project, MAX_STRING);
        writeArea(buf, area);
    }

    public static AreaAdd readAreaAdd(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        return new AreaAdd(project, readArea(buf));
    }

    public static void writeZone(PacketByteBuf buf, Zone zone) {
        buf.writeString(zone.name(), MAX_STRING);
        buf.writeVarInt(zone.fromLayer());
        buf.writeVarInt(zone.toLayer());
        writeCounts(buf, zone.required());
    }

    public static Zone readZone(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        int from = buf.readVarInt();
        int to = buf.readVarInt();
        return Zone.of(name, from, to, readCounts(buf));
    }

    /** One storage block that holds an item, and how many (what lies inside shulker boxes counted too). */
    public record Spot(String dimension, int x, int y, int z, int count) {
    }

    public record Found(String project, String itemId, java.util.List<Spot> spots) {
    }

    /** At most this many places are sent back; the nearest ones are what matters. */
    public static final int MAX_SPOTS = 64;

    public static void writeFound(PacketByteBuf buf, Found found) {
        buf.writeString(found.project(), MAX_STRING);
        buf.writeString(found.itemId(), MAX_STRING);
        int n = Math.min(found.spots().size(), MAX_SPOTS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            Spot s = found.spots().get(i);
            buf.writeString(s.dimension(), MAX_STRING);
            buf.writeInt(s.x());
            buf.writeInt(s.y());
            buf.writeInt(s.z());
            buf.writeVarInt(s.count());
        }
    }

    public static Found readFound(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        String itemId = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), MAX_SPOTS);
        java.util.List<Spot> spots = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            spots.add(new Spot(buf.readString(MAX_STRING), buf.readInt(), buf.readInt(), buf.readInt(), buf.readVarInt()));
        }
        return new Found(project, itemId, spots);
    }

    public record ZoneAdd(String project, Zone zone) {
    }

    public static void writeZoneAdd(PacketByteBuf buf, String project, Zone zone) {
        buf.writeString(project, MAX_STRING);
        writeZone(buf, zone);
    }

    public static ZoneAdd readZoneAdd(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        return new ZoneAdd(project, readZone(buf));
    }

    /** The zones of a project and who places each of them. */
    public record ZoneList(String project, java.util.List<Zone> zones, Map<String, java.util.Set<UUID>> builders) {
        public ZoneList(String project, java.util.List<Zone> zones) {
            this(project, zones, Map.of());
        }
    }

    public static void writeZones(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        buf.writeVarInt(project.zones().size());
        project.zones().forEach(z -> {
            writeZone(buf, z);
            java.util.Set<UUID> who = project.buildersOf(z.name());
            buf.writeVarInt(who.size());
            who.forEach(buf::writeUuid);
        });
    }

    public static ZoneList readZones(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), Zone.MAX_ZONES);
        java.util.List<Zone> zones = new java.util.ArrayList<>();
        Map<String, java.util.Set<UUID>> builders = new java.util.LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            Zone z = readZone(buf);
            zones.add(z);
            int m = Math.min(buf.readVarInt(), Project.MAX_BUILDERS);
            java.util.Set<UUID> who = new java.util.LinkedHashSet<>();
            for (int j = 0; j < m; j++) {
                who.add(buf.readUuid());
            }
            if (!who.isEmpty()) {
                builders.put(z.name(), who);
            }
        }
        return new ZoneList(name, zones, builders);
    }

    /** project, zone, player, on: puts a player on (or off) placing a zone (answered with ZONES to everybody). */
    public static final Identifier ZONE_BUILDER = id("zone_builder");

    public record ZoneBuilder(String project, String zone, UUID player, boolean on) {
    }

    public static void writeZoneBuilder(PacketByteBuf buf, ZoneBuilder b) {
        buf.writeString(b.project(), MAX_STRING);
        buf.writeString(b.zone(), MAX_STRING);
        buf.writeUuid(b.player());
        buf.writeBoolean(b.on());
    }

    public static ZoneBuilder readZoneBuilder(PacketByteBuf buf) {
        return new ZoneBuilder(buf.readString(MAX_STRING), buf.readString(MAX_STRING), buf.readUuid(), buf.readBoolean());
    }

    /** The boxes of a project and what the chests in them hold, per item. */
    public record StorageData(String project, java.util.List<Area> areas, Map<String, Integer> stock, Map<String, Integer> inside,
            Map<String, java.util.List<String>> chestItems) {
        public StorageData(String project, java.util.List<Area> areas, Map<String, Integer> stock, Map<String, Integer> inside) {
            this(project, areas, stock, inside, Map.of());
        }
    }

    /** project, chest key, items (25): what a storage chest is meant for; answered with STORAGE to everybody. */
    public static final Identifier CHEST_ITEMS = id("chest_items");
    /** project (25): puts what the open storage chest is meant for from the sender's inventory into it. */
    public static final Identifier DEPOSIT = id("deposit");

    public record ChestItems(String project, String key, java.util.List<String> items) {
    }

    public static void writeChestItems(PacketByteBuf buf, ChestItems c) {
        buf.writeString(c.project(), MAX_STRING);
        buf.writeString(c.key(), MAX_STRING);
        buf.writeVarInt(Math.min(c.items().size(), Storage.MAX_CHEST_ITEMS));
        c.items().stream().limit(Storage.MAX_CHEST_ITEMS).forEach(id -> buf.writeString(id, MAX_STRING));
    }

    public static ChestItems readChestItems(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        String key = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), Storage.MAX_CHEST_ITEMS);
        java.util.List<String> items = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            items.add(buf.readString(MAX_STRING));
        }
        return new ChestItems(project, key, items);
    }

    public static void writeStorage(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        buf.writeVarInt(project.storage().areas().size());
        project.storage().areas().forEach(a -> writeArea(buf, a));
        for (Map<String, Integer> totals : java.util.List.of(project.storage().totals(), project.storage().insideTotals())) {
            buf.writeVarInt(totals.size());
            totals.forEach((id, n) -> {
                buf.writeString(id, MAX_STRING);
                buf.writeVarInt(n);
            });
        }
        buf.writeVarInt(project.storage().chestItems().size());
        project.storage().chestItems().forEach((key, items) -> {
            buf.writeString(key, MAX_STRING);
            buf.writeVarInt(items.size());
            items.forEach(id -> buf.writeString(id, MAX_STRING));
        });
    }

    public static StorageData readStorage(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        java.util.List<Area> areas = new java.util.ArrayList<>();
        int n = Math.min(buf.readVarInt(), Storage.MAX_AREAS);
        for (int i = 0; i < n; i++) {
            areas.add(readArea(buf));
        }
        Map<String, Integer> stock = new LinkedHashMap<>();
        Map<String, Integer> inside = new LinkedHashMap<>();
        for (Map<String, Integer> into : java.util.List.of(stock, inside)) {
            int m = Math.min(buf.readVarInt(), Project.MAX_ITEMS * 2);
            for (int i = 0; i < m; i++) {
                into.put(buf.readString(MAX_STRING), buf.readVarInt());
            }
        }
        Map<String, java.util.List<String>> chests = new LinkedHashMap<>();
        int c = Math.min(buf.readVarInt(), Storage.MAX_CHESTS);
        for (int i = 0; i < c; i++) {
            String key = buf.readString(MAX_STRING);
            int k = Math.min(buf.readVarInt(), Storage.MAX_CHEST_ITEMS);
            java.util.List<String> items = new java.util.ArrayList<>();
            for (int j = 0; j < k; j++) {
                items.add(buf.readString(MAX_STRING));
            }
            chests.put(key, items);
        }
        return new StorageData(name, areas, stock, inside, chests);
    }

    public record ActivityData(String project, Map<UUID, Long> last) {
    }

    public static void writeActivity(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        buf.writeVarInt(project.activity().size());
        project.activity().forEach((id, t) -> {
            buf.writeUuid(id);
            buf.writeLong(t);
        });
    }

    public static ActivityData readActivity(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        Map<UUID, Long> last = new LinkedHashMap<>();
        int n = Math.min(buf.readVarInt(), 500);
        for (int i = 0; i < n; i++) {
            last.put(buf.readUuid(), buf.readLong());
        }
        return new ActivityData(name, last);
    }

    /** One card; {@code full} adds the player and the state (what the server sends). */
    public static void writeTask(PacketByteBuf buf, Task task, boolean full) {
        buf.writeVarInt(task.kind().ordinal());
        buf.writeString(task.output(), MAX_STRING);
        buf.writeVarInt(task.count());
        buf.writeVarInt(task.ingredients().size());
        task.ingredients().forEach((id, n) -> {
            buf.writeString(id, MAX_STRING);
            buf.writeVarInt(n);
        });
        if (full) {
            buf.writeBoolean(task.assignee() != null);
            if (task.assignee() != null) {
                buf.writeUuid(task.assignee());
            }
            buf.writeVarInt(task.state().ordinal());
        }
    }

    public static Task readTask(PacketByteBuf buf, boolean full) {
        Task.Kind kind = Task.Kind.of(buf.readVarInt());
        String output = buf.readString(MAX_STRING);
        int count = buf.readVarInt();
        int n = buf.readVarInt();
        if (n < 0 || n > Task.MAX_INGREDIENTS) {
            throw new IllegalArgumentException("too many ingredients: " + n);
        }
        Map<String, Integer> ingredients = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            ingredients.put(buf.readString(MAX_STRING), buf.readVarInt());
        }
        UUID who = null;
        Task.State state = Task.State.TODO;
        if (full) {
            who = buf.readBoolean() ? buf.readUuid() : null;
            state = Task.State.of(buf.readVarInt());
        }
        return Task.of(kind, output, count, ingredients, who, state);
    }

    public record TaskPart(String project, boolean first, boolean last, java.util.List<Task> cards) {
    }

    public static void writeTaskPart(PacketByteBuf buf, TaskPart part) {
        buf.writeString(part.project(), MAX_STRING);
        buf.writeBoolean(part.first());
        buf.writeBoolean(part.last());
        buf.writeVarInt(part.cards().size());
        part.cards().forEach(t -> writeTask(buf, t, false));
    }

    public static TaskPart readTaskPart(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        boolean first = buf.readBoolean();
        boolean last = buf.readBoolean();
        int n = buf.readVarInt();
        if (n < 0 || n > TASKS_CHUNK) {
            throw new IllegalArgumentException("too many cards: " + n);
        }
        java.util.List<Task> cards = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            cards.add(readTask(buf, false));
        }
        return new TaskPart(project, first, last, cards);
    }

    /** Splits a plan into the parts of TASKS_SET (always at least one part, so an empty plan clears the cards). */
    public static java.util.List<TaskPart> taskParts(String project, java.util.List<Task> cards) {
        java.util.List<Task> list = cards.subList(0, Math.min(cards.size(), Tasks.MAX));
        java.util.List<TaskPart> parts = new java.util.ArrayList<>();
        for (int from = 0; from < list.size() || from == 0; from += TASKS_CHUNK) {
            int to = Math.min(list.size(), from + TASKS_CHUNK);
            parts.add(new TaskPart(project, from == 0, to >= list.size(), new java.util.ArrayList<>(list.subList(Math.min(from, to), to))));
        }
        return parts;
    }

    public record TaskEdit(String project, String key, int what, UUID player, Task.State state) {
    }

    public static void writeTaskEdit(PacketByteBuf buf, TaskEdit edit) {
        buf.writeString(edit.project(), MAX_STRING);
        buf.writeString(edit.key(), MAX_STRING);
        buf.writeVarInt(edit.what());
        if (edit.what() == TASK_ASSIGN) {
            buf.writeBoolean(edit.player() != null);
            if (edit.player() != null) {
                buf.writeUuid(edit.player());
            }
        } else {
            buf.writeVarInt(edit.state().ordinal());
        }
    }

    public static TaskEdit readTaskEdit(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        String key = buf.readString(MAX_STRING);
        int what = buf.readVarInt();
        if (what == TASK_ASSIGN) {
            UUID who = buf.readBoolean() ? buf.readUuid() : null;
            return new TaskEdit(project, key, what, who, null);
        }
        return new TaskEdit(project, key, TASK_STATE, null, Task.State.of(buf.readVarInt()));
    }

    public record TaskList(String project, java.util.List<Task> cards) {
    }

    public static void writeTasks(PacketByteBuf buf, Project project) {
        buf.writeString(project.name(), MAX_STRING);
        buf.writeVarInt(project.tasks().cards().size());
        project.tasks().cards().forEach(t -> writeTask(buf, t, true));
    }

    public static TaskList readTasks(PacketByteBuf buf) {
        String name = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), Tasks.MAX);
        java.util.List<Task> cards = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            cards.add(readTask(buf, true));
        }
        return new TaskList(name, cards);
    }

    // ---- 25: project chat, the summary for players coming back ----

    /** project, text: a chat message for the people of a project. */
    public static final Identifier CHAT_SEND = id("chat_send");
    /** Server to everybody: project, time, author, text (the client shows it to the people of that project). */
    public static final Identifier CHAT = id("chat");
    /** project: asks for the last messages of a project (answered with CHAT_LOG). */
    public static final Identifier CHAT_LOG_REQUEST = id("chat_log_request");
    /** Server to one player: project and its last messages. */
    public static final Identifier CHAT_LOG = id("chat_log");
    /** Server to one player who comes back: what happened while they were away ({@link Welcome}). */
    public static final Identifier WELCOME = id("welcome");

    public record ChatLine(String project, ProjectChat.Message message) {
    }

    public static void writeChat(PacketByteBuf buf, String project, ProjectChat.Message m) {
        buf.writeString(project, MAX_STRING);
        buf.writeLong(m.time());
        buf.writeUuid(m.author());
        buf.writeString(m.text(), MAX_STRING);
    }

    public static ChatLine readChat(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        long time = buf.readLong();
        UUID author = buf.readUuid();
        return new ChatLine(project, new ProjectChat.Message(time, author, ProjectChat.clean(buf.readString(MAX_STRING))));
    }

    public record ChatLog(String project, java.util.List<ProjectChat.Message> messages) {
    }

    public static void writeChatLog(PacketByteBuf buf, String project, java.util.List<ProjectChat.Message> list) {
        buf.writeString(project, MAX_STRING);
        int n = Math.min(list.size(), ProjectChat.KEEP);
        buf.writeVarInt(n);
        for (int i = list.size() - n; i < list.size(); i++) {
            ProjectChat.Message m = list.get(i);
            buf.writeLong(m.time());
            buf.writeUuid(m.author());
            buf.writeString(m.text(), MAX_STRING);
        }
    }

    public static ChatLog readChatLog(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        int n = Math.min(buf.readVarInt(), ProjectChat.KEEP);
        java.util.List<ProjectChat.Message> list = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            long time = buf.readLong();
            UUID author = buf.readUuid();
            list.add(new ProjectChat.Message(time, author, ProjectChat.clean(buf.readString(MAX_STRING))));
        }
        return new ChatLog(project, list);
    }

    public static void writeWelcome(PacketByteBuf buf, long awayMs, java.util.List<Welcome.Line> lines) {
        buf.writeVarLong(awayMs);
        buf.writeVarInt(Math.min(lines.size(), Welcome.MAX_LINES));
        lines.stream().limit(Welcome.MAX_LINES).forEach(l -> {
            buf.writeString(l.project(), MAX_STRING);
            buf.writeVarInt(l.people());
            buf.writeVarInt(l.collected());
            buf.writeVarInt(l.itemsDone());
            buf.writeBoolean(l.finished());
            buf.writeVarInt(l.myTasks());
            buf.writeVarInt(l.myLeft());
        });
    }

    public record WelcomeData(long awayMs, java.util.List<Welcome.Line> lines) {
    }

    public static WelcomeData readWelcome(PacketByteBuf buf) {
        long away = buf.readVarLong();
        int n = Math.min(buf.readVarInt(), Welcome.MAX_LINES);
        java.util.List<Welcome.Line> lines = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            lines.add(new Welcome.Line(buf.readString(MAX_STRING), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readBoolean(), buf.readVarInt(), buf.readVarInt()));
        }
        return new WelcomeData(away, lines);
    }

    // ---- 25: completion guesses, stale assignments, teammates in the 3D preview ----

    /** Server to everybody: for each project, pieces per day and the expected time of completion ({@link Eta}). */
    public static final Identifier ETA = id("eta");
    /** Server to everybody: project, its idle days (-1 = the server's), the server's days, and the deadlines. */
    public static final Identifier RELEASE_RULES = id("release_rules");
    /** project, days (-1 = the server's): after how many idle days assignments with nothing collected are dropped. */
    public static final Identifier IDLE_DAYS = id("idle_days");
    /** project, item, player, time (0 = none): the deadline of one assignment. */
    public static final Identifier DEADLINE = id("deadline");
    /** boolean: the 3D preview was opened (true) or closed. */
    public static final Identifier WATCH_POSITIONS = id("watch_positions");
    /** Server to a watcher, every second: the other players of the same world with this mod and where they are. */
    public static final Identifier POSITIONS = id("positions");

    public static final int MAX_POSITIONS = 64;

    public record EtaEntry(String project, Eta.Guess guess) {
    }

    public static void writeEta(PacketByteBuf buf, java.util.List<EtaEntry> list) {
        int n = Math.min(list.size(), ProjectRegistry.MAX_PROJECTS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buf.writeString(list.get(i).project(), MAX_STRING);
            buf.writeVarInt(list.get(i).guess().perDay());
            buf.writeVarLong(list.get(i).guess().at());
        }
    }

    public static java.util.List<EtaEntry> readEta(PacketByteBuf buf) {
        int n = Math.min(buf.readVarInt(), ProjectRegistry.MAX_PROJECTS);
        java.util.List<EtaEntry> out = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(new EtaEntry(buf.readString(MAX_STRING), new Eta.Guess(buf.readVarInt(), buf.readVarLong())));
        }
        return out;
    }

    public record ReleaseRules(String project, int days, int serverDays, java.util.Map<String, Long> deadlines) {
    }

    public static void writeReleaseRules(PacketByteBuf buf, ReleaseRules r) {
        buf.writeString(r.project(), MAX_STRING);
        buf.writeVarInt(r.days() + 1);
        buf.writeVarInt(r.serverDays());
        int n = Math.min(r.deadlines().size(), Project.MAX_ITEMS);
        buf.writeVarInt(n);
        r.deadlines().entrySet().stream().limit(n).forEach(e -> {
            buf.writeString(e.getKey(), MAX_STRING);
            buf.writeVarLong(e.getValue());
        });
    }

    public static ReleaseRules readReleaseRules(PacketByteBuf buf) {
        String project = buf.readString(MAX_STRING);
        int days = buf.readVarInt() - 1;
        int serverDays = buf.readVarInt();
        int n = Math.min(buf.readVarInt(), Project.MAX_ITEMS);
        java.util.Map<String, Long> deadlines = new java.util.LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            deadlines.put(buf.readString(MAX_STRING), buf.readVarLong());
        }
        return new ReleaseRules(project, days, serverDays, deadlines);
    }

    public record Position(UUID player, double x, double y, double z) {
    }

    public static void writePositions(PacketByteBuf buf, java.util.List<Position> list) {
        int n = Math.min(list.size(), MAX_POSITIONS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            Position p = list.get(i);
            buf.writeUuid(p.player());
            buf.writeDouble(p.x());
            buf.writeDouble(p.y());
            buf.writeDouble(p.z());
        }
    }

    public static java.util.List<Position> readPositions(PacketByteBuf buf) {
        int n = Math.min(buf.readVarInt(), MAX_POSITIONS);
        java.util.List<Position> out = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(new Position(buf.readUuid(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        return out;
    }

    /**
     * Server to one player, only from the Paper plugin: the features it cannot offer (they need the world), so the
     * client greys them out. A server with the mod never sends it.
     */
    public static final Identifier SERVER_LIMITS = id("server_limits");

    /**
     * Server to client, only from the Paper plugin (26): one piece of a packet longer than a plugin message may be
     * ({@link Parts}). The client puts the pieces together and handles the packet on its own channel.
     */
    public static final Identifier PART = id("part");

    public static void writePart(PacketByteBuf buf, Parts.Part part) {
        buf.writeString(part.channel(), MAX_STRING);
        buf.writeVarInt(part.id());
        buf.writeVarInt(part.index());
        buf.writeVarInt(part.count());
        buf.writeByteArray(part.bytes());
    }

    public static Parts.Part readPart(PacketByteBuf buf) {
        String channel = buf.readString(MAX_STRING);
        int id = buf.readVarInt();
        int index = buf.readVarInt();
        int count = buf.readVarInt();
        return new Parts.Part(channel, id, index, count, buf.readByteArray(Parts.SIZE));
    }
    public static final java.util.List<String> PAPER_LIMITS = java.util.List.of("storage", "zones", "trade", "placed", "web",
            "discord", "chest", "replay");

    public static void writeServerLimits(PacketByteBuf buf, java.util.List<String> list) {
        buf.writeVarInt(Math.min(list.size(), 64));
        list.stream().limit(64).forEach(s -> buf.writeString(s, MAX_STRING));
    }

    public static java.util.List<String> readServerLimits(PacketByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 64);
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(buf.readString(MAX_STRING));
        }
        return out;
    }
}
