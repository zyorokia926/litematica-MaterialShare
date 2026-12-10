package dev.materialshare.client;

import dev.materialshare.NeoGfx3d;
import dev.materialshare.NeoGfx3d.Ints;
import fi.dy.masa.litematica.materials.MaterialCache;
import fi.dy.masa.litematica.materials.MaterialListBase;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

/**
 * The schematic of the 3D preview, made so that any size stays light (see メモ/19, "軽量化"):
 *
 * <ul>
 *   <li>the blocks are cut into cubes of 16 x 16 x 16 cells ("chunks"); a chunk of level L covers (16 * 2^L)^3 blocks with
 *   cells of 2^L blocks, so the chunks form an octree whose top chunk covers the whole schematic;</li>
 *   <li>level 0 draws the real block models (only the faces that can be seen), the levels above draw coloured boxes, one
 *   per cell, with the most common block of the cell, and faces of the same colour joined into one rectangle;</li>
 *   <li>which chunks are drawn is chosen every frame: only chunks on the screen, and a chunk is split into its 8 children
 *   only while one of its cells looks bigger than 2 pixels and the drawn faces stay under a ceiling (1 million);</li>
 *   <li>the chunks are built on background threads (nearest and biggest first) and sent to the graphics card a few
 *   milliseconds per frame; until the children are ready, the parent is drawn;</li>
 *   <li>a change of colours (mode, numbers of the project, chosen item) or of the visible height rebuilds only the chunks
 *   that hold a changed block, and the old picture stays until the new one is ready;</li>
 *   <li>the graphics memory is counted and the fine chunks not drawn for a while are dropped above a ceiling; with little
 *   free memory only coarse chunks are built.</li>
 * </ul>
 *
 * <p>All public methods are for the render thread; the background threads only read what does not change after loading.
 */
final class Preview3dModel {
    static final int MODE_NORMAL = 0;
    static final int MODE_PROGRESS = 1;
    static final int MODE_OWNER = 2;
    static final int MODE_SELECT = 3;
    /** Replay: the progress at a chosen time (placed, collected, left). */
    static final int MODE_REPLAY = 4;
    static final int REPLAY_COLLECTED = 0xFF4FD8C8;

    static final int TEX = 0;
    static final int TEX_TRANS = 1;
    static final int COL = 2;
    static final int COL_TRANS = 3;
    static final int GLOW_TEX = 4;
    static final int GLOW_COL = 5;
    static final int BUCKETS = 6;

    static final int MAX_FACES = 1_000_000;
    private static final long MAX_GPU_BYTES = 384L << 20;
    private static final long LOW_MEMORY = 256L << 20;
    private static final long UPLOAD_NANOS = 4_000_000L;
    private static final long EVICT_AFTER_MS = 2000;

    static final int GHOST = 0x8CA8D8FF;
    static final int UNASSIGNED = 0x66A0A6B4;
    static final int DIMMED = 0x30C8D8F0;
    static final int[] PEOPLE = {0xFF4FB4FF, 0xFFFF6FB3, 0xFF4BE38A, 0xFFFFD36B, 0xFF7E6CFF, 0xFFFF8C42, 0xFF38E1C9,
        0xFFFF5C7A, 0xFFB5E655, 0xFFC08CFF, 0xFF6FD3FF, 0xFFFFA8E0};

    private static final int[] DX = {0, 0, 0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0, 0, 0};
    private static final int[] DZ = {0, 0, -1, 1, 0, 0};
    private static final int[] AXIS = {1, 1, 2, 2, 0, 0};
    private static final int[] SIGN = {-1, 1, -1, 1, -1, 1};
    private static final float[] SHADE = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

    // ---- the schematic ----

    /** Where the blocks of a region come from (the schematic, or made up for measuring). */
    interface Blocks {
        BlockState get(int x, int y, int z);
    }

    private record Region(Blocks container, int x0, int y0, int z0, int sx, int sy, int sz) {
    }

    private final List<Region> regions = new ArrayList<>();
    /** Where the schematic is placed in the world and how it is turned (null for a made-up model). */
    private BlockPos place;
    private net.minecraft.util.BlockRotation rotation = net.minecraft.util.BlockRotation.NONE;
    private net.minecraft.util.BlockMirror mirror = net.minecraft.util.BlockMirror.NONE;
    private BlockPos min = BlockPos.ORIGIN;

    /**
     * A point of the world in the model's own units (the model is drawn as the schematic is, not turned), or null when
     * the model has no place in the world. Undoes Litematica's placement: rotate back, then mirror.
     */
    float[] modelPoint(double wx, double wy, double wz) {
        if (place == null) {
            return null;
        }
        double x = wx - place.getX();
        double y = wy - place.getY();
        double z = wz - place.getZ();
        double[] r = unturn(x, z, rotation, mirror);
        double rx = r[0];
        double rz = r[1];
        return new float[] {(float) (rx - min.getX()), (float) (y - min.getY()), (float) (rz - min.getZ())};
    }

    /** Undoes Litematica's turn and mirror of a placement for a point (x, z) relative to the placement's origin. */
    static double[] unturn(double x, double z, net.minecraft.util.BlockRotation rotation, net.minecraft.util.BlockMirror mirror) {
        double rx;
        double rz;
        // Litematica turns block positions (CLOCKWISE_90: x, z -> -z, x), so a block's cube [-z, -z + 1] comes back as
        // [z, z + 1]: a point is turned back with 1 - v where the block position is negated (not -v, one block off)
        switch (rotation) {
            case CLOCKWISE_90 -> {
                rx = z;
                rz = 1 - x;
            }
            case COUNTERCLOCKWISE_90 -> {
                rx = 1 - z;
                rz = x;
            }
            case CLOCKWISE_180 -> {
                rx = 1 - x;
                rz = 1 - z;
            }
            default -> {
                rx = x;
                rz = z;
            }
        }
        switch (mirror) {
            case LEFT_RIGHT -> rz = 1 - rz;
            case FRONT_BACK -> rx = 1 - rx;
            default -> {
            }
        }
        return new double[] {rx, rz};
    }

