package dev.materialshare.client;

import dev.materialshare.NeoGfx;
import dev.materialshare.NeoGfx3d;
import dev.materialshare.common.Entry;
import dev.materialshare.common.Project;
import dev.materialshare.common.Zone;
import fi.dy.masa.litematica.materials.MaterialListBase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The 3D preview (Tools, View tab): the schematic of the project as a model on the left, turned with the mouse, and on
 * the right the four looks (as built, progress, owners, one item), what the colours mean, the visible height and the
 * zones. Only looks: nothing is sent to the server. The model behind it is {@link Preview3dModel}.
 */
class Preview3dScreen extends NeoScreen implements NoWheelClick {
    private static final Logger LOG = LoggerFactory.getLogger("MaterialShare 3D preview");
    private static final float FOV = (float) Math.toRadians(50.0);
    private static final long IDLE_SPIN_MS = 3000;
    private static final long INTRO_MS = 800;
    private static final int ROW = 12;

    /** Kept while the game runs, so the preview opens again as it was left. */
    static int mode = Preview3dModel.MODE_NORMAL;
    static String chosenItem;

    private final MaterialListBase materialList;
    private final String project;
    private final Preview3dModel model;
    private Object floor;
    private boolean closedModel;

    private float yaw = -35.0F;
    private float pitch = 28.0F;
    private float dist;
    private float fitDist;
    private float radius;
    /** 1 = the whole schematic fits the frame; smaller = closer (the mouse wheel). */
    private float zoom = 1.0F;
    private long lastInput;
    private long lastFrame;
    private final long openTime = NeoAnim.now();
    private int zoneIndex = -1;
    private int lookVersion = Integer.MIN_VALUE;
    private int lookMode = -1;
    private String lookItem;
    private final Map<UUID, Integer> people = new LinkedHashMap<>();

    private int px;
    private int py;
    private int pw;
    private int ph;
    private int sideX;
    private int sideW;
    private int sliderY;
    private int listY;
    private int listScroll;
    private boolean rotating;
    private boolean sliding;
    private final List<String> items = new ArrayList<>();

    private long perfNanos;
    private int perfFrames;
    private long perfLast = NeoAnim.now();
    long builtAt;

    /** For the measuring script: average ms of the 3D part over the last 5 s, and whether everything is built. */
    static volatile double lastFrameMs;

    Preview3dScreen(MaterialListBase materialList, Screen parent, String project) {
        this(materialList, parent, project, Preview3dModel.open(materialList).orElse(null));
    }

    /** With a model made elsewhere (the measuring script uses a made-up big one). */
    Preview3dScreen(MaterialListBase materialList, Screen parent, String project, Preview3dModel model) {
        this.materialList = materialList;
        this.project = project;
        this.setParent(parent);
        this.setTitle(Lang.t("preview3d.title"));
        this.model = model;
        if (model != null) {
            float r = (float) Math.sqrt((double) model.sx * model.sx + (double) model.sy * model.sy + (double) model.sz * model.sz) / 2.0F;
            radius = r;
            fitDist = Math.max(4.0F, r / (float) Math.sin(FOV / 2.0F) * 1.05F);
            dist = fitDist;
        }
        lastInput = NeoAnim.now();
    }

    private Optional<Project> project() {
        return ClientProjectCache.get(project);
    }

    // ---- layout ----

