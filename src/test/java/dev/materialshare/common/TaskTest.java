package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.*;

import dev.materialshare.server.MaterialShareState;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

class TaskTest {
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private static final class Book implements TaskPlanner.Recipes {
        final Map<String, List<TaskPlanner.Recipe>> byOutput = new HashMap<>();

        Book add(String out, Task.Kind kind, int n, Object... ingredients) {
            Map<String, Integer> in = new LinkedHashMap<>();
            for (int i = 0; i < ingredients.length; i += 2) {
                in.put("minecraft:" + ingredients[i], (Integer) ingredients[i + 1]);
            }
            byOutput.computeIfAbsent("minecraft:" + out, k -> new ArrayList<>()).add(new TaskPlanner.Recipe(kind, n, in));
            return this;
        }

        @Override
        public List<TaskPlanner.Recipe> recipesFor(String itemId) {
            return byOutput.getOrDefault(itemId, List.of());
        }
    }

    private static Book vanilla() {
        return new Book()
                .add("stone", Task.Kind.SMELT, 1, "cobblestone", 1)
                .add("stone_bricks", Task.Kind.CRAFT, 4, "stone", 4)
                .add("stone_bricks", Task.Kind.CUT, 1, "stone", 1)
                // crafting: 6 bricks -> 4 stairs (1.5 each); stonecutter: 1 -> 1, so the stonecutter wins
                .add("stone_brick_stairs", Task.Kind.CRAFT, 4, "stone_bricks", 6)
                .add("stone_brick_stairs", Task.Kind.CUT, 1, "stone_bricks", 1)
                .add("iron_ingot", Task.Kind.SMELT, 1, "iron_ore", 1)
                .add("iron_ingot", Task.Kind.SMELT, 1, "raw_iron", 1)
                .add("iron_ingot", Task.Kind.CRAFT, 9, "iron_block", 1)
                .add("iron_block", Task.Kind.CRAFT, 1, "iron_ingot", 9)
                .add("oak_planks", Task.Kind.CRAFT, 4, "oak_log", 1)
                .add("glass", Task.Kind.SMELT, 1, "sand", 1);
    }

    private static Map<String, Task> byKey(List<Task> tasks) {
        Map<String, Task> map = new LinkedHashMap<>();
        tasks.forEach(t -> map.put(t.key(), t));
        return map;
    }

    @Test
    void plansCraftingSmeltingCuttingAndFinding() {
        Map<String, Integer> wanted = new LinkedHashMap<>();
        wanted.put("minecraft:stone_brick_stairs", 10);
        wanted.put("minecraft:iron_block", 2);
        wanted.put("minecraft:oak_planks", 6);
        wanted.put("minecraft:dirt", 300);
        Map<String, Task> plan = byKey(TaskPlanner.plan(wanted, Map.of(), vanilla()));

        Task stairs = plan.get("cut:minecraft:stone_brick_stairs");
        assertNotNull(stairs, plan.keySet().toString());
        assertEquals(10, stairs.count());
        assertEquals(Map.of("minecraft:stone_bricks", 10), stairs.ingredients());
        // 10 bricks: crafting (4 stone -> 4) and the stonecutter cost the same per piece, so crafting stays
        assertEquals(12, plan.get("craft:minecraft:stone_bricks").count());
        assertEquals(12, plan.get("smelt:minecraft:stone").count());
        assertEquals(2, plan.get("smelt:minecraft:stone").coal());
        assertEquals(12, plan.get("gather:minecraft:cobblestone").count());

        // iron: blocks are crafted from ingots, ingots smelted from raw iron (not ores, not back from blocks)
        assertEquals(2, plan.get("craft:minecraft:iron_block").count());
        assertEquals(18, plan.get("smelt:minecraft:iron_ingot").count());
        assertEquals(Map.of("minecraft:raw_iron", 18), plan.get("smelt:minecraft:iron_ingot").ingredients());
        assertEquals(18, plan.get("gather:minecraft:raw_iron").count());
        assertFalse(plan.containsKey("gather:minecraft:iron_ore"));

        // planks: 2 crafts make 8 (2 spare), from 2 logs
        assertEquals(8, plan.get("craft:minecraft:oak_planks").count());
        assertEquals(2, plan.get("gather:minecraft:oak_log").count());
        assertEquals(300, plan.get("gather:minecraft:dirt").count());

        // the cards come in the order of the work: find, smelt, cut, craft
        List<Task> ordered = TaskPlanner.plan(wanted, Map.of(), vanilla());
        for (int i = 1; i < ordered.size(); i++) {
            assertTrue(ordered.get(i - 1).kind().compareTo(ordered.get(i).kind()) <= 0);
        }
        assertEquals(Task.Kind.GATHER, ordered.get(0).kind());
        assertEquals("minecraft:dirt", ordered.get(0).output());
    }