    final int sx;
    final int sy;
    final int sz;
    final int top;
    final long blockCount;

    // ---- the palette (0 = empty) ----

    private final ConcurrentHashMap<BlockState, Integer> ids = new ConcurrentHashMap<>();
    private final List<BlockState> states = new ArrayList<>();
    private BlockState[] pal;
    private boolean[] opaque;
    private boolean[] transLayer;
    private boolean[] hasModel;
    private int[] mapColor;
    private int[][] tints;
    private String[] itemOf;
    private List<?>[][] quadCache;
    /** Per item id, the palette entries (block states) that need it. */
    private final Map<String, BitSet> pidsOfItem = new HashMap<>();
    /** How many blocks of the schematic need each item (for the list of the "choose an item" mode). */
    final Map<String, Long> blocksOfItem = new HashMap<>();
    private long[] pidCounts;

    // ---- the coarse copy: level L >= 2, one cell = 2^L blocks, the most common block ----

    private char[][] pyr;
    private int[][] dims;

    // ---- loading ----

    private final ExecutorService exec;
    private final int threads;
    private final AtomicInteger bandsDone = new AtomicInteger();
    private int bandsTotal = 1;
    private volatile boolean loaded;
    private volatile Throwable failure;
    private boolean ready;
    private volatile boolean closed;

    // ---- the look and the visible height ----

    private Look look;
    private int lo;
    private int hi;

    // ---- chunks ----

    static final class Chunk {
        final int level;
        final int cx;
        final int cy;
        final int cz;
        final Object[] gpu = new Object[BUCKETS];
        final int[] verts = new int[BUCKETS];
        long bytes;
        int faces;
        BitSet materials;
        int needGen;
        int builtGen = -1;
        boolean building;
        long lastDrawn;
        long firstReady;
        float priority;

        Chunk(int level, int cx, int cy, int cz) {
            this.level = level;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
        }

        boolean hasMesh() {
            return builtGen >= 0;
        }

        boolean fresh() {
            return builtGen == needGen;
        }

        int size() {
            return 16 << level;
        }

        int originX() {
            return cx * size();
        }

        int originY() {
            return cy * size();
        }

        int originZ() {
            return cz * size();
        }
    }

    private record Mesh(Chunk chunk, int gen, int[][] data, int[] verts, int faces, BitSet materials) {
    }

    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final ConcurrentLinkedQueue<Mesh> done = new ConcurrentLinkedQueue<>();
    private final List<Chunk> wanted = new ArrayList<>();
    private final AtomicInteger inFlight = new AtomicInteger();
    private long gpuBytes;
    private int wantedCount;
    private int wantedFresh;

    private Preview3dModel(List<Region> regions, int sx, int sy, int sz) {
        this.regions.addAll(regions);
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        int max = Math.max(sx, Math.max(sy, sz));
        int t = 0;
        while ((16L << t) < max) {
            t++;
        }
        this.top = t;
        long count = 0;
        for (Region r : regions) {
            count += (long) r.sx * r.sy * r.sz;
        }
        this.blockCount = count;
        this.lo = 0;
        this.hi = sy - 1;
        this.threads = Math.max(1, Runtime.getRuntime().availableProcessors() - 2);
        this.exec = Executors.newFixedThreadPool(threads, r -> {
            Thread th = new Thread(r, "MaterialShare 3D preview");
            th.setDaemon(true);
            th.setPriority(Thread.MIN_PRIORITY);
            return th;
        });
        states.add(null);
    }

    /** The schematic of this material list, or empty when the list was not made for a placement. */
    static Optional<Preview3dModel> open(MaterialListBase list) {
        Optional<SchematicPlacement> placement = Zones.placementOf(list);
        if (placement.isEmpty()) {
            return Optional.empty();
        }
        LitematicaSchematic schematic = placement.get().getSchematic();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        List<Object[]> found = new ArrayList<>();
        for (String name : Zones.regions(list, placement.get())) {
            LitematicaBlockStateContainer container = schematic.getSubRegionContainer(name);
            if (container == null) {
                continue;
            }
            BlockPos pos = schematic.getSubRegionPosition(name);
            BlockPos size = schematic.getAreaSize(name);
            Vec3i cs = container.getSize();
            int x0 = size.getX() < 0 ? pos.getX() + size.getX() + 1 : pos.getX();
            int y0 = size.getY() < 0 ? pos.getY() + size.getY() + 1 : pos.getY();
            int z0 = size.getZ() < 0 ? pos.getZ() + size.getZ() + 1 : pos.getZ();
            minX = Math.min(minX, x0);
            minY = Math.min(minY, y0);
            minZ = Math.min(minZ, z0);
            maxX = Math.max(maxX, x0 + cs.getX());
            maxY = Math.max(maxY, y0 + cs.getY());
            maxZ = Math.max(maxZ, z0 + cs.getZ());
            found.add(new Object[] {container, x0, y0, z0, cs.getX(), cs.getY(), cs.getZ()});
        }
        if (found.isEmpty()) {
            return Optional.empty();
        }
        // layer 1 is the bottom of the whole schematic (as the zones count it), even when only one part is shown
        int bottom = Zones.bottom(schematic);
        minY = Math.min(minY, bottom);
        List<Region> regions = new ArrayList<>();
        for (Object[] f : found) {
            LitematicaBlockStateContainer container = (LitematicaBlockStateContainer) f[0];
            regions.add(new Region(container::get, (int) f[1] - minX, (int) f[2] - minY, (int) f[3] - minZ,
                    (int) f[4], (int) f[5], (int) f[6]));
        }
        Preview3dModel model = new Preview3dModel(regions, maxX - minX, maxY - minY, maxZ - minZ);
        model.place = placement.get().getOrigin();
        model.rotation = placement.get().getRotation();
        model.mirror = placement.get().getMirror();
        model.min = new BlockPos(minX, minY, minZ);
        model.startLoading();
        return Optional.of(model);
    }