    @Override
    public void initGui() {
        super.initGui();
        int backW = Lang.buttonWidth(this, Lang.t("common.back"), 60);
        addButton(new NeoButton(12, 28, backW, 20, Lang.t("common.back")), (b, mb) -> openGui(getParent()));
        sideW = Math.max(132, Math.min(220, (int) (this.width * 0.34F)));
        sideX = this.width - 12 - sideW;
        px = 12;
        py = 54;
        pw = Math.max(40, sideX - 8 - px);
        ph = Math.max(40, this.height - py - 10);

        int half = (sideW - 4) / 2;
        String[] labels = {Lang.t("preview3d.mode.normal"), Lang.t("preview3d.mode.progress"), Lang.t("preview3d.mode.owner"),
            Lang.t("preview3d.mode.select")};
        String[] tips = {Lang.t("preview3d.mode.normal.tip"), Lang.t("preview3d.mode.progress.tip"),
            Lang.t("preview3d.mode.owner.tip"), Lang.t("preview3d.mode.select.tip")};
        for (int i = 0; i < 4; i++) {
            int index = i;
            NeoButton b = new NeoButton(sideX + (i % 2) * (half + 4), 28 + (i / 2) * 24, half, 20,
                    (i == mode ? "§e" : "") + UiText.fit(labels[i], half - 8));
            b.setHoverStrings(UiText.tip(tips[i]));
            addButton(b, (bb, mb) -> {
                mode = index;
                listScroll = 0;
                relayout = true;
            });
        }
        List<Zone> zones = ClientProjectCache.zones(project);
        if (zoneIndex >= zones.size()) {
            zoneIndex = -1;
        }
        String zoneName = zoneIndex < 0 ? Lang.t("preview3d.zone.all") : UiText.escapeFormat(zones.get(zoneIndex).name());
        NeoButton zb = new NeoButton(sideX, 76, sideW, 20, UiText.fit(Lang.t("preview3d.zone", zoneName), sideW - 8));
        zb.setHoverStrings(UiText.tip(Lang.t("preview3d.zone.tip")));
        zb.setEnabled(model != null && !zones.isEmpty());
        addButton(zb, (b, mb) -> nextZone());
        sliderY = 102;
        listY = sliderY + 28;
    }

    void nextZone() {
        List<Zone> zones = ClientProjectCache.zones(project);
        if (model == null || zones.isEmpty()) {
            return;
        }
        zoneIndex = zoneIndex + 1 >= zones.size() ? -1 : zoneIndex + 1;
        if (zoneIndex < 0) {
            model.setRange(0, model.sy - 1);
        } else {
            Zone z = zones.get(zoneIndex);
            model.setRange(z.fromLayer() - 1, z.toLayer() - 1);
        }
        lastInput = NeoAnim.now();
        relayout = true;
    }

    /** Set by a button: the buttons are made again on the next tick (not while the buttons are being gone through). */
    private boolean relayout;

    @Override
    public void tick() {
        super.tick();
        if (relayout) {
            relayout = false;
            initGui();
        }
    }

    // ---- colours ----

    private void updateLook() {
        if (model == null || !model.ready()) {
            return;
        }
        int version = ClientProjectCache.version();
        if (model.hasLook() && version == lookVersion && mode == lookMode && java.util.Objects.equals(chosenItem, lookItem)) {
            return;
        }
        lookVersion = version;
        lookMode = mode;
        lookItem = chosenItem;
        Project p = project().orElse(null);
        people.clear();
        if (p != null) {
            List<UUID> ids = new ArrayList<>();
            for (Entry e : p.items().values()) {
                for (UUID u : e.claims().keySet()) {
                    if (!ids.contains(u)) {
                        ids.add(u);
                    }
                }
            }
            ids.sort(Comparator.comparing((UUID u) -> ClientProjectCache.nameOf(u).toLowerCase()).thenComparing(UUID::toString));
            for (int i = 0; i < ids.size(); i++) {
                people.put(ids.get(i), Preview3dModel.PEOPLE[i % Preview3dModel.PEOPLE.length]);
            }
        }
        int n = model.paletteSize();
        Preview3dModel.Look look = new Preview3dModel.Look(n);
        for (int pid = 1; pid < n; pid++) {
            String item = model.itemOf(pid);
            Entry e = p == null || item == null ? null : p.items().get(item);
            int[] colors = {0xFFFFFFFF};
            float[] shares = {1.0F};
            switch (mode) {
                case Preview3dModel.MODE_PROGRESS -> {
                    if (e != null && e.required() > 0 && e.collectedTotal() < e.required()) {
                        colors[0] = Preview3dModel.GHOST;
                    }
                }
                case Preview3dModel.MODE_OWNER -> {
                    if (e == null || e.claims().isEmpty()) {
                        colors[0] = Preview3dModel.UNASSIGNED;
                    } else {
                        // shared items: every person gets a part of the blocks as big as their part of the item
                        List<UUID> who = new ArrayList<>(e.claims().keySet());
                        who.sort(Comparator.comparingInt(u -> new ArrayList<>(people.keySet()).indexOf(u)));
                        colors = new int[who.size()];
                        shares = new float[who.size()];
                        float total = 0;
                        float[] weight = new float[who.size()];
                        for (int i = 0; i < who.size(); i++) {
                            UUID u = who.get(i);
                            colors[i] = people.getOrDefault(u, 0xFFFFFFFF);
                            weight[i] = 1.0F + Math.max(e.claims().getOrDefault(u, 0), e.targets().getOrDefault(u, 0));
                            total += weight[i];
                        }
                        float sum = 0;
                        for (int i = 0; i < who.size(); i++) {
                            sum += weight[i] / total;
                            shares[i] = i == who.size() - 1 ? 1.0F : sum;
                        }
                    }
                }
                case Preview3dModel.MODE_SELECT -> {
                    if (chosenItem != null) {
                        if (chosenItem.equals(item)) {
                            look.glow[pid] = true;
                        } else {
                            colors[0] = Preview3dModel.DIMMED;
                        }
                    }
                }
                default -> {
                }
            }
            look.colors[pid] = colors;
            look.shares[pid] = shares;
        }
        model.setLook(look);
        items.clear();
        items.addAll(model.blocksOfItem.keySet());
        items.sort(Comparator.comparingLong((String id) -> -model.blocksOfItem.get(id)).thenComparing(id -> id));
    }

