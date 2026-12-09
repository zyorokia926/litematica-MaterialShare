package dev.materialshare.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.materialshare.client.config.Configs;
import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import dev.materialshare.common.Storage;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialCache;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * The site in the colours of the people: compares the selected Litematica placement with the world, a few columns of 16 x
 * 16 blocks each tick (only chunks that are loaded in both). Blocks not placed yet are painted in the colour of who
 * collects the item (several people: a pattern as big as their shares, grey: nobody); wrong blocks get a red outline.
 * The correctly placed pieces of each column are counted and sent to the server, which adds the columns up for
 * everybody.
 */
public final class SitePaint {
    /** Blocks looked at per tick: more while the colours are shown. */
    private static final int BUDGET_SHOWN = 40_000;
    private static final int BUDGET_QUIET = 8_000;
    /** Marks kept per column and drawn in all. */
    private static final int MAX_MARKS_PER_COLUMN = 4096;
    private static final int MAX_DRAWN = 12_000;
    private static final int SEND_EVERY_TICKS = 40;
    private static final int RED = 0xFFFF4040;
    /** Right block, wrong direction or state (a stair turned the other way, a slab on the wrong half). */
    private static final int ORANGE = 0xFFFFA030;
    /** Something stands where the schematic has air. */
    private static final int PURPLE = 0xFFC060FF;
    /** Marks of the kinds that are not "not placed yet" (those hold the item id). */
    static final String WRONG_STATE = "\u0001state";
    static final String EXTRA = "\u0001extra";
    /** Properties that change by themselves or by neighbours and are not worth an outline. */
    private static final java.util.Set<String> IGNORED = java.util.Set.of("distance", "persistent", "power", "powered", "triggered",
            "age", "stage", "moisture", "note", "occupied", "lit", "snowy", "has_book", "has_record", "honey_level", "bites",
            "charges", "level", "hatch", "eggs", "pickles", "candles", "rotation_hidden");

    private record Column(Map<String, Integer> placed, long[] marks, String[] items, int count) {
    }

    private static String placementKey;
    private static String project;
    private static final List<long[]> columns = new ArrayList<>();
    private static int cursor;
    private static final Map<Long, Column> scanned = new HashMap<>();
    private static final Map<String, Map<String, Integer>> sent = new HashMap<>();
    private static final Map<String, Map<String, Integer>> pending = new LinkedHashMap<>();
    private static int ticks;
    private static int lookVersion = -1;
    private static final Map<String, int[]> colorsOf = new HashMap<>();
    private static final Map<String, float[]> sharesOf = new HashMap<>();

    private SitePaint() {
    }

