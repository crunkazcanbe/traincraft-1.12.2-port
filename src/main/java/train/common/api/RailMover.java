package train.common.api;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import train.common.items.ItemTCRail;
import train.common.library.BlockIDs;
import train.common.tile.TileTCRail;

import java.util.ArrayList;
import java.util.List;

/**
 * Curves, curved slopes, diagonals and crossings, for a car's body AND a locomotive's front bogie (#42 #44 #46 #49 #51).
 *
 * The two used to have a copy each. The bogie's had no curved slopes, diagonals or diamond crossings: it stood still
 * there, the body drove past it and the locomotive turned round and lost its train. The body's used Entity.move(),
 * which sweeps the hitbox against the rail blocks' own collision slabs (up to a whole block high along a curved
 * slope), so cars caught on the very track they ran on. Here both follow the line of the track; only blocks that are
 * not track can stop them.
 */
final class RailMover {
	private RailMover() {}

	/** ride height on a slope above the slope's surface, on top of the entity's yOffset (same as the straight slope) */
	private static final double SLOPE_LIFT = 0.1D;

	/**
	 * Moves e by its own speed along the piece of track t.
	 *
	 * @param j       y of the rail block
	 * @param yOffset the entity's 1.7.10 yOffset: posY of a car standing at the bottom of block j is j + yOffset
	 * @param heading degrees, the line e last moved along (either way round), NaN if it has not moved yet
	 * @param solid   stop at blocks in the way (the body does, the bogie just goes with it)
	 * @return false if this piece is not one of the types above
	 */
	static boolean follow(EntityMinecart e, TileTCRail t, int j, double yOffset, double heading, boolean solid) {
		double v = Math.sqrt(e.motionX * e.motionX + e.motionZ * e.motionZ);
		double x, z, ux, uz, y = j + yOffset;
		boolean curvedSlope = ItemTCRail.isTCCurvedSlopeTrack(t);
		if (curvedSlope || ItemTCRail.isTCTurnTrack(t)) {
			double px = e.posX - t.cx, pz = e.posZ - t.cz, d = Math.sqrt(px * px + pz * pz);
			if (d < 1.0E-4 || t.r <= 0) return false;
			double way = px * e.motionZ - pz * e.motionX < 0 ? -1 : 1;   // round the centre, the way it is going (#27)
			double a = Math.atan2(pz, px) + way * v / t.r;
			ux = -way * Math.sin(a);
			uz = way * Math.cos(a);
			x = t.cx + t.r * Math.cos(a);
			z = t.cz + t.r * Math.sin(a);
			if (curvedSlope) y = EntityRollingStock.slopeSurfaceY(t, x, z) + yOffset + SLOPE_LIFT;
		} else {
			boolean cross = ItemTCRail.isTCTwoWaysCrossingTrack(t), diamond = ItemTCRail.isTCDiagonalCrossingTrack(t);
			boolean diagonal = ItemTCRail.isTCDiagonalStraightTrack(t);
			if (!cross && !diamond && !diagonal) return false;
			// direction of the track: eighths of a turn from +x towards +z. A crossing has several, take the one the
			// car came in on (not its motion: the couplers pull that a little sideways)
			int o;
			if (diagonal) o = (t.getFacing() & 1) == 1 ? 1 : 3;   // 5 and 7 run along x = z, 4 and 6 along x = -z
			else {
				double h = Double.isNaN(heading) ? Math.toDegrees(Math.atan2(e.motionZ, e.motionX)) : heading;
				o = cross ? 2 * MathHelper.floor(h / 90 + 0.5) : MathHelper.floor(h / 45 + 0.5);
			}
			ux = Math.cos(o * Math.PI / 4);
			uz = Math.sin(o * Math.PI / 4);
			if (ux * e.motionX + uz * e.motionZ < 0) {
				ux = -ux;
				uz = -uz;
			}
			x = e.posX;
			z = e.posZ;
			if ((o & 1) == 1) {   // onto the diagonal through the tile's corners
				int tx = t.getPos().getX(), tz = t.getPos().getZ();
				boolean same = (o & 2) == 0;
				double off = same ? (x - z - (tx - tz)) / 2 : (x + z - (tx + tz + 1)) / 2;
				x -= off;
				z += same ? off : -off;
			}
			x += ux * v;
			z += uz * v;
		}
		e.motionX = ux * v;
		e.motionY = 0;
		e.motionZ = uz * v;
		e.collidedHorizontally = solid && blocked(e, x, y - yOffset, z);
		if (e.collidedHorizontally) e.motionX = e.motionZ = 0;
		else e.setPosition(x, y, z);
		return true;
	}

	/** something other than track in the way? Half a block clear of the ground like on straight track, and narrow: it is the path that counts. */
	private static boolean blocked(Entity e, double x, double y, double z) {
		AxisAlignedBB box = new AxisAlignedBB(x - 0.25, y + 0.5, z - 0.25, x + 0.25, y + e.height, z + 0.25);
		List<AxisAlignedBB> hit = new ArrayList<>();
		for (BlockPos p : BlockPos.getAllInBox(new BlockPos(box.minX, box.minY, box.minZ), new BlockPos(box.maxX, box.maxY, box.maxZ))) {
			IBlockState s = e.world.getBlockState(p);
			if (s.getBlock() == BlockIDs.tcRail.block || s.getBlock() == BlockIDs.tcRailGag.block || s.getBlock() instanceof BlockRailBase) continue;
			s.addCollisionBoxToList(e.world, p, box, hit, e, false);
			if (!hit.isEmpty()) return true;
		}
		return false;
	}
}