    // ---- drawing ----

    @Override
    protected void drawContents(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
        super.drawContents(matrices, mouseX, mouseY, partialTicks);
        long now = NeoAnim.now();
        float dt = lastFrame == 0 ? 0 : Math.min(0.1F, (now - lastFrame) / 1000.0F);
        lastFrame = now;
        boolean live = NeoScreen.ghostDepth == 0;

        NeoGfx.begin(matrices);
        NeoPaint.halo(px, py, px + pw, py + ph, 8, 6, NeoTheme.alpha(NeoTheme.TEAL, 0.10F), 0);
        NeoPaint.roundV(px, py, px + pw, py + ph, 8, 0xF0070A12, 0xF00D1322);
        NeoGfx.end();

        if (model != null && !closedModel && !model.closed()) {
            if (live) {
                updateLook();
                if (!rotating && now - lastInput > IDLE_SPIN_MS && NeoAnim.on()) {
                    yaw += dt * 8.0F;
                }
            }
            long t0 = System.nanoTime();
            draw3d(matrices, now);
            perf(System.nanoTime() - t0, now);
        }

        drawStatus(matrices, now);
        NeoGfx.begin(matrices);
        NeoPaint.ring(px, py, px + pw, py + ph, 8, 1.0F, NeoTheme.alpha(NeoTheme.TEAL, 0.55F), NeoTheme.alpha(NeoTheme.VIOLET, 0.55F));
        NeoGfx.end();
        drawSide(matrices, mouseX, mouseY);
    }

