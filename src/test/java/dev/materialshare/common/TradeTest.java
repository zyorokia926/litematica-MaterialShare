package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.*;

import dev.materialshare.server.MaterialShareState;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

class TradeTest {
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID C = UUID.fromString("00000000-0000-0000-0000-00000000000c");
    private static final String BRICKS = "minecraft:stone_bricks";
    private static final String GLASS = "minecraft:glass";

    /** "castle" has spare bricks (offered by A, and 200 in its storage beyond its needs); "tower" misses 320 bricks. */
    private static List<Project> sample() {
        Project castle = new Project("castle");
        castle.merge(Map.of(BRICKS, 100, GLASS, 10));
        castle.setClaim(A, BRICKS, true);
        castle.setCollected(A, BRICKS, 100);
        castle.setDelivered(A, BRICKS, 100);
        castle.storage().setChunk("overworld|0,0", Map.of(BRICKS, 300));
        castle.setSurplus(A, BRICKS, 500);
        Project tower = new Project("tower");
        tower.merge(Map.of(BRICKS, 400));
        tower.setClaim(B, BRICKS, true);
        tower.setCollected(B, BRICKS, 80);
        tower.touch(A, 1);
        return List.of(castle, tower);
    }

    @Test
    void matchesSpareWithMissing() {
        List<Trade.Proposal> list = Trade.find(sample(), A, "tower");
        assertEquals(2, list.size());
        Trade.Proposal offer = list.stream().filter(p -> !p.fromStorage()).findFirst().orElseThrow();
        assertEquals(new Trade.Proposal("castle", BRICKS, A, 500, "tower", 320), offer);
        Trade.Proposal storage = list.stream().filter(Trade.Proposal::fromStorage).findFirst().orElseThrow();
        assertEquals(200, storage.spare()); // 300 in the chests, 100 of them needed by the castle itself
        assertEquals(320, storage.missing());
    }

    @Test
    void onlyProjectsThePlayerTakesPartIn() {
        assertTrue(Trade.find(sample(), C, "").isEmpty());
        // B is only in the tower: the castle is not theirs to see
        assertTrue(Trade.find(sample(), B, "").isEmpty());
        List<Project> projects = sample();
        projects.get(0).setArchived(true);
        assertTrue(Trade.find(projects, A, "").isEmpty());
    }

    @Test
    void storageSpareCountsWhatPlayersStillHold() {
        Project p = new Project("p");
        p.merge(Map.of(BRICKS, 100));
        p.setClaim(A, BRICKS, true);
        p.setCollected(A, BRICKS, 60); // held by A, not in the storage
        Map<String, Integer> stock = Map.of(BRICKS, 70, GLASS, 5);
        assertEquals(30, Trade.storageSpare(p, BRICKS, stock)); // 100 - 60 held = 40 still needed from the storage
        assertEquals(5, Trade.storageSpare(p, GLASS, stock)); // not used at all: everything is spare
        p.storage().lend(GLASS, 3);
        assertEquals(2, Trade.storageSpare(p, GLASS, stock));
    }

    @Test
    void takingFromAnOfferMovesCounts() {
        List<Project> projects = sample();
        Project castle = projects.get(0);
        Project tower = projects.get(1);
        assertEquals(320, Trade.take(castle, tower, BRICKS, A, A, 1000)); // never more than is missing
        assertEquals(320, tower.items().get(BRICKS).claims().get(A)); // A was assigned on the way
        assertEquals(180, castle.surplus().get(BRICKS).get(A));
        assertEquals(0, Trade.take(castle, tower, BRICKS, A, A, 10)); // nothing missing any more
        assertTrue(Trade.find(projects, A, "").isEmpty());
    }

    @Test
    void takingFromAStorageIsNotOfferedTwice() {
        List<Project> projects = sample();
        Project castle = projects.get(0);
        Project tower = projects.get(1);
        castle.setSurplus(A, BRICKS, 0);
        assertEquals(150, Trade.take(castle, tower, BRICKS, null, A, 150));
        assertEquals(150, castle.storage().lentOf(BRICKS));
        Trade.Proposal left = Trade.find(projects, A, "").get(0);
        assertEquals(50, left.spare());
        assertEquals(170, left.missing());
        // somebody takes 120 bricks out of the chests: 120 of the promised pieces are settled
        castle.storage().setChunk("overworld|0,0", Map.of(BRICKS, 180));
        assertEquals(30, castle.storage().lentOf(BRICKS));
        assertEquals(50, Trade.storageSpare(castle, BRICKS, castle.storage().totals()));
        castle.storage().setChunk("overworld|0,0", Map.of());
        assertEquals(0, castle.storage().lentOf(BRICKS));
    }

    @Test
    void refusedWithoutAnythingToMove() {
        List<Project> projects = sample();
        Project castle = projects.get(0);
        Project tower = projects.get(1);
        assertEquals(0, Trade.take(castle, castle, BRICKS, A, A, 5));
        assertEquals(0, Trade.take(castle, tower, GLASS, A, A, 5)); // the tower does not use glass
        assertEquals(0, Trade.take(castle, tower, BRICKS, C, A, 5)); // C offered nothing
        tower.setArchived(true);
        assertEquals(0, Trade.take(castle, tower, BRICKS, A, A, 5));
    }

    @Test
    void packetsAndSavedDataKeepEverything() {
        List<Trade.Proposal> list = Trade.find(sample(), A, "tower");
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeTrades(buf, list);
        assertEquals(list, Packets.readTrades(buf));
        assertEquals(0, buf.readableBytes());

        Packets.TradeTake take = new Packets.TradeTake("castle", BRICKS, null, "tower", 64);
        Packets.writeTradeTake(buf, take);
        assertEquals(take, Packets.readTradeTake(buf));

        History.Event give = new History.Event(5L, A, History.Kind.TRADE_GIVE, BRICKS, null, 64, "tower");
        Packets.writeHistory(buf, "castle", List.of(give));
        assertEquals(List.of(give), Packets.readHistory(buf).events());
        Packets.writeFeed(buf, List.of(new Packets.FeedEntry("castle", give)));
        assertEquals("tower", Packets.readFeed(buf).get(0).event().other());

        MaterialShareState state = new MaterialShareState();
        Project p = state.registry().getOrCreate("castle");
        p.history().add(give);
        p.storage().setChunk("overworld|0,0", Map.of(BRICKS, 300));
        p.storage().lend(BRICKS, 40);
        NbtCompound nbt = state.writeNbt(new NbtCompound());
        Project back = MaterialShareState.fromNbt(nbt).registry().get("castle").orElseThrow();
        assertEquals(List.of(give), back.history().events());
        assertEquals(40, back.storage().lentOf(BRICKS));
    }

    @Test
    void historyLinesNameTheOtherProject() {
        Translator tr = (key, args) -> key + java.util.Arrays.toString(args);
        String give = HistoryText.describe(new History.Event(0, A, History.Kind.TRADE_GIVE, BRICKS, null, 64, "tower"),
                id -> "Ann", s -> "Bricks", tr);
        assertTrue(give.contains("trade.give.storage") && give.contains("tower") && give.contains("64"), give);
        String get = HistoryText.describe(new History.Event(0, A, History.Kind.TRADE_GET, BRICKS, A, 64, "castle"),
                id -> "Ann", s -> "Bricks", tr);
        assertTrue(get.contains("trade.get") && get.contains("castle"), get);
    }
}
