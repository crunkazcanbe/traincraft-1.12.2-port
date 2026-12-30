package train.common.core.util;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;

/** Energy store of our generators, on Forge's own energy system, which every 1.12.2 power mod understands. #52: this
 *  replaces the 1.7.10 cofh.api.energy classes the jar used to carry; Redstone Flux refuses to start when it sees them. */
public class EnergyCell extends EnergyStorage {
	public EnergyCell(int capacity, int maxTransfer) { super(capacity, maxTransfer); }

	public void setCapacity(int capacity) { this.capacity = capacity; energy = Math.min(energy, capacity); }
	public void setMaxTransfer(int maxTransfer) { maxReceive = maxExtract = maxTransfer; }
	public int getMaxExtract() { return maxExtract; }
	public void readFromNBT(NBTTagCompound nbt) { energy = Math.max(0, Math.min(capacity, nbt.getInteger("Energy"))); }
	public void writeToNBT(NBTTagCompound nbt) { nbt.setInteger("Energy", energy); }

	/** The energy store of the block at pos as seen from that side, or null. */
	public static IEnergyStorage at(World world, BlockPos pos, EnumFacing side) {
		TileEntity tile = world.isBlockLoaded(pos) ? world.getTileEntity(pos) : null;
		return tile != null && tile.hasCapability(CapabilityEnergy.ENERGY, side) ? tile.getCapability(CapabilityEnergy.ENERGY, side) : null;
	}

	/** Takes up to max out of the block at pos through that side. */
	public static int draw(World world, BlockPos pos, EnumFacing side, int max) {
		IEnergyStorage s = max > 0 ? at(world, pos, side) : null;
		return s != null && s.canExtract() ? s.extractEnergy(max, false) : 0;
	}
}