    private void draw3d(MatrixStack matrices, long now) {
        // the rectangle of the model on the real screen (it moves and scales with the screen transitions)
        Matrix4f gui = matrices.peek().getPositionMatrix();
        Vector4f a = gui.transform(new Vector4f(px + 1, py + 1, 0, 1));
        Vector4f b = gui.transform(new Vector4f(px + pw - 1, py + ph - 1, 0, 1));
        float rx = Math.min(a.x, b.x);
        float ry = Math.min(a.y, b.y);
        float rw = Math.abs(b.x - a.x);
        float rh = Math.abs(b.y - a.y);
        if (rw < 4 || rh < 4) {
            return;
        }
        float cx = model.sx / 2.0F;
        float cy = model.sy / 2.0F;
        float cz = model.sz / 2.0F;
        // the whole schematic fits whichever side of the frame is narrower
        float half = FOV / 2.0F;
        float halfW = (float) Math.atan(Math.tan(half) * rw / rh);
        fitDist = Math.max(4.0F, radius / (float) Math.sin(Math.min(half, halfW)) * 1.05F);
        dist = Math.max(1.5F, fitDist * zoom);
        float near = Math.max(0.05F, Math.min(50.0F, dist * 0.01F));
        float far = dist + fitDist * 2.5F + 16.0F;
        Matrix4f persp = new Matrix4f().perspective(FOV, rw / rh, near, far);
        Matrix4f view = new Matrix4f().translate(0, 0, -dist).rotateX((float) Math.toRadians(pitch))
                .rotateY((float) Math.toRadians(yaw)).translate(-cx, -cy, -cz);
        Vector3f cam = new Matrix4f(view).invert().transformPosition(new Vector3f());
        double scale = MinecraftClient.getInstance().getWindow().getScaleFactor();
        float focal = (float) (rh * scale / (2.0 * Math.tan(FOV / 2.0)));

        model.upload(now);
        List<Preview3dModel.Chunk> shown = model.select(new Matrix4f(persp).mul(view), cam.x, cam.y, cam.z, focal, now);
        if (shown.isEmpty() && !model.ready()) {
            return;
        }
        if (floor == null && model.ready()) {
            floor = model.buildFloor();
        }
        if (builtAt == 0 && model.ready() && !model.busy()) {
            builtAt = now;
            LOG.info("3D preview of {} x {} x {} ({} blocks) built in {} ms", model.sx, model.sy, model.sz, model.blockCount, now - openTime);
        }

        NeoGfx.clip(matrices, px + 1, py + 1, pw - 2, ph - 2);
        NeoGfx3d.beginScene(rx, ry, rw, rh, persp);
        boolean intro = NeoAnim.on();
        // solid faces first, then the floor, then what can be seen through (far to near), then the glow
        for (Preview3dModel.Chunk c : shown) {
            float[] f = fade(c, now, intro);
            if (f[0] <= 0) {
                continue;
            }
            Matrix4f mv = chunkView(view, c, f[1]);
            NeoGfx3d.draw(c.gpu[Preview3dModel.TEX], true, NeoGfx3d.PASS_SOLID, mv, 1, 1, 1, f[0]);
            NeoGfx3d.draw(c.gpu[Preview3dModel.COL], false, NeoGfx3d.PASS_SOLID, mv, 1, 1, 1, f[0]);
        }
        if (floor != null) {
            NeoGfx3d.draw(floor, false, NeoGfx3d.PASS_SEE, view, 1, 1, 1, 1);
        }
        List<Preview3dModel.Chunk> far2near = new ArrayList<>(shown);
        far2near.sort(Comparator.comparingDouble((Preview3dModel.Chunk c) -> -distance(c, cam)));
        for (Preview3dModel.Chunk c : far2near) {
            float[] f = fade(c, now, intro);
            if (f[0] <= 0) {
                continue;
            }
            Matrix4f mv = chunkView(view, c, f[1]);
            NeoGfx3d.draw(c.gpu[Preview3dModel.TEX_TRANS], true, NeoGfx3d.PASS_SEE, mv, 1, 1, 1, f[0]);
            NeoGfx3d.draw(c.gpu[Preview3dModel.COL_TRANS], false, NeoGfx3d.PASS_SEE, mv, 1, 1, 1, f[0]);
        }
        if (mode == Preview3dModel.MODE_SELECT && chosenItem != null) {
            float pulse = NeoAnim.on() ? 0.30F + 0.22F * (float) Math.sin(now / 280.0) : 0.4F;
            for (Preview3dModel.Chunk c : shown) {
                float[] f = fade(c, now, intro);
                Matrix4f mv = chunkView(view, c, f[1]);
                NeoGfx3d.draw(c.gpu[Preview3dModel.GLOW_TEX], true, NeoGfx3d.PASS_GLOW, mv, 1.0F, 0.95F, 0.6F, pulse * f[0]);
                NeoGfx3d.draw(c.gpu[Preview3dModel.GLOW_COL], false, NeoGfx3d.PASS_GLOW, mv, 1.0F, 0.95F, 0.6F, pulse * f[0]);
            }
        }
        NeoGfx3d.endScene();
        NeoGfx.unclip();
    }

