package railtest;

import java.io.*;
import java.util.*;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import train.common.api.*;
import train.common.items.*;
import train.common.library.*;
import train.common.tile.*;
import train.common.wreck.Wreck;

/** Lays real Traincraft track with the real items, puts real coupled trains on it, drives them there and back, prints numbers. */
@Mod(modid = "railtest", name = "Rail test", version = "1", acceptableRemoteVersions = "*", dependencies = "after:tc")
public class RailTest {
    static final int[] DX = {0, -1, 0, 1}, DZ = {1, 0, -1, 0};   // 0 south 1 west 2 north 3 east
    static final int GROUND = 3;
    WorldServer w;
    FakePlayer p;
    PrintStream out;
    Deque<Run> todo = new ArrayDeque<>();
    Run cur;
    boolean started;

    @Mod.EventHandler public void init(FMLInitializationEvent e) { MinecraftForge.EVENT_BUS.register(this); }

    // in a client: /railtest build <dir> <cars> <pieces...> | drive <km/h> | rev | stop | wreck <i> <severity> | rerail <i> | info | clean
    int free = 50;
    @Mod.EventHandler public void cmds(FMLServerStartingEvent e) {
        e.registerServerCommand(new net.minecraft.command.CommandBase() {
            public String getName() { return "railtest"; }
            public String getUsage(net.minecraft.command.ICommandSender s) { return "railtest"; }
            void say(net.minecraft.command.ICommandSender s, String m) { System.out.println("[RAILTEST] " + m); }
            public void execute(MinecraftServer server, net.minecraft.command.ICommandSender s, String[] a) {
                w = server.getWorld(0);
                if (p == null || p.world != w) { p = new FakePlayer(w, new GameProfile(UUID.nameUUIDFromBytes("railtest".getBytes()), "railtest")); p.capabilities.isCreativeMode = true; cur = null; }
                manual = started = true;
                try {
                    if (a[0].equals("sheet")) { sheet = new Sheet(RailTest.this, server.getPlayerList().getPlayers().get(0), a.length > 1 ? a[1] : ""); return; }
                    if (a[0].equals("build")) {
                        cur = new Run("manual", Integer.parseInt(a[1]), 0, a[2].split(","), Arrays.copyOfRange(a, 3, a.length), free++);
                        cur.build();
                        say(s, "at " + cur.ox + " " + cur.oz + " end " + cur.end[0] + " " + cur.end[1]);
                    } else if (a[0].equals("drive")) { cur.kmh = Double.parseDouble(a[1]); cur.phase = 0; cur.lay = 0; }
                    else if (a[0].equals("rev")) { cur.dirX = -cur.dirX; cur.dirZ = -cur.dirZ; cur.lay = 0; }
                    else if (a[0].equals("stop")) { cur.phase = -2; for (EntityRollingStock c : cur.train) c.motionX = c.motionZ = 0; }
                    else if (a[0].equals("wreck")) Wreck.derail(cur.train.get(Integer.parseInt(a[1])), Integer.parseInt(a[2]), a.length > 3 ? -1 : 1, "test");
                    else if (a[0].equals("click")) Click.go();   // the game's own right click, both hands
                    else if (a[0].equals("clean")) { cur.clean(); }
                    for (EntityRollingStock c : cur.train) say(s, c.getClass().getSimpleName() + " id=" + c.getEntityId() + String.format(" %.2f %.2f %.2f box=%.2f yaw=%.1f srr=%.1f wreck=%d dead=%s color=%d accepts=%s bogie=%s", c.posX, c.posY, c.posZ, c.getEntityBoundingBox().minY, c.rotationYaw, c.serverRealRotation, Wreck.state(c), c.isDead, c.getColor(), String.valueOf(c.acceptedColors).replace(" ", ""), c.bogieLoco == null ? "-" : String.format("%.2f %.2f %.2f", c.bogieLoco.posX, c.bogieLoco.posY, c.bogieLoco.posZ)));
                } catch (Throwable t) { t.printStackTrace(); say(s, "failed " + t); }
            }
        });
    }
    boolean manual, keepAny;
    PrintStream parked;