    /**
     * A made-up landscape of {@code sx * sy * sz} blocks (hills of grass, dirt and stone, a lake, glass towers), only to
     * measure how heavy big schematics are (メモ/19, 8).
     */
    static Preview3dModel synthetic(int sx, int sy, int sz) {
        BlockState stone = net.minecraft.block.Blocks.STONE.getDefaultState();
        BlockState dirt = net.minecraft.block.Blocks.DIRT.getDefaultState();
        BlockState grass = net.minecraft.block.Blocks.GRASS_BLOCK.getDefaultState();
        BlockState water = net.minecraft.block.Blocks.WATER.getDefaultState();
        BlockState glass = net.minecraft.block.Blocks.GLASS.getDefaultState();
        BlockState planks = net.minecraft.block.Blocks.OAK_PLANKS.getDefaultState();
        int sea = Math.max(2, sy / 5);
        Blocks land = (x, y, z) -> {
            int h = (int) (sy * 0.35 + sy * 0.15 * Math.sin(x / 23.0) * Math.cos(z / 31.0) + sy * 0.05 * Math.sin((x + z) / 7.0));
            if (y < h - 4) {
                return stone;
            }
            if (y < h) {
                return dirt;
            }
            if (y == h) {
                return grass;
            }
            if (y <= sea) {
                return water;
            }
            if (x % 40 < 6 && z % 40 < 6 && y < h + sy / 3) {
                return (x % 40 == 0 || z % 40 == 0 || x % 40 == 5 || z % 40 == 5) ? glass : (y % 4 == 0 ? planks : null);
            }
            return null;
        };
        Preview3dModel model = new Preview3dModel(List.of(new Region(land, 0, 0, 0, sx, sy, sz)), sx, sy, sz);
        model.startLoading();
        return model;
    }

    // ---- reading blocks ----

    private BlockState get(int x, int y, int z) {
        for (Region r : regions) {
            int lx = x - r.x0;
            int ly = y - r.y0;
            int lz = z - r.z0;
            if (lx >= 0 && ly >= 0 && lz >= 0 && lx < r.sx && ly < r.sy && lz < r.sz) {
                BlockState s = r.container.get(lx, ly, lz);
                if (s != null && !s.isAir()) {
                    return s;
                }
            }
        }
        return null;
    }

    private int pidOf(BlockState s) {
        if (s == null) {
            return 0;
        }
        Integer id = ids.get(s);
        if (id != null) {
            return id;
        }
        return ids.computeIfAbsent(s, k -> {
            synchronized (states) {
                states.add(k);
                return states.size() - 1;
            }
        });
    }

    private int blockPid(int x, int y, int z, int lo, int hi) {
        if (x < 0 || z < 0 || y < lo || y > hi || x >= sx || z >= sz || y < 0 || y >= sy) {
            return 0;
        }
        return pidOf(get(x, y, z));
    }

    private static int majority(int[] values, int n) {
        int cand = 0;
        int count = 0;
        for (int i = 0; i < n; i++) {
            int v = values[i];
            if (v == 0) {
                continue;
            }
            if (count == 0) {
                cand = v;
                count = 1;
            } else if (v == cand) {
                count++;
            } else {
                count--;
            }
        }
        return cand;
    }

    /** The block (palette entry) of a cell of level {@code level}; 0 = empty or outside the visible height. */
    private int cellPid(int level, int x, int y, int z, int lo, int hi, int[] scratch) {
        if (level == 0) {
            return blockPid(x, y, z, lo, hi);
        }
        int cell = 1 << level;
        int y0 = y * cell;
        if (x < 0 || y < 0 || z < 0 || y0 > hi || y0 + cell - 1 < lo) {
            return 0;
        }
        if (level == 1) {
            int n = 0;
            for (int dy = 0; dy < 2; dy++) {
                for (int dz = 0; dz < 2; dz++) {
                    for (int dx = 0; dx < 2; dx++) {
                        scratch[n++] = blockPid(x * 2 + dx, y0 + dy, z * 2 + dz, lo, hi);
                    }
                }
            }
            return majority(scratch, n);
        }
        int[] d = dims[level];
        if (x >= d[0] || y >= d[1] || z >= d[2]) {
            return 0;
        }
        return pyr[level][(y * d[2] + z) * d[0] + x];
    }

    // ---- loading: the coarse copy, in bands of 4 layers on all threads ----

