package railtest;

import java.io.*;
import java.util.*;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import train.common.api.*;
import train.common.items.*;
import train.common.library.*;

/** In a client: every train on real track in all four directions, drawn by the game's own renderer from the side and from the
 *  end; measures where the model stands, what is magenta, where the rider sits. /railtest sheet [stock|menus|Class,Class] */
class Sheet {
    static final int ROWS = 6;
    final RailTest t; final EntityPlayerMP p; final List<EnumTrains> todo = new ArrayList<>(); final boolean menus;
    final List<EntityRollingStock> now = new ArrayList<>(); final List<Integer> dirs = new ArrayList<>();
    int wait, bx, bz;
    final File dir = new File(System.getProperty("railtest.sheet", "sheet"));
    PrintStream out;
    volatile boolean drawn = true;

    Sheet(RailTest t, EntityPlayerMP p, String only) {
        this.t = t; this.p = p; menus = only.equals("menus");
        for (EnumTrains e : EnumTrains.values()) if (menus || only.isEmpty() || only.equals("stock") || Arrays.asList(only.split(",")).contains(e.getEntityClass().getSimpleName())) todo.add(e);
        dir.mkdirs(); try { out = new PrintStream(new FileOutputStream(new File(dir, menus ? "menus.txt" : "sheet.tsv")), true); } catch (IOException x) { throw new RuntimeException(x); }
        bx = MathHelper.floor(p.posX); bz = MathHelper.floor(p.posZ);
        RailTest.Run r = t.new Run("sheet", 0, 0, null, null, 0);
        // ROWS lines of straight track for each direction, 14 blocks apart; dir 0 and 2 share a line, laid from both ends
        for (int i = 0; i < ROWS; i++) {
            for (int k = -14; k <= 14; k++) {
                r.use(ItemTCRail.TrackTypes.SMALL_STRAIGHT, bx + 12 * (i + 1), 4, bz - 24 + k, 0);
                r.use(ItemTCRail.TrackTypes.SMALL_STRAIGHT, bx + 12 * (i + 1), 4, bz + 24 + k, 180);
                r.use(ItemTCRail.TrackTypes.SMALL_STRAIGHT, bx - 26 + k, 4, bz + 12 * (i + 1) - 40, 90);
                r.use(ItemTCRail.TrackTypes.SMALL_STRAIGHT, bx - 60 + k, 4, bz + 12 * (i + 1) - 40, 270);
            }
        }
    }
    BlockPos at(int i, int d) { return d == 0 ? new BlockPos(bx + 12 * (i + 1), 4, bz - 24) : d == 2 ? new BlockPos(bx + 12 * (i + 1), 4, bz + 24) : new BlockPos((d == 1 ? bx - 26 : bx - 60), 4, bz + 12 * (i + 1) - 40); }

    void tick() {
        if (menus) { menus(); return; }
        if (!drawn) return;
        if (wait > 0) { if (--wait == 0) { drawn = false; ClientSide.draw(this); } return; }
        for (EntityRollingStock c : now) { if (c.bogieLoco != null) c.bogieLoco.setDead(); c.setDead(); }
        now.clear(); dirs.clear();
        if (todo.isEmpty()) { ClientSide.end(this); System.out.println("[RAILTEST] SHEET DONE"); t.sheet = null; return; }
        for (int i = 0; i < ROWS && !todo.isEmpty(); i++) {
            EnumTrains e = todo.remove(0);
            for (int d = 0; d < 4; d++) {
                BlockPos q = at(i, d); t.p.rotationYaw = MathHelper.wrapDegrees(d * 90);
                try {
                    EntityRollingStock c = (EntityRollingStock) ((ItemRollingStock) e.getItem()).placeCart(t.p, new ItemStack(e.getItem()), t.w, q.getX(), 4, q.getZ());
                    if (c == null || c.isDead) { out.println("NOTPLACED\t" + e.getEntityClass().getSimpleName() + "\t" + d); continue; }
                    now.add(c); dirs.add(d);
                } catch (Throwable x) { x.printStackTrace(); out.println("NOTPLACED\t" + e.getEntityClass().getSimpleName() + "\t" + d + "\t" + x); }
            }
        }
        wait = 30;
    }

    /** every menu, opened for the real player: a picture of each kind, errors for the rest */
    static final BlockIDs[] TABLES = {BlockIDs.assemblyTableI, BlockIDs.assemblyTableII, BlockIDs.assemblyTableIII, BlockIDs.distilIdle, BlockIDs.openFurnaceIdle, BlockIDs.trainWorkbench, BlockIDs.generatorDiesel, BlockIDs.lantern};
    final Deque<Object[]> steps = new ArrayDeque<>(); int block;
    void step(int after, Runnable r) { steps.add(new Object[]{after, r}); }
    void menus() {
        if (wait > 0) { wait--; return; }
        if (!steps.isEmpty()) {
            Object[] s = steps.poll();
            try { ((Runnable) s[1]).run(); } catch (Throwable x) { x.printStackTrace(); out.println("BAD\t" + x); }
            wait = steps.isEmpty() ? 2 : (Integer) steps.peek()[0]; return;
        }
        if (block < TABLES.length) {
            BlockPos b = new BlockPos(bx, 4, bz + 2); BlockIDs id = TABLES[block++];
            step(0, () -> { t.w.setBlockToAir(b); t.w.setBlockState(b, id.block.getDefaultState(), 3); p.setPositionAndUpdate(bx + .5, 4, bz + .5); });
            step(8, () -> id.block.onBlockActivated(t.w, b, t.w.getBlockState(b), p, EnumHand.MAIN_HAND, EnumFacing.UP, .5f, 1, .5f));
            look(id.name(), null); return;
        }
        if (todo.isEmpty()) { ClientSide.end(this); System.out.println("[RAILTEST] SHEET DONE"); t.sheet = null; return; }
        EnumTrains e = todo.remove(0); BlockPos q = at(0, 0); EntityRollingStock[] c = new EntityRollingStock[1];
        step(0, () -> {
            t.p.rotationYaw = 0; p.setPositionAndUpdate(q.getX() + 3.5, 4, q.getZ() + .5);
            try { c[0] = (EntityRollingStock) ((ItemRollingStock) e.getItem()).placeCart(t.p, new ItemStack(e.getItem()), t.w, q.getX(), 4, q.getZ()); } catch (Exception x) { throw new RuntimeException(x); }
        });
        step(5, () -> c[0].processInitialInteract(p, EnumHand.MAIN_HAND));
        step(4, () -> { if (p.getRidingEntity() == c[0]) c[0].pressKey(7); });
        look(e.getEntityClass().getSimpleName(), c);
    }
    void look(String what, EntityRollingStock[] c) {
        step(6, () -> {
            boolean server = p.openContainer != p.inventoryContainer;
            ClientSide.menu(this, what, server, p.getRidingEntity() != null);
            if (server) { Set<String> no = new LinkedHashSet<>(); Things.menu(p.openContainer, p, no); if (!no.isEmpty()) out.println("BAD\t" + what + "\t" + no); }
        });
        step(3, () -> { p.closeScreen(); ClientSide.close(); if (c != null) { p.dismountRidingEntity(); if (c[0].bogieLoco != null) c[0].bogieLoco.setDead(); c[0].setDead(); } });
    }
}