    @Test
    void thingsAtHandAreUsedFirst() {
        Map<String, Task> plan = byKey(TaskPlanner.plan(Map.of("minecraft:stone_bricks", 8), Map.of("minecraft:stone", 5),
                vanilla()));
        assertEquals(8, plan.get("craft:minecraft:stone_bricks").count());
        // 8 stone needed, 5 lie in the storage
        assertEquals(3, plan.get("smelt:minecraft:stone").count());
        assertEquals(3, plan.get("gather:minecraft:cobblestone").count());
    }

    @Test
    void missingSubtractsCollectedAndStorageBeyondHandedIn() {
        Project p = new Project("castle");
        p.merge(Map.of("minecraft:stone", 100, "minecraft:glass", 10, "minecraft:dirt", 5));
        p.setClaim(A, "minecraft:stone", true);
        p.setCollected(A, "minecraft:stone", 30);
        p.setDelivered(A, "minecraft:stone", 20);
        p.setClaim(A, "minecraft:dirt", true);
        p.setCollected(A, "minecraft:dirt", 5);
        // 50 stone in the chests: 20 of them were handed in (already collected), 30 more are extra
        Map<String, Integer> stock = Map.of("minecraft:stone", 50, "minecraft:cobblestone", 64);
        Map<String, Integer> missing = TaskPlanner.missing(p, stock);
        assertEquals(40, missing.get("minecraft:stone"));
        assertEquals(10, missing.get("minecraft:glass"));
        assertFalse(missing.containsKey("minecraft:dirt"));
        assertEquals(Map.of("minecraft:cobblestone", 64), TaskPlanner.spare(p, stock));
    }

    @Test
    void newPlanKeepsPlayersAndStates() {
        Tasks tasks = new Tasks();
        tasks.replace(List.of(Task.of(Task.Kind.SMELT, "minecraft:stone", 64, Map.of("minecraft:cobblestone", 64), A, Task.State.DONE),
                Task.of(Task.Kind.GATHER, "minecraft:sand", 10, Map.of(), null, Task.State.TODO)));
        // a fresh plan never brings players or states of its own
        assertNull(tasks.get("smelt:minecraft:stone").orElseThrow().assignee());
        assertTrue(tasks.assign("smelt:minecraft:stone", A));
        assertFalse(tasks.assign("smelt:minecraft:stone", A));
        assertTrue(tasks.setState("smelt:minecraft:stone", Task.State.DOING));
        assertTrue(tasks.assign("gather:minecraft:sand", B));
        assertFalse(tasks.assign("craft:minecraft:nothing", B));

        tasks.replace(List.of(Task.of(Task.Kind.SMELT, "minecraft:stone", 20, Map.of("minecraft:cobblestone", 20), null, null),
                Task.of(Task.Kind.GATHER, "minecraft:cobblestone", 20, Map.of(), null, null),
                Task.of(Task.Kind.GATHER, "minecraft:cobblestone", 5, Map.of(), null, null),
                Task.of(Task.Kind.GATHER, "not an id", 5, Map.of(), null, null)));
        assertEquals(2, tasks.cards().size());
        Task stone = tasks.get("smelt:minecraft:stone").orElseThrow();
        assertEquals(20, stone.count());
        assertEquals(A, stone.assignee());
        assertEquals(Task.State.DOING, stone.state());
        assertTrue(tasks.get("gather:minecraft:sand").isEmpty());
        assertEquals(List.of(stone), tasks.openFor(A));
        assertEquals(List.of(), tasks.openFor(B));
    }