    private void startLoading() {
        int levels = Math.max(2, top) + 1;
        pyr = new char[levels][];
        dims = new int[levels][];
        for (int l = 2; l < levels; l++) {
            int c = 1 << l;
            int[] d = {(sx + c - 1) / c, (sy + c - 1) / c, (sz + c - 1) / c};
            long cells = (long) d[0] * d[1] * d[2];
            if (cells > Integer.MAX_VALUE - 8) {
                failure = new IllegalStateException("too big");
                return;
            }
            dims[l] = d;
            pyr[l] = new char[(int) cells];
        }
        int[] d2 = dims[2];
        bandsTotal = Math.max(1, d2[1]);
        List<CompletableFuture<Void>> bands = new ArrayList<>();
        for (int by = 0; by < d2[1]; by++) {
            int band = by;
            bands.add(CompletableFuture.runAsync(() -> loadBand(band), exec));
        }
        CompletableFuture.allOf(bands.toArray(new CompletableFuture[0])).thenRunAsync(this::buildUpperLevels, exec)
                .whenComplete((v, e) -> {
                    if (e != null && !closed) {
                        failure = e;
                    } else {
                        loaded = true;
                    }
                });
    }

    private void loadBand(int by) {
        if (closed) {
            return;
        }
        int[] d = dims[2];
        char[] out = pyr[2];
        int[] values = new int[64];
        for (int cz = 0; cz < d[2]; cz++) {
            if (closed) {
                return;
            }
            for (int cx = 0; cx < d[0]; cx++) {
                int n = 0;
                for (int y = by * 4; y < Math.min(sy, by * 4 + 4); y++) {
                    for (int z = cz * 4; z < Math.min(sz, cz * 4 + 4); z++) {
                        for (int x = cx * 4; x < Math.min(sx, cx * 4 + 4); x++) {
                            values[n++] = pidOf(get(x, y, z));
                        }
                    }
                }
                out[(by * d[2] + cz) * d[0] + cx] = (char) majority(values, n);
            }
        }
        bandsDone.incrementAndGet();
    }

    private void buildUpperLevels() {
        int[] values = new int[8];
        for (int l = 3; l < pyr.length; l++) {
            int[] d = dims[l];
            int[] c = dims[l - 1];
            char[] in = pyr[l - 1];
            char[] out = pyr[l];
            for (int y = 0; y < d[1]; y++) {
                for (int z = 0; z < d[2]; z++) {
                    for (int x = 0; x < d[0]; x++) {
                        int n = 0;
                        for (int dy = 0; dy < 2; dy++) {
                            for (int dz = 0; dz < 2; dz++) {
                                for (int dx = 0; dx < 2; dx++) {
                                    int ix = x * 2 + dx;
                                    int iy = y * 2 + dy;
                                    int iz = z * 2 + dz;
                                    values[n++] = ix < c[0] && iy < c[1] && iz < c[2] ? in[(iy * c[2] + iz) * c[0] + ix] : 0;
                                }
                            }
                        }
                        out[(y * d[2] + z) * d[0] + x] = (char) majority(values, n);
                    }
                }
            }
        }
        // how many blocks of each kind (for the item list): counted once, on this thread
        long[] counts = new long[states.size()];
        for (Region r : regions) {
            for (int y = 0; y < r.sy && !closed; y++) {
                for (int z = 0; z < r.sz; z++) {
                    for (int x = 0; x < r.sx; x++) {
                        BlockState s = r.container.get(x, y, z);
                        if (s != null && !s.isAir()) {
                            Integer id = ids.get(s);
                            if (id != null && id < counts.length) {
                                counts[id]++;
                            }
                        }
                    }
                }
            }
        }
        pidCounts = counts;
    }

    /** 0..1 while the schematic is read; 1 once it is. */
    float loadProgress() {
        return loaded ? 1.0F : Math.min(0.99F, bandsDone.get() / (float) bandsTotal);
    }

    boolean failed() {
        return failure != null;
    }

    boolean ready() {
        return ready;
    }

    /** Called every frame: finishes the loading on the render thread (what may only be asked there). */
    private boolean finishLoading() {
        if (ready) {
            return true;
        }
        if (!loaded || closed) {
            return false;
        }
        synchronized (states) {
            pal = states.toArray(new BlockState[0]);
        }
        int n = pal.length;
        opaque = new boolean[n];
        transLayer = new boolean[n];
        hasModel = new boolean[n];
        mapColor = new int[n];
        tints = new int[n][];
        itemOf = new String[n];
        quadCache = new List<?>[n][];
        MaterialCache cache = MaterialCache.getInstance();
        for (int i = 1; i < n; i++) {
            BlockState s = pal[i];
            opaque[i] = NeoGfx3d.opaque(s);
            transLayer[i] = NeoGfx3d.translucentLayer(s);
            hasModel[i] = NeoGfx3d.hasModel(s);
            mapColor[i] = NeoGfx3d.mapColor(s);
            tints[i] = NeoGfx3d.tints(s);
            try {
                for (ItemStack stack : cache.getItems(s)) {
                    if (!stack.isEmpty()) {
                        itemOf[i] = Inventory.idOf(stack);
                        break;
                    }
                }
            } catch (RuntimeException e) {
                itemOf[i] = null;
            }
            if (itemOf[i] != null) {
                pidsOfItem.computeIfAbsent(itemOf[i], k -> new BitSet()).set(i);
                long c = pidCounts != null && i < pidCounts.length ? pidCounts[i] : 0;
                blocksOfItem.merge(itemOf[i], c, Long::sum);
            }
        }
        ready = true;
        return true;
    }

    // ---- the look ----

    /** The colour of every palette entry for one mode; several colours = a dither (people sharing an item). */
    static final class Look {
        final int[][] colors;
        final float[][] shares;
        final boolean[] glow;