    private static double distance(Preview3dModel.Chunk c, Vector3f cam) {
        float h = c.size() / 2.0F;
        float dx = c.originX() + h - cam.x;
        float dy = c.originY() + h - cam.y;
        float dz = c.originZ() + h - cam.z;
        return dx * dx + dy * dy + dz * dz;
    }

    private static Matrix4f chunkView(Matrix4f view, Preview3dModel.Chunk c, float lift) {
        return new Matrix4f(view).translate(c.originX(), c.originY() + lift, c.originZ());
    }

    /** {alpha, lift}: when the screen opens, the chunks come up from below, bottom first, and fade in. */
    private float[] fade(Preview3dModel.Chunk c, long now, boolean intro) {
        if (!intro || c.firstReady == 0 || c.firstReady - openTime > 2500) {
            return new float[] {1.0F, 0.0F};
        }
        float delay = (c.originY() / (float) Math.max(1, model.sy)) * (INTRO_MS * 0.5F);
        float t = (now - Math.max(openTime, c.firstReady) - delay) / (INTRO_MS * 0.5F);
        float e = NeoAnim.easeOutCubic(NeoAnim.clamp01(t));
        return new float[] {e, -(1.0F - e) * Math.max(2.0F, c.size() * 0.25F)};
    }

    private void perf(long nanos, long now) {
        perfNanos += nanos;
        perfFrames++;
        if (now - perfLast >= 5000) {
            lastFrameMs = perfNanos / 1e6 / Math.max(1, perfFrames);
            if (Boolean.getBoolean("materialshare.perf3d")) {
                LOG.info("3D preview: {} ms per frame (3D part, average of {} frames), {} MB on the graphics card",
                        String.format("%.2f", perfNanos / 1e6 / Math.max(1, perfFrames)), perfFrames, model.gpuBytes() >> 20);
            }
            perfNanos = 0;
            perfFrames = 0;
            perfLast = now;
        }
    }

    /** The ring "building 63%" at the bottom right of the model, the hint at the bottom left. */
    private void drawStatus(MatrixStack matrices, long now) {
        TextRenderer font = this.textRenderer;
        if (model == null) {
            String text = Lang.t("preview3d.none");
            UiText.drawWrapped(matrices, text, px + 12, py + ph / 2 - 8, pw - 24, NeoTheme.TEXT_DIM);
            return;
        }
        if (model.failed()) {
            UiText.drawWrapped(matrices, Lang.t("preview3d.failed"), px + 12, py + ph / 2 - 8, pw - 24, NeoTheme.RED);
            return;
        }
        if (model.busy()) {
            float p = model.buildProgress();
            String text = model.ready() ? Lang.t("preview3d.building", Math.round(p * 100))
                    : Lang.t("preview3d.loading", Math.round(p * 100));
            int tw = font.getWidth(text);
            float r = 6.0F;
            float cx = px + pw - 12 - r;
            float cy = py + ph - 12 - r;
            NeoGfx.begin(matrices);
            NeoPaint.ring(cx - r, cy - r, cx + r, cy + r, r, 2.0F, 0x40FFFFFF, 0x40FFFFFF);
            float spin = NeoAnim.on() ? (now % 1200) / 1200.0F * 6.2832F : 0.0F;
            int seg = 20;
            for (int i = 0; i < seg; i++) {
                float a0 = spin + 6.2832F * Math.max(0.08F, p) * i / seg;
                float a1 = spin + 6.2832F * Math.max(0.08F, p) * (i + 1) / seg;
                NeoPaint.stroke(cx + (float) Math.sin(a0) * (r - 1), cy - (float) Math.cos(a0) * (r - 1), cx + (float) Math.sin(a1) * (r - 1),
                        cy - (float) Math.cos(a1) * (r - 1), 2.0F, NeoTheme.TEAL);
            }
            NeoGfx.end();
            dev.materialshare.McClientCompat.text(font, matrices, text, (int) (cx - r - 6 - tw), (int) cy - 4, NeoTheme.TEXT);
        } else if (NeoAnim.now() - lastInput < 6000 || !rotatedOnce) {
            String hint = UiText.fit(Lang.t("preview3d.hint"), pw - 20);
            dev.materialshare.McClientCompat.text(font, matrices, hint, px + 10, py + ph - 14, NeoTheme.TEXT_DIM);
        }
    }