    private static boolean active() {
        return Configs.Generic.SHOW_SITE.getBooleanValue() || Configs.Generic.COUNT_PLACED.getBooleanValue();
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || !active()) {
            return;
        }
        SchematicPlacement placement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
        var schematicWorld = SchematicWorldHandler.getSchematicWorld();
        String name = placement == null ? null : StorageRender.shownProjects().stream().filter(ClientProjectCache::exists).findFirst().orElse(null);
        if (placement == null || schematicWorld == null || name == null || !placement.isEnabled() || !placement.isRenderingEnabled()) {
            reset(null, null);
            return;
        }
        int[] bounds = bounds(placement);
        if (bounds == null) {
            reset(null, null);
            return;
        }
        int x0 = bounds[0], y0 = bounds[1], z0 = bounds[2], x1 = bounds[3], y1 = bounds[4], z1 = bounds[5];
        String dim = client.world.getRegistryKey().getValue().toString();
        String key = name + "|" + dim + "|" + x0 + "," + y0 + "," + z0 + "," + x1 + "," + y1 + "," + z1;
        if (!key.equals(placementKey)) {
            reset(key, name);
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
                for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                    columns.add(new long[] {cx, cz});
                }
            }
        }
        // the columns nearest to the player first, so the colours appear where one stands
        int px = client.player.getBlockX() >> 4;
        int pz = client.player.getBlockZ() >> 4;
        if (cursor == 0) {
            columns.sort(Comparator.comparingLong(c -> Math.max(Math.abs(c[0] - px), Math.abs(c[1] - pz))));
        }
        int budget = Configs.Generic.SHOW_SITE.getBooleanValue() ? BUDGET_SHOWN : BUDGET_QUIET;
        int reach = Configs.Generic.SITE_DISTANCE.getIntegerValue() + 16;
        MaterialCache cache = MaterialCache.getInstance();
        boolean checkState = Configs.Generic.SITE_STATE.getBooleanValue();
        boolean extra = Configs.Generic.SITE_EXTRA.getBooleanValue();
        while (budget > 0 && !columns.isEmpty()) {
            long[] c = columns.get(cursor);
            cursor = (cursor + 1) % columns.size();
            int cx = (int) c[0];
            int cz = (int) c[1];
            if (!client.world.getChunkManager().isChunkLoaded(cx, cz) || !schematicWorld.getChunkManager().isChunkLoaded(cx, cz)) {
                budget -= 16;
                continue;
            }
            int bx0 = Math.max(x0, cx << 4), bx1 = Math.min(x1, (cx << 4) + 15);
            int bz0 = Math.max(z0, cz << 4), bz1 = Math.min(z1, (cz << 4) + 15);
            boolean near = Math.abs((cx << 4) + 8 - client.player.getBlockX()) <= reach
                    && Math.abs((cz << 4) + 8 - client.player.getBlockZ()) <= reach;
            Map<String, Integer> placed = new LinkedHashMap<>();
            long[] marks = new long[near ? 256 : 0];
            String[] items = new String[marks.length];
            int count = 0;
            boolean any = false;
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int y = y0; y <= y1; y++) {
                for (int z = bz0; z <= bz1; z++) {
                    for (int x = bx0; x <= bx1; x++) {
                        pos.set(x, y, z);
                        BlockState want = schematicWorld.getBlockState(pos);
                        if (want.isAir()) {
                            if (near && extra && count < MAX_MARKS_PER_COLUMN) {
                                BlockState have = client.world.getBlockState(pos);
                                if (!have.isAir() && have.getFluidState().isEmpty() && !dev.materialshare.McClientCompat.isReplaceable(have)) {
                                    if (count == marks.length) {
                                        marks = java.util.Arrays.copyOf(marks, Math.max(16, Math.min(MAX_MARKS_PER_COLUMN, marks.length * 2)));
                                        items = java.util.Arrays.copyOf(items, marks.length);
                                    }
                                    marks[count] = pos.asLong();
                                    items[count] = EXTRA;
                                    count++;
                                }
                            }
                            continue;
                        }
                        any = true;
                        BlockState have = client.world.getBlockState(pos);
                        List<ItemStack> stacks = cache.getItems(want);
                        String item = stacks.isEmpty() || stacks.get(0).isEmpty() ? null : Inventory.idOf(stacks.get(0));
                        if (have.getBlock() == want.getBlock()) {
                            for (ItemStack s : stacks) {
                                if (!s.isEmpty()) {
                                    placed.merge(Inventory.idOf(s), s.getCount(), Integer::sum);
                                }
                            }
                            if (near && checkState && have != want && count < MAX_MARKS_PER_COLUMN && stateDiffers(want, have)) {
                                if (count == marks.length) {
                                    marks = java.util.Arrays.copyOf(marks, Math.max(16, Math.min(MAX_MARKS_PER_COLUMN, marks.length * 2)));
                                    items = java.util.Arrays.copyOf(items, marks.length);
                                }
                                marks[count] = pos.asLong();
                                items[count] = WRONG_STATE;
                                count++;
                            }
                        } else if (near && count < MAX_MARKS_PER_COLUMN) {
                            if (count == marks.length) {
                                marks = java.util.Arrays.copyOf(marks, Math.max(16, Math.min(MAX_MARKS_PER_COLUMN, marks.length * 2)));
                                items = java.util.Arrays.copyOf(items, marks.length);
                            }
                            boolean missing = have.isAir() || !have.getFluidState().isEmpty();
                            marks[count] = pos.asLong();
                            items[count] = missing ? (item == null ? "" : item) : null; // null = wrong block
                            count++;
                        }
                    }
                }
            }
            budget -= (bx1 - bx0 + 1) * (bz1 - bz0 + 1) * (y1 - y0 + 1);
            scanned.put(c[0] << 32 ^ (c[1] & 0xffffffffL), new Column(placed, marks, items, count));
            if (any) {
                String chunk = Storage.chunkKey(dim, cx, cz);
                if (!placed.equals(sent.get(chunk))) {
                    sent.put(chunk, placed);
                    pending.put(chunk, placed);
                }
            }
        }
        if (++ticks % SEND_EVERY_TICKS == 0 && !pending.isEmpty() && Configs.Generic.COUNT_PLACED.getBooleanValue()) {
            ClientNet.sendPlaced(project, new LinkedHashMap<>(pending));
            pending.clear();
        }
    }

    /**
     * The box around the enabled sub-regions of a placement in the world (min x, y, z, max x, y, z), or null. Litematica's
     * own enclosing box is not always worked out, so the boxes of the sub-regions are joined here.
     */
    static int[] bounds(SchematicPlacement placement) {
        int[] r = null;
        var boxes = placement.getSubRegionBoxes(fi.dy.masa.litematica.schematic.placement.SubRegionPlacement.RequiredEnabled.PLACEMENT_ENABLED);
        for (var box : boxes.values()) {
            BlockPos a = box.getPos1();
            BlockPos b = box.getPos2();
            if (a == null || b == null) {
                continue;
            }
            int[] q = {Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ())};
            if (r == null) {
                r = q;
            } else {
                for (int i = 0; i < 3; i++) {
                    r[i] = Math.min(r[i], q[i]);
                    r[i + 3] = Math.max(r[i + 3], q[i + 3]);
                }
            }
        }
        return r;
    }

    private static void reset(String key, String name) {
        placementKey = key;
        project = name;
        columns.clear();
        cursor = 0;
        scanned.clear();
        pending.clear();
        if (key == null) {
            sent.clear();
        }
    }

    /** Marks of the columns near the player (for the probe, the HUD and the how-to): [not placed, wrong, wrong state, extra]. */
    static int[] markCounts() {
        int missing = 0;
        int wrong = 0;
        int state = 0;
        int extra = 0;
        for (Column c : scanned.values()) {
            for (int i = 0; i < c.count; i++) {
                String item = c.items[i];
                if (item == null) {
                    wrong++;
                } else if (item == WRONG_STATE) {
                    state++;
                } else if (item == EXTRA) {
                    extra++;
                } else {
                    missing++;
                }
            }
        }
        return new int[] {missing, wrong, state, extra};
    }

    /** True when the site is being compared (for the HUD line). */
    static boolean scanning() {
        return project != null && !scanned.isEmpty();
    }

    /** True when a property that matters (the facing, the half, the shape...) differs between the two states. */
    static boolean stateDiffers(BlockState want, BlockState have) {
        for (var property : want.getProperties()) {
            if (IGNORED.contains(property.getName()) || !have.contains(property)) {
                continue;
            }
            if (!want.get(property).equals(have.get(property))) {
                return true;
            }
        }
        return false;
    }

    /** The colours of the people of every item (sorted as on the 3D preview), worked out again when the project changes. */
    private static void look(Project p) {
        if (lookVersion == ClientProjectCache.version()) {
            return;
        }
        lookVersion = ClientProjectCache.version();
        colorsOf.clear();
        sharesOf.clear();
        List<UUID> ids = new ArrayList<>();
        for (Entry e : p.items().values()) {
            for (UUID u : e.claims().keySet()) {
                if (!ids.contains(u)) {
                    ids.add(u);
                }
            }
        }
        ids.sort(Comparator.comparing((UUID u) -> ClientProjectCache.nameOf(u).toLowerCase()).thenComparing(UUID::toString));
        p.items().forEach((item, e) -> {
            if (e.claims().isEmpty()) {
                return;
            }
            List<UUID> who = new ArrayList<>(e.claims().keySet());
            who.sort(Comparator.comparingInt(ids::indexOf));
            int[] colors = new int[who.size()];
            float[] shares = new float[who.size()];
            float total = 0;
            for (UUID u : who) {
                total += 1.0F + Math.max(e.claims().getOrDefault(u, 0), e.targets().getOrDefault(u, 0));
            }
            float sum = 0;
            for (int i = 0; i < who.size(); i++) {
                UUID u = who.get(i);
                colors[i] = Preview3dModel.PEOPLE[ids.indexOf(u) % Preview3dModel.PEOPLE.length];
                sum += (1.0F + Math.max(e.claims().getOrDefault(u, 0), e.targets().getOrDefault(u, 0))) / total;
                shares[i] = i == who.size() - 1 ? 1.0F : sum;
            }
            colorsOf.put(item, colors);
            sharesOf.put(item, shares);
        });
    }

    private static int colorAt(String item, long pos) {
        int[] colors = colorsOf.get(item);
        if (colors == null) {
            return Preview3dModel.UNASSIGNED | 0xFF000000;
        }
        float[] shares = sharesOf.get(item);
        long h = pos * 0x9E3779B97F4A7C15L;
        float f = ((h >>> 40) & 0xFFFF) / 65536.0F;
        for (int i = 0; i < colors.length; i++) {
            if (f < shares[i]) {
                return colors[i];
            }
        }
        return colors[colors.length - 1];
    }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || client.options.hudHidden || !Configs.Generic.SHOW_SITE.getBooleanValue()
                || project == null || scanned.isEmpty()) {
            return;
        }
        Project p = ClientProjectCache.get(project).orElse(null);
        if (p == null) {
            return;
        }
        look(p);
        int reach = Configs.Generic.SITE_DISTANCE.getIntegerValue();
        int reach2 = reach * reach;
        BlockPos me = client.player.getBlockPos();
        MatrixStack m = ctx.matrixStack();
        Vec3d cam = ctx.camera().getPos();
        m.push();
        m.translate(-cam.x, -cam.y, -cam.z);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        dev.materialshare.McClientCompat.useShaderPositionColor();
        BufferBuilder fill = Tessellator.getInstance().getBuffer();
        fill.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        List<Long> wrong = new ArrayList<>();
        List<Long> wrongState = new ArrayList<>();
        List<Long> extra = new ArrayList<>();
        int drawn = 0;
        for (Column c : scanned.values()) {
            for (int i = 0; i < c.count && drawn < MAX_DRAWN; i++) {
                long l = c.marks[i];
                int x = BlockPos.unpackLongX(l), y = BlockPos.unpackLongY(l), z = BlockPos.unpackLongZ(l);
                int dx = x - me.getX(), dy = y - me.getY(), dz = z - me.getZ();
                if (dx * dx + dy * dy + dz * dz > reach2) {
                    continue;
                }
                if (c.items[i] == null) {
                    wrong.add(l);
                    continue;
                }
                if (c.items[i] == WRONG_STATE) {
                    wrongState.add(l);
                    continue;
                }
                if (c.items[i] == EXTRA) {
                    extra.add(l);
                    continue;
                }
                int argb = colorAt(c.items[i], l);
                float r = (argb >> 16 & 255) / 255f, g = (argb >> 8 & 255) / 255f, bl = (argb & 255) / 255f;
                box(m, fill, x + 0.1f, y + 0.1f, z + 0.1f, x + 0.9f, y + 0.9f, z + 0.9f, r, g, bl, 0.38f);
                drawn++;
            }
        }
        Tessellator.getInstance().draw();
        RenderSystem.depthMask(true);
        if (!wrong.isEmpty() || !wrongState.isEmpty() || !extra.isEmpty()) {
            dev.materialshare.McClientCompat.useShaderLines();
            RenderSystem.lineWidth(2f);
            BufferBuilder lines = Tessellator.getInstance().getBuffer();
            lines.begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);
            outline(m, lines, wrong, RED);
            outline(m, lines, wrongState, ORANGE);
            outline(m, lines, extra, PURPLE);
            Tessellator.getInstance().draw();
            RenderSystem.lineWidth(1f);
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        m.pop();
    }

    private static void outline(MatrixStack m, BufferBuilder lines, List<Long> where, int color) {
        for (long l : where) {
            int x = BlockPos.unpackLongX(l), y = BlockPos.unpackLongY(l), z = BlockPos.unpackLongZ(l);
            WorldRenderer.drawBox(m, lines, x - 0.01, y - 0.01, z - 0.01, x + 1.01, y + 1.01, z + 1.01,
                    (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1f);
        }
    }

    private static void box(MatrixStack m, BufferBuilder b, float x1, float y1, float z1, float x2, float y2, float z2,
            float r, float g, float bl, float a) {
        var mat = m.peek().getPositionMatrix();
        float[][] faces = {
            {x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2},
            {x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1},
            {x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1},
            {x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2},
            {x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1},
            {x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2}};
        for (float[] v : faces) {
            for (int i = 0; i < 12; i += 3) {
                b.vertex(mat, v[i], v[i + 1], v[i + 2]).color(r, g, bl, a).next();
            }
        }
    }
}