    @Test
    void atMostThreeHundredCards() {
        List<Task> many = new ArrayList<>();
        for (int i = 0; i < Tasks.MAX + 20; i++) {
            many.add(Task.of(Task.Kind.GATHER, "minecraft:item" + i, 1, Map.of(), null, null));
        }
        Tasks tasks = new Tasks();
        assertEquals(Tasks.MAX, tasks.replace(many));
        assertEquals(Tasks.MAX, Packets.taskParts("p", many).stream().mapToInt(part -> part.cards().size()).sum());
    }

    @Test
    void packetsRoundTripInParts() {
        List<Task> plan = new ArrayList<>();
        for (int i = 0; i < 95; i++) {
            Map<String, Integer> in = new LinkedHashMap<>();
            for (int j = 0; j < Task.MAX_INGREDIENTS; j++) {
                in.put("somemod:a_rather_long_ingredient_name_number_" + j, 64 * 9);
            }
            plan.add(Task.of(Task.Kind.CRAFT, "somemod:a_rather_long_output_name_" + i, 1000, in, null, null));
        }
        List<Packets.TaskPart> parts = Packets.taskParts("castle", plan);
        assertEquals(3, parts.size());
        assertTrue(parts.get(0).first());
        assertFalse(parts.get(0).last());
        assertTrue(parts.get(2).last());
        List<Task> back = new ArrayList<>();
        for (Packets.TaskPart part : parts) {
            PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
            Packets.writeTaskPart(buf, part);
            assertTrue(buf.readableBytes() < 32767, "part fits the client limit: " + buf.readableBytes());
            back.addAll(Packets.readTaskPart(buf).cards());
        }
        assertEquals(plan, back);

        List<Packets.TaskPart> empty = Packets.taskParts("castle", List.of());
        assertEquals(1, empty.size());
        assertTrue(empty.get(0).first() && empty.get(0).last());

        PacketByteBuf edit = new PacketByteBuf(Unpooled.buffer());
        Packets.writeTaskEdit(edit, new Packets.TaskEdit("castle", "smelt:minecraft:stone", Packets.TASK_ASSIGN, B, null));
        assertEquals(new Packets.TaskEdit("castle", "smelt:minecraft:stone", Packets.TASK_ASSIGN, B, null), Packets.readTaskEdit(edit));
        PacketByteBuf state = new PacketByteBuf(Unpooled.buffer());
        Packets.writeTaskEdit(state, new Packets.TaskEdit("castle", "k", Packets.TASK_STATE, null, Task.State.DONE));
        assertEquals(Task.State.DONE, Packets.readTaskEdit(state).state());
    }

    @Test
    void savedAndSentWithPlayersAndStates() {
        MaterialShareState state = new MaterialShareState();
        Project p = state.registry().getOrCreate("castle");
        p.merge(Map.of("minecraft:stone", 64));
        p.tasks().replace(List.of(Task.of(Task.Kind.SMELT, "minecraft:stone", 64, Map.of("minecraft:cobblestone", 64), null, null),
                Task.of(Task.Kind.GATHER, "minecraft:cobblestone", 64, Map.of(), null, null)));
        p.tasks().assign("smelt:minecraft:stone", A);
        p.tasks().setState("smelt:minecraft:stone", Task.State.DOING);

        Project restored = MaterialShareState.fromNbt(state.writeNbt(new NbtCompound())).registry().get("castle").orElseThrow();
        assertEquals(p.tasks().cards(), restored.tasks().cards());

        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        Packets.writeTasks(buf, p);
        Packets.TaskList list = Packets.readTasks(buf);
        assertEquals("castle", list.project());
        assertEquals(p.tasks().cards(), list.cards());

        // a rename keeps the plan, an empty copy starts without one
        assertEquals(p.tasks().cards(), p.copyAs("castle2", true, true).tasks().cards());
        assertTrue(p.copyAs("castle3", false, true).tasks().isEmpty());
    }
}