        Look(int n) {
            colors = new int[n][];
            shares = new float[n][];
            glow = new boolean[n];
        }

        int color(int pid, int x, int y, int z) {
            int[] c = colors[pid];
            if (c == null) {
                return 0xFFFFFFFF;
            }
            if (c.length == 1) {
                return c[0];
            }
            // a fixed pattern that gives every person a share of the blocks as big as their share of the item
            int h = x * 0x45D9F3B ^ y * 0x119DE1F3 ^ z * 0x344B5409;
            h ^= h >>> 15;
            h *= 0x2C1B3C6D;
            h ^= h >>> 12;
            float f = (h & 0xFFFFFF) / (float) 0x1000000;
            float[] s = shares[pid];
            for (int i = 0; i < s.length; i++) {
                if (f < s[i]) {
                    return c[i];
                }
            }
            return c[c.length - 1];
        }

        boolean same(Look o, int pid) {
            return o != null && Arrays.equals(colors[pid], o.colors[pid]) && Arrays.equals(shares[pid], o.shares[pid])
                    && glow[pid] == o.glow[pid];
        }
    }

    /** The item a palette entry needs (null = none). */
    String itemOf(int pid) {
        return itemOf == null ? null : itemOf[pid];
    }

    int paletteSize() {
        return pal == null ? 0 : pal.length;
    }

    /** Sets the colours; only the chunks with a block whose colour changed are built again. */
    void setLook(Look next) {
        Look old = look;
        look = next;
        if (old == null || chunks.isEmpty()) {
            for (Chunk c : chunks.values()) {
                c.needGen++;
            }
            return;
        }
        BitSet changed = new BitSet();
        for (int i = 1; i < next.colors.length; i++) {
            if (!next.same(old, i)) {
                changed.set(i);
            }
        }
        if (changed.isEmpty()) {
            return;
        }
        for (Chunk c : chunks.values()) {
            if (c.materials == null || c.materials.intersects(changed)) {
                c.needGen++;
            }
        }
    }

    boolean hasLook() {
        return look != null;
    }

    // ---- the visible height ----

    int lo() {
        return lo;
    }

    int hi() {
        return hi;
    }

    /** Shows only the layers {@code lo..hi} (0 = the bottom of the schematic). */
    void setRange(int newLo, int newHi) {
        newLo = Math.max(0, Math.min(sy - 1, newLo));
        newHi = Math.max(newLo, Math.min(sy - 1, newHi));
        if (newLo == lo && newHi == hi) {
            return;
        }
        int a0 = Math.min(lo, newLo) - 1;
        int a1 = Math.max(lo, newLo);
        int b0 = Math.min(hi, newHi);
        int b1 = Math.max(hi, newHi) + 1;
        lo = newLo;
        hi = newHi;
        for (Chunk c : chunks.values()) {
            int y0 = c.originY();
            int y1 = y0 + c.size() - 1;
            if ((y1 >= a0 && y0 <= a1) || (y1 >= b0 && y0 <= b1)) {
                c.needGen++;
            }
        }
    }

    // ---- choosing the chunks of a frame ----

    private Chunk chunk(int level, int cx, int cy, int cz) {
        long key = ((long) level << 57) | ((long) cx << 38) | ((long) cy << 19) | cz;
        return chunks.computeIfAbsent(key, k -> new Chunk(level, cx, cy, cz));
    }

    private boolean inBounds(Chunk c) {
        return c.originX() < sx && c.originY() < sy && c.originZ() < sz && c.originY() <= hi && c.originY() + c.size() > lo;
    }