    @Mod.EventHandler public void go(FMLServerStartedEvent e) {
        if (System.getProperty("railtest.plan") == null) return;
        MinecraftServer s = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        w = s.getWorld(0);
        w.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
        w.disableLevelSaving = true;   // the autosave unloads chunks without players
        p = new FakePlayer(w, new GameProfile(UUID.nameUUIDFromBytes("railtest".getBytes()), "railtest"));
        p.capabilities.isCreativeMode = true;
        try {
            out = new PrintStream(new FileOutputStream(System.getProperty("railtest.out", "railtest.txt")), true);
            if (System.getProperty("railtest.save") != null) parked = new PrintStream(new FileOutputStream(System.getProperty("railtest.save")), true);
            if (System.getProperty("railtest.load") != null) {
                for (String line : java.nio.file.Files.readAllLines(new File(System.getProperty("railtest.load")).toPath())) {
                    String[] a = line.split("\\|");
                    Run r = new Run(a[0] + " (loaded)", Integer.parseInt(a[1]), Double.parseDouble(a[2]), null, null, Integer.parseInt(a[3]));
                    r.end = new double[]{Double.parseDouble(a[4]), Double.parseDouble(a[5])}; r.begin = new double[]{Double.parseDouble(a[6]), Double.parseDouble(a[7])}; r.h = Integer.parseInt(a[8]); r.ids = a[9].split(",");
                    todo.add(r);
                }
                started = true; return;
            }
            if (Boolean.getBoolean("railtest.things")) new Things(w, p, out).all();
            // plan line: name | dirs | speeds km/h | loco,wagon,wagon | pieces; TRACKS or STOCK instead of a file = every piece / every train
            int n = 0;
            String plan = System.getProperty("railtest.plan");
            for (String line : plan.equals("NONE") ? new ArrayList<String>() : plan.equals("TRACKS") ? Plans.tracks() : plan.equals("STOCK") ? Plans.stock() : java.nio.file.Files.readAllLines(new File(plan).toPath())) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] a = line.split("\\s*\\|\\s*");
                for (char d : a[1].toCharArray()) for (String v : a[2].split(","))
                    todo.add(new Run(a[0], d - '0', Double.parseDouble(v), a[3].split(","), a[4].split("\\s+"), n++));
            }
        } catch (IOException x) { throw new RuntimeException(x); }
        started = true;
    }

    @SubscribeEvent public void tick(TickEvent.WorldTickEvent e) {
        if (!started || e.world != w) return;
        w.resetUpdateEntityTick();
        if (sheet != null) { if (e.phase == TickEvent.Phase.END) sheet.tick(); return; }
        if (!manual && e.phase == TickEvent.Phase.END) hurry();
        if (manual) {
            if (cur == null) return;
            if (e.phase == TickEvent.Phase.START) cur.drive(); else cur.manualTick();
            return;
        }
        if (e.phase == TickEvent.Phase.START) { for (Run r : active) r.drive(); return; }
        for (Run r : spent) if (!r.keep) r.forget(); spent.clear();
        while (active.size() < MANY && !todo.isEmpty()) {
            Run r = todo.poll();
            try { r.build(); active.add(r); } catch (Throwable t) { t.printStackTrace(); out.println(r.id() + " BUILD FAILED " + t); r.clean(); }
            break;
        }
        for (Iterator<Run> i = active.iterator(); i.hasNext(); ) {
            Run r = i.next();
            try { if (r.measure()) { r.clean(); i.remove(); } }
            catch (Throwable t) { t.printStackTrace(); out.println(r.id() + " CRASH " + t); r.clean(); i.remove(); }
        }
        if (active.isEmpty() && todo.isEmpty()) { out.println("DONE"); started = false; if (keepAny) w.disableLevelSaving = false; else net.minecraftforge.fml.common.FMLCommonHandler.instance().exitJava(0, true); w.getMinecraftServer().initiateShutdown(); }
    }

    /** no waiting between ticks: the server thinks it is behind */
    void hurry() {
        net.minecraftforge.fml.relauncher.ReflectionHelper.setPrivateValue(MinecraftServer.class, w.getMinecraftServer(), MinecraftServer.getCurrentTimeMillis() - 1000, "currentTime", "field_175591_ab");
    }
    Sheet sheet;
    final List<Run> spent = new ArrayList<>();
    static final int MANY = Integer.getInteger("railtest.many", 40);

    List<Run> active = new ArrayList<>();
    static boolean rail(Block b) { return b == BlockIDs.tcRail.block || b == BlockIDs.tcRailGag.block; }

    class Run {
        String name; int d; double kmh; String[] cars, pieces; int n;
        int x, y = GROUND + 1, z, h;         // cursor: next block to lay, heading
        int ox, oz, sx, sz;
        List<EntityRollingStock> train = new ArrayList<>();
        int t, phase, still, lay;
        double dirX, dirZ, len;
        Map<EntityRollingStock, double[]> last = new HashMap<>();
        double[] end, begin;
        Set<String> notes = new LinkedHashSet<>();
        double maxStep, minB = 99, maxB, maxYaw, minY = 999, maxY = -999, gapMin = 99, gapMax, maxSide, travel;
        boolean trace = Boolean.getBoolean("railtest.trace");
        List<BlockPos> laid = new ArrayList<>();

        Run(String name, int d, double kmh, String[] cars, String[] pieces, int n) {
            this.name = name; this.d = d; this.kmh = kmh; this.cars = cars; this.pieces = pieces; this.n = n;
        }
        String id() { return String.format("%-22s dir=%d v=%3.0f %s", name, d, kmh, (phase == 0 ? "FWD" : "REV") + (holes > 0 ? " HOLES" + holes : "")); }
        Block at(int x, int y, int z) { return w.getBlockState(new BlockPos(x, y, z)).getBlock(); }
        boolean use(ItemTCRail.TrackTypes type, int x, int y, int z, float yaw) {
            ItemTCRail it = null;
            for (net.minecraft.item.Item i : net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS)
                if (i instanceof ItemTCRail && ((ItemTCRail) i).getTrackType() == type) it = (ItemTCRail) i;
            if (it == null) throw new RuntimeException("no item for " + type);
            if (at(x, y - 1, z) == Blocks.AIR) support(x, y, z);
            p.rotationYaw = MathHelper.wrapDegrees(yaw);
            p.setPosition(x + 0.5, y, z + 0.5);
            ItemStack st = new ItemStack(it);
            p.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, st);
            return it.onItemUseInternal(st, p, w, x, y - 1, z, 1, 0.5f, 1f, 0.5f);
        }
        void support(int x, int y, int z) { w.setBlockState(new BlockPos(x, y - 1, z), Blocks.STONE.getDefaultState(), 2); }
        void straight(int c) {
            for (int i = 0; i < c; i++) {
                if (!use(ItemTCRail.TrackTypes.SMALL_STRAIGHT, x, y, z, h * 90)) throw new RuntimeException("straight at " + x + "," + y + "," + z + " found " + at(x, y, z));
                x += DX[h]; z += DZ[h];
            }
        }
        TileTCRail tile(int x, int y, int z) {
            TileEntity te = w.getTileEntity(new BlockPos(x, y, z));
            if (te instanceof TileTCRailGag) { TileTCRailGag g = (TileTCRailGag) te; te = w.getTileEntity(new BlockPos(g.originX, g.originY, g.originZ)); }
            return te instanceof TileTCRail ? (TileTCRail) te : null;
        }
        /** skip over the piece just laid */
        void over() { while (rail(at(x, y, z))) { x += DX[h]; z += DZ[h]; } }
        void turnExit(TileTCRail t, int s) {
            int nh = (h + (s > 0 ? 1 : 3)) & 3;
            double ex = t.cx + DX[h] * t.r + DX[nh] * 0.5, ez = t.cz + DZ[h] * t.r + DZ[nh] * 0.5;
            x = MathHelper.floor(ex); z = MathHelper.floor(ez); h = nh;
        }
        int diagFacing(int f, int nh) {
            int ddx = DX[f] + DX[nh], ddz = DZ[f] + DZ[nh];
            return ddx < 0 ? (ddz > 0 ? 4 : 5) : (ddz < 0 ? 6 : 7);
        }
        /** after a 45 degree curve (centre t.cx/cz, radius t.r): diagonal track, then the mirrored curve back to straight */
        void diagonal(TileTCRail t, int s, ItemTCRail.TrackTypes turn, int bx, int bz, int m, boolean back) {
            int nh = (h + (s > 0 ? 1 : 3)) & 3;
            double c = Math.sqrt(0.5) * t.r;
            double tx = t.cx - DX[nh] * c + DX[h] * c, tz = t.cz - DZ[nh] * c + DZ[h] * c;   // the 45 degree point
            double offX = tx - (bx + 0.5), offZ = tz - (bz + 0.5);
            int f2 = (int) Math.round(2 * (offX * DX[h] + offZ * DZ[h])), s2 = (int) Math.round(2 * (offX * DX[nh] + offZ * DZ[nh]));
            int ex = bx + DX[h] * (f2 + m) + DX[nh] * (s2 + m), ez = bz + DZ[h] * (f2 + m) + DZ[nh] * (s2 + m);
            if (back) {
                float yaw = (h ^ 2) * 90 + (s > 0 ? 20 : -20);
                p.setSneaking(true);   // the short form, made to join another piece
                boolean far = use(turn, ex, y, ez, yaw);
                p.setSneaking(false);
                if (!far) throw new RuntimeException("far 45 curve");
            }
            int df = diagFacing(h, nh), ddx = DX[h] + DX[nh], ddz = DZ[h] + DZ[nh], cnt = 0;
            if (over != null) {   // a crossing half way along the diagonal
                double qx = tx + ddx * 6.3, qz = tz + ddz * 6.3;
                int a = MathHelper.floor(qx), b = df == 6 || df == 4 ? (int) Math.round(qx + qz - 1) - a : a - (int) Math.round(qx - qz);
                if (over.name().contains("FOUR_WAYS") || over.name().contains("DIAGONAL_TWO")) {
                    if (!use(over, a, y, b, h * 90)) throw new RuntimeException("crossing on the diagonal");
                } else if (!use(over, a - DX[h], y, b - DZ[h], h * 90 + s * 20)) throw new RuntimeException("crossing on the diagonal");
            }
            if (with != null) {   // a longer diagonal piece in the middle, the gaps are filled with small ones below
                boolean laid = false;
                for (double k = 2.5; k < 5 && !laid; k += 0.25) {
                    int a = MathHelper.floor(tx + ddx * k), b = df == 6 || df == 4 ? (int) Math.round(tx + ddx * k + tz + ddz * k - 1) - a : a - (int) Math.round(tx + ddx * k - tz - ddz * k);
                    laid = use(with, a, y, b, 45 + 90 * (df - 4));
                }
                if (!laid) throw new RuntimeException("could not place " + with + " on the diagonal");
            }
            int px = Integer.MIN_VALUE, pz = 0;
            for (double k = -1; k < m + 3; k += 0.1) {
                double qx = tx + ddx * k, qz = tz + ddz * k;
                int a = MathHelper.floor(qx), b;
                // block whose diagonal (corner to corner) is nearest the line
                if (df == 6 || df == 4) b = (int) Math.round(qx + qz - 1) - a; else b = a - (int) Math.round(qx - qz);
                if (a == px && b == pz) continue;
                px = a; pz = b;
                // the last one before the far curve only fits laid from the other side
                if (use(ItemTCRail.TrackTypes.SMALL_DIAGONAL_STRAIGHT, a, y, b, 45 + 90 * (df - 4)) || !rail(at(a, y, b)) && use(ItemTCRail.TrackTypes.SMALL_DIAGONAL_STRAIGHT, a, y, b, 45 + 90 * ((df - 2) & 3))) cnt++;
            }
            for (double k = 0; k < m; k += 0.05) if (!rail(at(MathHelper.floor(tx + ddx * k), y, MathHelper.floor(tz + ddz * k)))) { holes++; }
            notes.add("diag=" + cnt);
            if (back) { x = ex; z = ez; over(); } else { h = 8 + df; x = MathHelper.floor(tx + ddx * m); z = MathHelper.floor(tz + ddz * m); }
        }

        String[] ids;
        int holes, parkedAt = -1;
        ItemTCRail.TrackTypes over, with;
        boolean check;   // afterwards: livery, save and load, wreck
        int subject;
        void chunks() {
            for (int cx = -9; cx <= 9; cx++) for (int cz = -9; cz <= 9; cz++) if (Math.abs(cx) < 4 || Math.abs(cz) < 4 || cx * DX[d] + cz * DZ[d] >= -3) w.getChunk((ox >> 4) + cx, (oz >> 4) + cz);
        }
        void reload() {
            ox = 5000 * (n % 10) - 20000; oz = 5000 * (n / 10) - 20000; chunks(); phase = -3; t = 0;
        }
        void build() {
            if (ids != null) { reload(); return; }
            h = d; ox = x = sx = 5000 * (n % 10) - 20000; oz = z = sz = 5000 * (n / 10) - 20000;
            chunks();
            for (String q : pieces) {
                String[] a = q.split(":");
                if (a[0].equals("S")) { straight(Integer.parseInt(a[1])); continue; }
                if (a[0].equals("ON")) { over = ItemTCRail.TrackTypes.valueOf(a[1]); continue; }
                if (a[0].equals("WITH")) { with = ItemTCRail.TrackTypes.valueOf(a[1]); continue; }
                if (a[0].equals("CHECK")) { check = true; subject = Integer.parseInt(a[1]); continue; }
                if (a[0].equals("OPEN")) { x += DX[h] * Integer.parseInt(a[1]); z += DZ[h] * Integer.parseInt(a[1]); continue; }   // no track from here on
                if (a[0].equals("SIDES")) {   // the other line of the crossing just laid
                    int side = (h + 1) & 3; double cx = x - DX[h] * 1.5, cz = z - DZ[h] * 1.5;
                    for (int u = -8; u <= 8; u++) { int ax = MathHelper.floor(cx + 0.01 + DX[side] * u), az = MathHelper.floor(cz + 0.01 + DZ[side] * u); if (!rail(at(ax, y, az))) use(ItemTCRail.TrackTypes.SMALL_STRAIGHT, ax, y, az, side * 90); }
                    continue;
                }
                if (a[0].equals("WALL")) { for (int i = 0; i < 3; i++) w.setBlockState(new BlockPos(x, y + i, z), Blocks.STONE.getDefaultState(), 2); x += DX[h] * 10; z += DZ[h] * 10; continue; }
                if (a[0].equals("PARKED")) parkedAt = Integer.parseInt(a[1]);   // an uncoupled wagon standing in the way
                if (a[0].equals("PARKED")) continue;
                if (a[0].equals("DOWN")) { y -= 1; continue; }
                ItemTCRail.TrackTypes type = ItemTCRail.TrackTypes.valueOf(a[0]);
                int s = a.length > 1 && a[1].equals("L") ? -1 : 1;
                int bx = x, bz = z;
                if (type.name().contains("DIAGONAL_STRAIGHT")) throw new RuntimeException("diagonals go WITH a 45 degree turn");
                if (type.name().contains("FOUR_WAYS") || type.name().contains("DIAGONAL_TWO")) { x += DX[h]; z += DZ[h]; }
                p.setSneaking(a.length > 2 && a[2].contains("sneak"));
                boolean ok = use(type, x, y, z, h * 90 + s * 20);
                p.setSneaking(false);
                if (!ok) throw new RuntimeException("could not place " + q + " at " + x + "," + y + "," + z);
                TileTCRail t = tile(x, y, z);
                String nm = a[0];
                if (nm.contains("CROSSING") && a.length > 1 && a[1].equals("across"))   // as if laid from the side
                    for (TileEntity te : new ArrayList<>(w.loadedTileEntityList)) if (te instanceof TileTCRail && te.getPos().distanceSq(bx, y, bz) < 16 && ((TileTCRail) te).getType().contains("CROSSING")) ((TileTCRail) te).setFacing((d + 1) & 3);
                if (nm.contains("SWITCH")) {
                    boolean div = a[a.length - 1].equals("div") || a[a.length - 1].equals("divend");
                    over(); int fx = x, fz = z;
                    int swx = bx, swz = bz; TileTCRail sw = null, tn = null;
                    for (BlockPos q2 : BlockPos.getAllInBox(new BlockPos(bx - 14, y, bz - 14), new BlockPos(bx + 14, y, bz + 14))) {
                        TileEntity te = w.getTileEntity(q2);
                        if (te instanceof TileTCRail) {
                            TileTCRail r = (TileTCRail) te;
                            if (ItemTCRail.isTCSwitch(r)) sw = r;
                            if (r.getType().contains("TURN") && r.r > 0) tn = r;
                        }
                    }
                    if (sw == null) throw new RuntimeException("no switch tile");
                    if (div) {
                        if (tn == null) throw new RuntimeException("no turn tile");
                        w.setBlockState(((TileEntity) sw).getPos().down(), Blocks.REDSTONE_BLOCK.getDefaultState(), 3);
                        for (int i = 0; i < 40; i++) for (Object o : new ArrayList<Object>(w.loadedTileEntityList)) if (o instanceof TileTCRail && ((TileEntity) o).getPos().distanceSq(bx, y, bz) < 400) ((net.minecraft.util.ITickable) o).update();
                        notes.add("switch=" + sw.getSwitchState() + "/" + sw.getType());
                        if (!sw.getSwitchState()) { sw.changeSwitchState(w, sw, ((TileEntity) sw).getPos().getX(), ((TileEntity) sw).getPos().getY(), ((TileEntity) sw).getPos().getZ()); sw.setSwitchState(true, false); }
                        points = sw; pointsWere = true;
                        if (nm.contains("45")) {
                            x = bx; z = bz;
                            // the curve starts one block in
                            diagonal(tn, s, ItemTCRail.TrackTypes.MEDIUM_45DEGREE_TURN, bx + DX[h], bz + DZ[h], 10, !a[a.length - 1].equals("divend"));
                        } else if (nm.contains("PARALLEL")) {   // the end of the other line: farthest to the side, then farthest ahead
                            int nh = (h + (s > 0 ? 1 : 3)) & 3, bs = 0, bf = 0;
                            for (int u = 0; u <= 12; u++) for (int v = 0; v <= 30; v++) if (rail(at(bx + DX[nh] * u + DX[h] * v, y, bz + DZ[nh] * u + DZ[h] * v)) && u >= bs) { bs = u; bf = v; }
                            x = bx + DX[nh] * bs + DX[h] * (bf + 1); z = bz + DZ[nh] * bs + DZ[h] * (bf + 1);
                        }
                        else { x = bx; z = bz; turnExit(tn, s); over(); }
                    }
                } else if (nm.contains("CURVED_SLOPE")) { turnExit(t, s); y++; }
                else if (nm.contains("SLOPE")) { over(); y++; }
                else if (nm.contains("45DEGREE")) diagonal(t, s, type, bx, bz, with != null && with.name().contains("VERY_LONG") ? 22 : 12, true);
                else if (nm.contains("PARALLEL")) {
                    int nh = (h + (s > 0 ? 1 : 3)) & 3; int k = 0;
                    while (rail(at(x + DX[h], y, z + DZ[h])) || rail(at(x + DX[nh], y, z + DZ[nh]))) {
                        if (rail(at(x + DX[h], y, z + DZ[h]))) { x += DX[h]; z += DZ[h]; } else { x += DX[nh]; z += DZ[nh]; }
                        if (++k > 60) break;
                    }
                    x += DX[h]; z += DZ[h];
                }
                else if (nm.contains("TURN")) turnExit(t, s);
                else over();   // crossings, straights
            }
            if (h < 4) end = new double[]{x + 0.5 - DX[h] * 6, z + 0.5 - DZ[h] * 6}; else end = new double[]{x + 0.5, z + 0.5};
            // the train: locomotive in front, on the first straight
            double back = 0;
            int lead = Integer.parseInt(pieces[0].split(":")[1]);
            int pos = lead - 6;
            for (String c : cars) {
                EnumTrains et = null;
                for (EnumTrains q : EnumTrains.values()) if (q.getEntityClass().getSimpleName().equalsIgnoreCase(c)) et = q;
                if (et == null) throw new RuntimeException("no train " + c);
                Entity prev = train.isEmpty() ? null : train.get(train.size() - 1);
                int bx = ox + DX[d] * pos, bz = oz + DZ[d] * pos;
                p.rotationYaw = MathHelper.wrapDegrees(d * 90);
                EntityMinecart m = ((ItemRollingStock) et.getItem()).placeCart(p, new ItemStack(et.getItem()), w, bx, GROUND + 1, bz);
                if (m == null || m.isDead) throw new RuntimeException("cannot place " + c);
                EntityRollingStock r = (EntityRollingStock) m;
                if (prev != null) {
                    double o1 = r.getOptimalDistance((EntityMinecart) prev), o2 = ((EntityRollingStock) prev).getOptimalDistance(r), g = Math.min(o1 + o2, Math.min(o1, o2) + 2.3);   // near enough to couple
                    g += Math.abs(et.getBogieLocoPosition());   // its front bogie comes first
                    r.setPosition(prev.posX - DX[d] * g, r.posY, prev.posZ - DZ[d] * g);
                }
                train.add(r);
            }
            if (parkedAt >= 0) {
                EnumTrains et = null;
                for (EnumTrains q : EnumTrains.values()) if (q.getEntityClass().getSimpleName().equals("EntityFreightHopperUS")) et = q;
                ((ItemRollingStock) et.getItem()).placeCart(p, new ItemStack(et.getItem()), w, ox + DX[d] * parkedAt, GROUND + 1, oz + DZ[d] * parkedAt);
            }
            begin = new double[]{ox + 0.5 + DX[d] * (lead - 6), oz + 0.5 + DZ[d] * (lead - 6)};
            dirX = DX[d]; dirZ = DZ[d];
            phase = -1; t = 0;
        }

        boolean linked(EntityRollingStock a, EntityRollingStock b) { return a.cartLinked1 == b || a.cartLinked2 == b; }

        void manualTick() {
            t++;
            for (int i = 0; i + 1 < train.size(); i++) {
                EntityRollingStock a = train.get(i), b = train.get(i + 1);
                if (t == 10 + 8 * i) a.isAttaching = b.isAttaching = true;
                if (t == 16 + 8 * i) a.isAttaching = b.isAttaching = false;
            }
        }
        void drive() {
            if (phase < 0) return;
            EntityRollingStock l = train.get(0);
            if (Wreck.isWrecked(l)) return;
            if (l instanceof Locomotive) { ((Locomotive) l).setState("hot"); ((Locomotive) l).parkingBrake = false; ((Locomotive) l).isLocoTurnedOn = true; }
            double v = kmh / 216.0;
            double m = Math.sqrt(l.motionX * l.motionX + l.motionZ * l.motionZ);
            if (lay < 3 || m < 1e-3) { l.motionX = dirX * v; l.motionZ = dirZ * v; }
            else { l.motionX *= v / m; l.motionZ *= v / m; }
            lay++;
        }

        double yawOf(EntityRollingStock c) {
            if (c.bogieLoco != null) return Math.toDegrees(Math.atan2(c.bogieLoco.posZ - c.posZ, c.bogieLoco.posX - c.posX));
            return c.serverRealRotation;
        }

        boolean measure() {
            t++;
            if (phase == -3) {
                if (t < 60) return false;
                for (String q : ids) for (Object o : new ArrayList<Object>(w.loadedEntityList)) if (o instanceof EntityRollingStock && ((EntityRollingStock) o).getUniqueTrainID() == Integer.parseInt(q)) { train.add((EntityRollingStock) o); break; }
                if (train.size() != ids.length) { out.println("BAD  " + id() + " only " + train.size() + " of " + ids.length + " cars came back"); return true; }
                dirX = DX[d]; dirZ = DZ[d]; phase = 0; t = 0; lay = 0; reset(); return false;
            }
            if (phase == -1) {
                for (int i = 0; i + 1 < train.size(); i++) {   // couple them, like the stake does
                    EntityRollingStock a = train.get(i), b = train.get(i + 1);
                    if (t == 10 + 8 * i) a.isAttaching = b.isAttaching = true;
                    if (t == 16 + 8 * i) {
                        a.isAttaching = b.isAttaching = false;
                        if (!linked(a, b)) notes.add("NOT-COUPLED-" + i);
                    }
                }
                if (t < 30 + 8 * train.size()) return false;
                if (System.getProperty("railtest.save") != null) {
                    StringBuilder b = new StringBuilder();
                    b.append(name).append('|').append(d).append('|').append(kmh).append('|').append(n).append('|').append(end[0]).append('|').append(end[1]).append('|').append(begin[0]).append('|').append(begin[1]).append('|').append(h).append('|');
                    for (EntityRollingStock c : train) b.append(c.getUniqueTrainID()).append(',');
                    parked.println(b); keep = keepAny = true; out.println("ok   parked " + id() + notes); return true;
                }
                phase = 0; t = 0; lay = 0; String nc = notes.toString(); reset(); if (nc.contains("NOT-")) notes.add(nc);
                return false;
            }
            if (phase == 10) return checks();
            if (trace && t < 160) { StringBuilder b = new StringBuilder("TRACE " + name + " " + d + " t=" + t); for (EntityRollingStock c : train) b.append(String.format(" [%.2f v%.3f b%.2f v%.3f]", (c.posX - ox) * DX[d] + (c.posZ - oz) * DZ[d], c.motionX * DX[d] + c.motionZ * DZ[d], c.bogieLoco == null ? 0 : (c.bogieLoco.posX - ox) * DX[d] + (c.bogieLoco.posZ - oz) * DZ[d], c.bogieLoco == null ? 0 : c.bogieLoco.motionX * DX[d] + c.bogieLoco.motionZ * DZ[d])); out.println(b); }
            if (points != null && points.getSwitchState() != pointsWere) { pointsWere = !pointsWere; notes.add("POINTS-" + pointsWere + "@" + t + " tile " + (((TileEntity) points).isInvalid() ? "gone" : "there") + " power " + w.isBlockPowered(((TileEntity) points).getPos())); }
            EntityRollingStock l = train.get(0);
            boolean dead = false;
            for (int i = 0; i < train.size(); i++) {
                EntityRollingStock c = train.get(i);
                String tag = i == 0 ? "loco" : "car" + i;
                if (c.isDead) { notes.add(tag + "-GONE"); dead = true; continue; }
                if (Double.isNaN(c.posX + c.posY + c.posZ + c.motionX + c.motionZ)) { notes.add(tag + "-NAN"); dead = nan = true; continue; }
                double[] o = last.get(c);
                double yaw = yawOf(c);
                if (o != null) {
                    double dx = c.posX - o[0], dz = c.posZ - o[2], s = Math.sqrt(dx * dx + dz * dz);
                    maxStep = Math.max(maxStep, s);
                    double dy = Math.abs(MathHelper.wrapDegrees(yaw - o[3]));
                    maxYaw = Math.max(maxYaw, dy);
                    if (dy > 60) notes.add(tag + String.format("-FLIP(%.0f@%.1f,%.1f)", dy, c.posX - ox, c.posZ - oz));
                    if (s > 0.02 && t > 5) {
                        double tr = Math.toDegrees(Math.atan2(dz, dx));
                        double rel = Math.abs(MathHelper.wrapDegrees(yaw - tr));
                        if (c.bogieLoco != null) { if (rel > 90) rel = 180 - rel; maxSide = Math.max(maxSide, rel); }
                    }
                    if (i == 0 && s > 0.02) { dirX = dx / s; dirZ = dz / s; }
                    if (i == 0) { travel += s; still = s < kmh / 216 * 0.15 ? still + 1 : 0; }
                    if (s < 1e-4 && i == 0 && t > 5) notes.add(String.format("loco-stop(%.1f,%.1f)", c.posX - ox, c.posZ - oz));
                    if (trace) out.println("  " + t + " " + tag + String.format(" %.3f %.3f %.3f yaw=%.1f bog=%s m=%.3f,%.3f", c.posX - ox, c.posY, c.posZ - oz, yaw, c.bogieLoco == null ? "-" : String.format("%.2f,%.2f,%.2f", c.bogieLoco.posX - ox, c.bogieLoco.posY, c.bogieLoco.posZ - oz), c.motionX, c.motionZ)
                        + " col=" + c.collidedHorizontally + " " + at(MathHelper.floor(c.posX), MathHelper.floor(c.posY), MathHelper.floor(c.posZ)).getRegistryName());
                }
                last.put(c, new double[]{c.posX, c.posY, c.posZ, yaw});
                minY = Math.min(minY, c.posY); maxY = Math.max(maxY, c.posY);
                if (c.bogieLoco != null) {
                    double b = Math.sqrt(sq(c.bogieLoco.posX - c.posX) + sq(c.bogieLoco.posZ - c.posZ)) / Math.abs(c.bogieShift);
                    minB = Math.min(minB, b); maxB = Math.max(maxB, b);
                }
                if (Wreck.isWrecked(c)) { notes.add(tag + "-WRECK " + c.wreck.why); dead = true; }
                if (i > 0) {
                    EntityRollingStock a = train.get(i - 1);
                    if (!linked(a, c)) notes.add("UNCOUPLED-" + i);
                    double g = Math.sqrt(sq(a.posX - c.posX) + sq(a.posZ - c.posZ));
                    if (t > 40) { gapMin = Math.min(gapMin, g); gapMax = Math.max(gapMax, g); }
                }
            }
            double[] goal = phase == 0 ? end : begin;
            double dist = Math.sqrt(sq(l.posX - goal[0]) + sq(l.posZ - goal[1]));
            boolean there = dist < Math.max(1.2, kmh / 216 * 1.2);
            boolean stuck = still > 60 || t > 200 + 600 / (kmh / 216);
            if (!there && !dead && !stuck) return false;
            for (int i = 0; dead && i < 1; i++) notes.add(String.format("at(%.1f,%.1f)", l.posX - ox, l.posZ - oz));
            boolean bad = nan || !there || maxYaw > 60 || maxSide > 40 && maxStep > kmh / 216 + 0.1;   // a step to the side counts from a tenth of a block
            for (String s : notes) if (s.contains("UNCOUPLED") || s.contains("NOT-")) bad = true;
            out.println((bad ? "BAD  " : "ok   ") + id() + String.format(" %s t=%d step=%.2f/%.2f yaw=%.0f side=%.0f bogie=%.2f-%.2f gap=%.1f-%.1f y=%.2f-%.2f ", there ? "ARRIVED" : dead ? "DERAILED" : String.format("STUCK(%.1f,%.1f of %.1f,%.1f)", l.posX - ox, l.posZ - oz, goal[0] - ox, goal[1] - oz), t, maxStep, kmh / 216, maxYaw, maxSide, minB, maxB, gapMin, gapMax, minY, maxY) + notes);
            if (phase == 0 && there && !Boolean.getBoolean("railtest.oneway")) {
                phase = 1; t = 0; lay = 0;
                double[] o = {-l.motionX, -l.motionZ}; double m = Math.sqrt(o[0] * o[0] + o[1] * o[1]);
                if (m < 1e-6) { dirX = -DX[h & 3]; dirZ = -DZ[h & 3]; } else { dirX = o[0] / m; dirZ = o[1] / m; }
                for (EntityRollingStock c : train) { c.motionX = -c.motionX; c.motionZ = -c.motionZ; }
                reset();
                return false;
            }
            if (check) { phase = 10; t = 0; return false; }
            return true;
        }
        boolean nan, pointsWere; TileTCRail points;
        /** the car or locomotive this run is about: livery, seat, save and load, fuel, derailing */
        boolean checks() {
            EntityRollingStock c = train.get(subject);
            if (t == 1) {
                notes.clear();
                if (c.isDead) { out.println("BAD  " + name + " dir=" + d + " CHECK gone"); return true; }
                for (EntityRollingStock q : train) if (q != c) { if (q.bogieLoco != null) q.bogieLoco.setDead(); q.cartLinked1 = q.cartLinked2 = null; q.setDead(); }
                if (c instanceof Locomotive) ((Locomotive) c).isLocoTurnedOn = false;
                c.motionX = c.motionZ = 0;
                if (d == 0) Things.train(c, p, notes);
                return false;
            }
            if (t == 3) { Wreck.derail(c, 1 + (d & 1), 1, "test"); return false; }
            if (t < 120) return false;
            double low = c.getEntityBoundingBox().minY - (GROUND + 1);
            if (c.isDead) notes.add("WRECK-GONE");
            else { if (!Wreck.isWrecked(c)) notes.add("NOT-WRECKED"); if (low < -0.15 || low > 0.35 || Double.isNaN(low)) notes.add(String.format("WRECK-HEIGHT %.2f", low)); }
            out.println((notes.isEmpty() ? "ok   " : "BAD  ") + name + " dir=" + d + " CHECK " + notes);
            return true;
        }
        void reset() { notes.clear(); last.clear(); still = 0; maxStep = maxB = maxYaw = gapMax = maxSide = travel = 0; minB = gapMin = 99; minY = 999; maxY = -999; }
        boolean keep;
        void clean() {
            if (keep) return; for (EntityRollingStock c : train) { if (c.bogieLoco != null) c.bogieLoco.setDead(); c.setDead(); }
            if (!manual) spent.add(this);
        }
        /** forget the chunks: hundreds of test tracks do not fit in memory (nothing is saved in a sweep) */
        void forget() {
            for (int cx = -10; cx <= 10; cx++) for (int cz = -10; cz <= 10; cz++) {
                net.minecraft.world.chunk.Chunk c = w.getChunkProvider().loadedChunks.remove(ChunkPos.asLong((ox >> 4) + cx, (oz >> 4) + cz));
                if (c != null) c.onUnload();
            }
        }
    }
    static double sq(double a) { return a * a; }

    static class Click {
        static void go() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            mc.addScheduledTask(() -> {
                try { net.minecraftforge.fml.relauncher.ReflectionHelper.findMethod(net.minecraft.client.Minecraft.class, "rightClickMouse", "func_147121_ag").invoke(mc); System.out.println("[RAILTEST] clicked on " + mc.objectMouseOver); }
                catch (Exception x) { x.printStackTrace(); }
            });
        }
    }
}