    private boolean rotatedOnce;

    /** The right side under the buttons: the height, then what the colours mean (or the items to choose from). */
    private void drawSide(MatrixStack matrices, int mouseX, int mouseY) {
        TextRenderer font = this.textRenderer;
        int x = sideX;
        int w = sideW;
        // the height
        if (model != null) {
            String label = UiText.fit(Lang.t("preview3d.height", model.lo() + 1, model.hi() + 1, model.sy), w);
            dev.materialshare.McClientCompat.text(font, matrices, label, x, sliderY, NeoTheme.TEXT_DIM);
            float tx = x + 4;
            float tw = w - 8;
            float ty = sliderY + 14;
            float f = model.sy <= 1 ? 1.0F : model.hi() / (float) (model.sy - 1);
            float lf = model.sy <= 1 ? 0.0F : model.lo() / (float) (model.sy - 1);
            NeoGfx.begin(matrices);
            NeoPaint.roundV(tx, ty, tx + tw, ty + 4, 2, 0xC0080B14, 0xC0080B14);
            NeoPaint.roundH(tx + tw * lf, ty, tx + tw * f, ty + 4, 2, NeoTheme.TEAL, NeoTheme.VIOLET);
            float hx = tx + tw * f;
            boolean hot = sliding || (mouseX >= hx - 6 && mouseX <= hx + 6 && mouseY >= ty - 5 && mouseY <= ty + 9);
            NeoPaint.halo(hx - 4, ty - 2, hx + 4, ty + 6, 4, 4, NeoTheme.alpha(NeoTheme.TEAL, hot ? 0.5F : 0.25F), 0);
            NeoPaint.disc(hx, ty + 2, 4.5F, NeoTheme.TEXT, hot ? NeoTheme.TEAL : NeoTheme.TEXT_DIM);
            NeoGfx.end();
        }
        int y = listY;
        int bottom = this.height - 10;
        Project p = project().orElse(null);
        switch (mode) {
            case Preview3dModel.MODE_PROGRESS -> {
                double ratio = progressOf(p);
                dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(Lang.t("preview3d.progress", Math.round(ratio * 100)), w), x, y,
                        NeoTheme.TEXT);
                NeoGfx.begin(matrices);
                NeoWidgets.progress(x, y + 12, w, 4, ratio, ratio >= 1.0);
                NeoGfx.end();
                y += 24;
                swatch(matrices, x, y, w, 0xFFC9D3E6, Lang.t("preview3d.legend.done"));
                swatch(matrices, x, y + ROW + 2, w, Preview3dModel.GHOST | 0xFF000000, Lang.t("preview3d.legend.left"));
            }
            case Preview3dModel.MODE_OWNER -> {
                int rows = Math.max(1, (bottom - y) / (ROW + 2));
                List<Map.Entry<UUID, Integer>> list = new ArrayList<>(people.entrySet());
                int total = list.size() + 1;
                listScroll = Math.max(0, Math.min(listScroll, total - rows));
                for (int i = listScroll; i < Math.min(total, listScroll + rows); i++) {
                    int ry = y + (i - listScroll) * (ROW + 2);
                    if (i < list.size()) {
                        UUID who = list.get(i).getKey();
                        NeoGfx.begin(matrices);
                        NeoPaint.round(x, ry + 1, x + 10, ry + 11, 2, list.get(i).getValue(), list.get(i).getValue(),
                                list.get(i).getValue(), list.get(i).getValue());
                        NeoGfx.end();
                        RowOverlay.drawFace(matrices, who, x + 14, ry + 2);
                        String name = UiText.fit(UiText.escapeFormat(ClientProjectCache.nameOf(who)), w - 28);
                        dev.materialshare.McClientCompat.text(font, matrices, name, x + 26, ry + 2, NeoTheme.TEXT);
                    } else {
                        swatch(matrices, x, ry, w, Preview3dModel.UNASSIGNED | 0xFF000000, Lang.t("preview3d.legend.unassigned"));
                    }
                }
                if (total > rows) {
                    String more = (listScroll + 1) + "-" + Math.min(total, listScroll + rows) + " / " + total;
                    dev.materialshare.McClientCompat.text(font, matrices, more, x + w - font.getWidth(more), y - 10, NeoTheme.TEXT_OFF);
                }
            }
            case Preview3dModel.MODE_SELECT -> drawItems(matrices, mouseX, mouseY, x, y, w, bottom);
            default -> {
                if (model != null) {
                    dev.materialshare.McClientCompat.text(font, matrices,
                            UiText.fit(Lang.t("preview3d.size", model.sx, model.sy, model.sz), w), x, y, NeoTheme.TEXT);
                    dev.materialshare.McClientCompat.text(font, matrices,
                            UiText.fit(Lang.t("preview3d.blocks", String.format("%,d", model.blockCount)), w), x, y + ROW + 2,
                            NeoTheme.TEXT_DIM);
                }
                UiText.drawWrapped(matrices, Lang.t("preview3d.hint"), x, y + 2 * (ROW + 2) + 4, w, NeoTheme.TEXT_OFF);
            }
        }
    }

    private void swatch(MatrixStack matrices, int x, int y, int w, int color, String text) {
        NeoGfx.begin(matrices);
        NeoPaint.round(x, y + 1, x + 10, y + 11, 2, color, color, color, color);
        NeoGfx.end();
        dev.materialshare.McClientCompat.text(this.textRenderer, matrices, UiText.fit(text, w - 16), x + 16, y + 2, NeoTheme.TEXT);
    }

    private static double progressOf(Project p) {
        if (p == null) {
            return 0.0;
        }
        long need = 0;
        long got = 0;
        for (Entry e : p.items().values()) {
            need += e.required();
            got += Math.min(e.collectedTotal(), e.required());
        }
        return need == 0 ? 0.0 : got / (double) need;
    }

    private static final int ITEM_ROW = 18;

    private int itemRows(int y, int bottom) {
        return Math.max(1, (bottom - y) / ITEM_ROW);
    }

    private void drawItems(MatrixStack matrices, int mouseX, int mouseY, int x, int y, int w, int bottom) {
        TextRenderer font = this.textRenderer;
        if (items.isEmpty()) {
            dev.materialshare.McClientCompat.text(font, matrices, UiText.fit(Lang.t("preview3d.pick"), w), x, y, NeoTheme.TEXT_DIM);
            return;
        }
        int rows = itemRows(y, bottom);
        listScroll = Math.max(0, Math.min(listScroll, items.size() - rows));
        MinecraftClient client = MinecraftClient.getInstance();
        for (int i = listScroll; i < Math.min(items.size(), listScroll + rows); i++) {
            String id = items.get(i);
            int ry = y + (i - listScroll) * ITEM_ROW;
            boolean chosen = id.equals(chosenItem);
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + ITEM_ROW;
            if (chosen || hover) {
                NeoGfx.begin(matrices);
                NeoPaint.roundV(x, ry, x + w, ry + ITEM_ROW - 1, 3, chosen ? NeoTheme.alpha(NeoTheme.GOLD, 0.30F) : NeoTheme.CARD_HOVER,
                        chosen ? NeoTheme.alpha(NeoTheme.GOLD, 0.18F) : NeoTheme.CARD_HOVER);
                NeoGfx.end();
            }
            dev.materialshare.McClientCompat.renderItemIcon(client, matrices, iconOf(id), x + 1, ry);
            String count = String.format("%,d", model.blocksOfItem.getOrDefault(id, 0L));
            int cw = font.getWidth(count);
            String name = UiText.fit(UiText.itemName(id), w - 24 - cw - 4);
            dev.materialshare.McClientCompat.text(font, matrices, name, x + 20, ry + 5, chosen ? NeoTheme.GOLD : NeoTheme.TEXT);
            dev.materialshare.McClientCompat.text(font, matrices, count, x + w - cw - 2, ry + 5, NeoTheme.TEXT_DIM);
        }
        if (items.size() > rows) {
            String more = (listScroll + 1) + "-" + Math.min(items.size(), listScroll + rows) + " / " + items.size();
            dev.materialshare.McClientCompat.text(font, matrices, more, x + w - font.getWidth(more), y - 10, NeoTheme.TEXT_OFF);
        }
    }

    private static ItemStack iconOf(String id) {
        net.minecraft.util.Identifier key = net.minecraft.util.Identifier.tryParse(id);
        return key == null ? ItemStack.EMPTY : new ItemStack(dev.materialshare.McCompat.item(key));
    }

    // ---- the mouse ----

    private boolean inPanel(double mx, double my) {
        return mx >= px && mx < px + pw && my >= py && my < py + ph;
    }

    private boolean inSlider(double mx, double my) {
        return mx >= sideX && mx < sideX + sideW && my >= sliderY + 8 && my < sliderY + 26;
    }

    private void slideTo(double mx) {
        if (model == null) {
            return;
        }
        float f = (float) ((mx - (sideX + 4)) / Math.max(1, sideW - 8));
        int top = Math.round(NeoAnim.clamp01(f) * (model.sy - 1));
        model.setRange(model.lo(), Math.max(model.lo(), top));
        lastInput = NeoAnim.now();
    }

    @Override
    public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (super.onMouseClicked(mouseX, mouseY, mouseButton)) {
            return true;
        }
        if (mouseButton == 0 && inPanel(mouseX, mouseY)) {
            rotating = true;
            lastInput = NeoAnim.now();
            return true;
        }
        if (mouseButton == 0 && inSlider(mouseX, mouseY)) {
            sliding = true;
            slideTo(mouseX);
            return true;
        }
        if (mouseButton == 0 && mode == Preview3dModel.MODE_SELECT && mouseX >= sideX && mouseX < sideX + sideW && mouseY >= listY) {
            int i = listScroll + (mouseY - listY) / ITEM_ROW;
            if (i >= 0 && i < items.size() && i < listScroll + itemRows(listY, this.height - 10)) {
                String id = items.get(i);
                chosenItem = id.equals(chosenItem) ? null : id;
                lastInput = NeoAnim.now();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && rotating) {
            yaw += (float) deltaX * 0.6F;
            pitch = Math.max(-89.0F, Math.min(89.0F, pitch + (float) deltaY * 0.6F));
            lastInput = NeoAnim.now();
            rotatedOnce = true;
            return true;
        }
        if (button == 0 && sliding) {
            slideTo(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean onMouseReleased(int mouseX, int mouseY, int mouseButton) {
        rotating = false;
        sliding = false;
        return super.onMouseReleased(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean onMouseScrolled(int mouseX, int mouseY, double amount) {
        if (inPanel(mouseX, mouseY)) {
            zoom = Math.max(1.5F / fitDist, Math.min(4.0F, zoom * (float) Math.pow(0.88, amount)));
            lastInput = NeoAnim.now();
            return true;
        }
        if (mouseX >= sideX && mouseX < sideX + sideW && mouseY >= listY) {
            listScroll = Math.max(0, listScroll - (int) Math.signum(amount) * 2);
            return true;
        }
        if (inSlider(mouseX, mouseY) && model != null) {
            model.setRange(model.lo(), Math.max(model.lo(), model.hi() + (int) Math.signum(amount)));
            lastInput = NeoAnim.now();
            return true;
        }
        return super.onMouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    public void removed() {
        super.removed();
        closeModel();
    }

    /** Gives the graphics memory back and stops the threads. */
    private void closeModel() {
        if (closedModel) {
            return;
        }
        closedModel = true;
        if (model != null) {
            model.close();
        }
        NeoGfx3d.free(floor);
        floor = null;
    }
}