    /** How big one cell of the chunk looks, in pixels (by its nearest point to the camera). */
    private static float pixels(Chunk c, float camX, float camY, float camZ, float focal) {
        int s = c.size();
        float dx = Math.max(Math.max(c.originX() - camX, camX - (c.originX() + s)), 0);
        float dy = Math.max(Math.max(c.originY() - camY, camY - (c.originY() + s)), 0);
        float dz = Math.max(Math.max(c.originZ() - camZ, camZ - (c.originZ() + s)), 0);
        float d = Math.max(0.5F, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        return (1 << c.level) * focal / d;
    }

    /**
     * The chunks to draw this frame, for the camera at (camX, camY, camZ) with {@code projView} (projection x view) and
     * {@code focal} = pixels per block at distance 1. Also asks for the chunks that are missing or out of date.
     */
    List<Chunk> select(Matrix4f projView, float camX, float camY, float camZ, float focal, long now) {
        List<Chunk> out = new ArrayList<>();
        wanted.clear();
        wantedCount = 0;
        wantedFresh = 0;
        if (!finishLoading() || look == null) {
            return out;
        }
        FrustumIntersection frustum = new FrustumIntersection(projView);
        Runtime rt = Runtime.getRuntime();
        long free = rt.maxMemory() - (rt.totalMemory() - rt.freeMemory());
        int minLevel = free < LOW_MEMORY ? Math.min(2, top) : 0;

        Chunk root = chunk(top, 0, 0, 0);
        want(root, Float.MAX_VALUE);
        if (!root.hasMesh()) {
            wantedCount = 1;
            schedule();
            return out;
        }
        PriorityQueue<Object[]> queue = new PriorityQueue<>((a, b) -> Float.compare((float) b[1], (float) a[1]));
        queue.add(new Object[] {root, pixels(root, camX, camY, camZ, focal)});
        long faces = root.faces;
        while (!queue.isEmpty()) {
            Object[] item = queue.poll();
            Chunk c = (Chunk) item[0];
            float px = (float) item[1];
            if (c.level > minLevel && px > 2.0F) {
                List<Chunk> kids = new ArrayList<>(8);
                boolean all = true;
                long kidFaces = 0;
                for (int i = 0; i < 8; i++) {
                    Chunk k = chunk(c.level - 1, c.cx * 2 + (i & 1), c.cy * 2 + ((i >> 1) & 1), c.cz * 2 + ((i >> 2) & 1));
                    if (!inBounds(k)) {
                        continue;
                    }
                    int s = k.size();
                    if (!frustum.testAab(k.originX(), k.originY(), k.originZ(), k.originX() + s, k.originY() + s, k.originZ() + s)) {
                        continue;
                    }
                    float kpx = pixels(k, camX, camY, camZ, focal);
                    want(k, kpx);
                    if (!k.hasMesh()) {
                        all = false;
                    } else {
                        kidFaces += k.faces;
                    }
                    kids.add(k);
                }
                if (all && faces - c.faces + kidFaces <= MAX_FACES) {
                    faces += kidFaces - c.faces;
                    for (Chunk k : kids) {
                        queue.add(new Object[] {k, pixels(k, camX, camY, camZ, focal)});
                    }
                    continue;
                }
            }
            if (!c.fresh()) {
                want(c, px);
            }
            c.lastDrawn = now;
            out.add(c);
        }
        for (Chunk c : out) {
            wantedCount++;
            if (c.fresh()) {
                wantedFresh++;
            }
        }
        for (Chunk c : wanted) {
            if (!c.hasMesh()) {
                wantedCount++;
            }
        }
        schedule();
        return out;
    }

    private void want(Chunk c, float priority) {
        if (c.fresh() || c.building) {
            return;
        }
        c.priority = priority;
        if (!wanted.contains(c)) {
            wanted.add(c);
        }
    }

    /** 0..1: how much of what should be on the screen is built (1 = all). */
    float buildProgress() {
        if (!ready) {
            return loadProgress();
        }
        return wantedCount == 0 ? (inFlight.get() == 0 ? 1.0F : 0.0F) : wantedFresh / (float) wantedCount;
    }

    boolean busy() {
        return !ready || inFlight.get() > 0 || !wanted.isEmpty();
    }

    private void schedule() {
        wanted.sort((a, b) -> Float.compare(b.priority, a.priority));
        int max = threads * 2;
        for (Chunk c : wanted) {
            if (inFlight.get() >= max) {
                break;
            }
            if (c.building || c.fresh()) {
                continue;
            }
            c.building = true;
            inFlight.incrementAndGet();
            Look l = look;
            int gen = c.needGen;
            int lo = this.lo;
            int hi = this.hi;
            exec.execute(() -> {
                try {
                    if (!closed) {
                        done.add(build(c, gen, l, lo, hi));
                    }
                } catch (Throwable e) {
                    org.slf4j.LoggerFactory.getLogger("MaterialShare 3D preview").warn("could not build a chunk of level {}", c.level, e);
                    done.add(new Mesh(c, gen, new int[BUCKETS][], new int[BUCKETS], 0, new BitSet()));
                } finally {
                    inFlight.decrementAndGet();
                }
            });
        }
    }

    /** Sends finished chunks to the graphics card, a few milliseconds per frame. */
    void upload(long now) {
        long start = System.nanoTime();
        Mesh m;
        while (System.nanoTime() - start < UPLOAD_NANOS && (m = done.poll()) != null) {
            Chunk c = m.chunk;
            c.building = false;
            if (closed) {
                continue;
            }
            free(c);
            long bytes = 0;
            for (int b = 0; b < BUCKETS; b++) {
                if (m.verts[b] > 0) {
                    boolean textured = b == TEX || b == TEX_TRANS || b == GLOW_TEX;
                    c.gpu[b] = NeoGfx3d.upload(m.data[b], m.verts[b], textured);
                    c.verts[b] = m.verts[b];
                    bytes += (long) m.verts[b] * (textured ? 24 : 16);
                }
            }
            c.bytes = bytes;
            gpuBytes += bytes;
            c.faces = m.faces;
            c.materials = m.materials;
            c.builtGen = m.gen;
            if (c.firstReady == 0) {
                c.firstReady = now;
            }
        }
        if (gpuBytes > MAX_GPU_BYTES) {
            evict(now);
        }
    }

    private void evict(long now) {
        List<Chunk> old = new ArrayList<>();
        for (Chunk c : chunks.values()) {
            if (c.level <= 1 && c.hasMesh() && now - c.lastDrawn > EVICT_AFTER_MS) {
                old.add(c);
            }
        }
        old.sort((a, b) -> Long.compare(a.lastDrawn, b.lastDrawn));
        for (Chunk c : old) {
            if (gpuBytes <= MAX_GPU_BYTES * 3 / 4) {
                break;
            }
            free(c);
            c.builtGen = -1;
            c.firstReady = 0;
        }
    }

    private void free(Chunk c) {
        for (int b = 0; b < BUCKETS; b++) {
            NeoGfx3d.free(c.gpu[b]);
            c.gpu[b] = null;
            c.verts[b] = 0;
        }
        gpuBytes -= c.bytes;
        c.bytes = 0;
    }

    long gpuBytes() {
        return gpuBytes;
    }

    /** Stops the threads and gives the graphics memory back (when the screen closes). */
    void close() {
        closed = true;
        exec.shutdownNow();
        for (Chunk c : chunks.values()) {
            free(c);
        }
        chunks.clear();
        done.clear();
        gpuBytes = 0;
    }

    boolean closed() {
        return closed;
    }

    // ---- building one chunk (background thread) ----

    private List<?>[] quads(int pid) {
        List<?>[] q = quadCache[pid];
        if (q == null) {
            q = new List<?>[7];
            for (int d = 0; d < 7; d++) {
                q[d] = NeoGfx3d.quads(pal[pid], d);
            }
            quadCache[pid] = q;
        }
        return q;
    }

    private static int idx(int x, int y, int z) {
        return (y * 18 + z) * 18 + x;
    }

    static int mul(int a, int b) {
        int aa = ((a >>> 24) * (b >>> 24) + 127) / 255;
        int r = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF) + 127) / 255;
        int g = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF) + 127) / 255;
        int bl = ((a & 0xFF) * (b & 0xFF) + 127) / 255;
        return aa << 24 | r << 16 | g << 8 | bl;
    }

    static int shade(int c, float f) {
        int r = Math.round(((c >> 16) & 0xFF) * f);
        int g = Math.round(((c >> 8) & 0xFF) * f);
        int b = Math.round((c & 0xFF) * f);
        return (c & 0xFF000000) | r << 16 | g << 8 | b;
    }

    private Mesh build(Chunk c, int gen, Look look, int lo, int hi) {
        Ints[] out = new Ints[BUCKETS];
        for (int b = 0; b < BUCKETS; b++) {
            out[b] = new Ints();
        }
        BitSet mats = new BitSet();
        int level = c.level;
        int cell = 1 << level;
        // the cells of the chunk with a border of one cell (for the faces at the edges)
        int gx0 = c.cx * 16 - 1;
        int gy0 = c.cy * 16 - 1;
        int gz0 = c.cz * 16 - 1;
        int[] grid = new int[18 * 18 * 18];
        int[] scratch = new int[8];
        boolean any = false;
        for (int y = 0; y < 18; y++) {
            for (int z = 0; z < 18; z++) {
                for (int x = 0; x < 18; x++) {
                    int p = cellPid(level, gx0 + x, gy0 + y, gz0 + z, lo, hi, scratch);
                    grid[idx(x, y, z)] = p;
                    if (p != 0 && x > 0 && y > 0 && z > 0 && x < 17 && y < 17 && z < 17) {
                        any = true;
                        mats.set(p);
                    }
                }
            }
            if (closed) {
                break;
            }
        }
        if (any) {
            if (level == 0) {
                buildBlocks(c, grid, look, out);
            } else {
                buildBoxes(c, grid, look, cell, out);
            }
        }
        int[][] data = new int[BUCKETS][];
        int[] verts = new int[BUCKETS];
        int faces = 0;
        for (int b = 0; b < BUCKETS; b++) {
            int stride = b == TEX || b == TEX_TRANS || b == GLOW_TEX ? NeoGfx3d.TEX_STRIDE : NeoGfx3d.COL_STRIDE;
            data[b] = Arrays.copyOf(out[b].a, out[b].n);
            verts[b] = out[b].n / stride;
            if (b != GLOW_TEX && b != GLOW_COL) {
                faces += verts[b] / 4;
            }
        }
        return new Mesh(c, gen, data, verts, faces, mats);
    }

    /** Level 0: the real models of the blocks, without the faces that touch a solid neighbour. */
    private void buildBlocks(Chunk c, int[] grid, Look look, Ints[] out) {
        boolean[] hidden = new boolean[6];
        int ox = c.originX();
        int oy = c.originY();
        int oz = c.originZ();
        for (int y = 1; y < 17; y++) {
            for (int z = 1; z < 17; z++) {
                for (int x = 1; x < 17; x++) {
                    int p = grid[idx(x, y, z)];
                    if (p == 0) {
                        continue;
                    }
                    boolean all = true;
                    for (int d = 0; d < 6; d++) {
                        int np = grid[idx(x + DX[d], y + DY[d], z + DZ[d])];
                        hidden[d] = np != 0 && (opaque[np] || NeoGfx3d.sideInvisible(pal[p], pal[np], d));
                        all &= hidden[d];
                    }
                    if (all && opaque[p]) {
                        continue;
                    }
                    int lx = x - 1;
                    int ly = y - 1;
                    int lz = z - 1;
                    int col = look.color(p, ox + lx, oy + ly, oz + lz);
                    boolean see = (col >>> 24) < 255;
                    if (hasModel[p]) {
                        Ints t = see || transLayer[p] ? out[TEX_TRANS] : out[TEX];
                        NeoGfx3d.emitModel(quads(p), hidden, lx, ly, lz, tints[p], col, t);
                        if (look.glow[p]) {
                            NeoGfx3d.emitModel(quads(p), hidden, lx, ly, lz, tints[p], 0xFFFFFFFF, out[GLOW_TEX]);
                        }
                    } else {
                        int base = mul(mapColor[p], col);
                        Ints t = (base >>> 24) < 255 ? out[COL_TRANS] : out[COL];
                        for (int d = 0; d < 6; d++) {
                            if (!hidden[d]) {
                                face(t, d, lx, ly, lz, 1, lx, lz, lx + 1, lz + 1, ly, ly + 1, shade(base, SHADE[d]));
                                if (look.glow[p]) {
                                    face(out[GLOW_COL], d, lx, ly, lz, 1, lx, lz, lx + 1, lz + 1, ly, ly + 1, 0xFFFFFFFF);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** Levels 1+: one coloured box per cell, faces only towards empty cells, same colours joined. */
    private void buildBoxes(Chunk c, int[] grid, Look look, int cell, Ints[] out) {
        int[] key = new int[18 * 18 * 18];
        int[] glowKey = null;
        int ox = c.cx * 16;
        int oy = c.cy * 16;
        int oz = c.cz * 16;
        for (int y = 1; y < 17; y++) {
            for (int z = 1; z < 17; z++) {
                for (int x = 1; x < 17; x++) {
                    int i = idx(x, y, z);
                    int p = grid[i];
                    if (p == 0) {
                        continue;
                    }
                    int k = mul(mapColor[p], look.color(p, ox + x - 1, oy + y - 1, oz + z - 1));
                    key[i] = k == 0 ? 1 : k;
                    if (look.glow[p]) {
                        if (glowKey == null) {
                            glowKey = new int[key.length];
                        }
                        glowKey[i] = 0xFFFFFFFF;
                    }
                }
            }
        }
        greedy(grid, key, cell, out[COL], out[COL_TRANS]);
        if (glowKey != null) {
            greedy(grid, glowKey, cell, out[GLOW_COL], out[GLOW_COL]);
        }
    }

    private static void greedy(int[] grid, int[] key, int cell, Ints solid, Ints see) {
        int[] mask = new int[256];
        int[] p = new int[3];
        for (int d = 0; d < 6; d++) {
            int a = AXIS[d];
            int u = (a + 1) % 3;
            int v = (a + 2) % 3;
            int s = SIGN[d];
            for (int i = 0; i < 16; i++) {
                boolean any = false;
                for (int vv = 0; vv < 16; vv++) {
                    for (int uu = 0; uu < 16; uu++) {
                        p[a] = i + 1;
                        p[u] = uu + 1;
                        p[v] = vv + 1;
                        int k = key[idx(p[0], p[1], p[2])];
                        if (k != 0) {
                            p[a] += s;
                            if (grid[idx(p[0], p[1], p[2])] != 0) {
                                k = 0;
                            }
                        }
                        mask[vv * 16 + uu] = k;
                        any |= k != 0;
                    }
                }
                if (!any) {
                    continue;
                }
                for (int vv = 0; vv < 16; vv++) {
                    for (int uu = 0; uu < 16; ) {
                        int k = mask[vv * 16 + uu];
                        if (k == 0) {
                            uu++;
                            continue;
                        }
                        int w = 1;
                        while (uu + w < 16 && mask[vv * 16 + uu + w] == k) {
                            w++;
                        }
                        int h = 1;
                        outer:
                        while (vv + h < 16) {
                            for (int t = 0; t < w; t++) {
                                if (mask[(vv + h) * 16 + uu + t] != k) {
                                    break outer;
                                }
                            }
                            h++;
                        }
                        for (int r = 0; r < h; r++) {
                            for (int t = 0; t < w; t++) {
                                mask[(vv + r) * 16 + uu + t] = 0;
                            }
                        }
                        float plane = (i + (s > 0 ? 1 : 0)) * (float) cell;
                        quad(k >>> 24 < 255 ? see : solid, a, plane, uu * cell, vv * cell, (uu + w) * cell, (vv + h) * cell,
                                shade(k, SHADE[d]));
                        uu += w;
                    }
                }
            }
        }
    }

    /** One face of a unit box at (x, y, z) in direction {@code d}. */
    private static void face(Ints t, int d, int x, int y, int z, int size, int x0, int z0, int x1, int z1, int y0, int y1, int color) {
        int a = AXIS[d];
        float[] lo = {x, y, z};
        float plane = lo[a] + (SIGN[d] > 0 ? size : 0);
        int u = (a + 1) % 3;
        int v = (a + 2) % 3;
        quad(t, a, plane, lo[u], lo[v], lo[u] + size, lo[v] + size, color);
    }

    private static void quad(Ints t, int a, float plane, float u0, float v0, float u1, float v1, int color) {
        int u = (a + 1) % 3;
        int v = (a + 2) % 3;
        float[] p = new float[3];
        float[][] corners = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
        for (float[] cr : corners) {
            p[a] = plane;
            p[u] = cr[0];
            p[v] = cr[1];
            t.addF(p[0]);
            t.addF(p[1]);
            t.addF(p[2]);
            t.add(color);
        }
    }

    // ---- the floor ----

    /** Coloured quads (translucent) of the floor: a soft shadow under the schematic and a grid of thin lines. */
    Object buildFloor() {
        Ints t = new Ints();
        float pad = Math.max(2, Math.max(sx, sz) * 0.08F);
        float y = -0.02F;
        quad(t, 1, y, -pad * 0.5F, -pad * 0.5F, sz + pad * 0.5F, sx + pad * 0.5F, 0x55000000);
        int step = 1;
        while (Math.max(sx, sz) / step > 48) {
            step *= 2;
        }
        float w = Math.max(0.04F, step * 0.03F);
        int ext = (int) Math.ceil(pad / step) * step;
        for (int i = -ext; i <= sx + ext; i += step) {
            quad(t, 1, y + 0.005F, -ext, i - w, sz + ext, i + w, NeoTheme.NEON ? 0x3038E1C9 : 0x30FFFFFF);
        }
        for (int i = -ext; i <= sz + ext; i += step) {
            quad(t, 1, y + 0.005F, i - w, -ext, i + w, sx + ext, NeoTheme.NEON ? 0x3038E1C9 : 0x30FFFFFF);
        }
        return NeoGfx3d.upload(Arrays.copyOf(t.a, t.n), t.n / NeoGfx3d.COL_STRIDE, false);
    }
}
