package train.common.core.util;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import train.common.tile.TileTraincraft;

import java.util.Arrays;

public class Energy extends TileTraincraft {
	public EnergyCell energy = new EnergyCell(3000,80); //core energy value the first value is max storage and the second is transfer max.
	private EnumFacing[] sides = new EnumFacing[]{}; //defines supported sides

	public Energy(int inventorySlots, String name, int maxEnergy, int maxTransfer){
		super(inventorySlots, name);
		this.energy.setCapacity(maxEnergy);
		this.energy.setMaxTransfer(maxTransfer);
	}
	public Energy(){}

	public void pushEnergy(World world, int x, int y, int z, EnergyCell storage){
		for (EnumFacing side : getSides()) {
			if (storage.getEnergyStored() <= 0) return;
			IEnergyStorage to = EnergyCell.at(world, new BlockPos(x, y, z).offset(side), side.getOpposite());
			if (to != null && to.canReceive()) {
				storage.extractEnergy(to.receiveEnergy(Math.min(storage.getMaxExtract(), storage.getEnergyStored()), false), false);
			}
		}
	}

	//Implemented parts from the diesel generator
	@Override
	public void readFromNBT(NBTTagCompound nbtTag, boolean forSyncing) {
		super.readFromNBT(nbtTag, forSyncing);
		this.energy.readFromNBT(nbtTag);
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbtTag, boolean forSyncing) {
		super.writeToNBT(nbtTag, forSyncing);
		this.energy.writeToNBT(nbtTag);
		return nbtTag;
	}

	public void setSides(EnumFacing[] listOfSides){
		this.sides = listOfSides;
	}
	public EnumFacing[] getSides(){
		return this.sides;
	}

	public boolean canConnectEnergy(EnumFacing dir) {
		return Arrays.asList(sides).contains(dir);
	}

	/** What a cable or machine sees: a generator, so energy only comes out. */
	private final IEnergyStorage outlet = new IEnergyStorage() {
		@Override public int receiveEnergy(int max, boolean simulate) { return 0; }
		@Override public int extractEnergy(int max, boolean simulate) { return energy.extractEnergy(max, simulate); }
		@Override public int getEnergyStored() { return energy.getEnergyStored(); }
		@Override public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }
		@Override public boolean canExtract() { return true; }
		@Override public boolean canReceive() { return false; }
	};
	@Override
	public boolean hasCapability(Capability<?> capability, EnumFacing side) {
		return capability == CapabilityEnergy.ENERGY ? side == null || canConnectEnergy(side) : super.hasCapability(capability, side);
	}
	@Override
	public <T> T getCapability(Capability<T> capability, EnumFacing side) {
		if (capability == CapabilityEnergy.ENERGY) return hasCapability(capability, side) ? CapabilityEnergy.ENERGY.cast(outlet) : null;
		return super.getCapability(capability, side);
	}

	// 1.12 sends a block's data to the client through these (chunk load / block update); without them the client
	// forgets facings, colours, settings after a reload (GitHub issue #5)
	@Override
	public net.minecraft.nbt.NBTTagCompound getUpdateTag() { return writeToNBT(new net.minecraft.nbt.NBTTagCompound()); }
	@Override
	public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() { return new net.minecraft.network.play.server.SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
	@Override
	public void onDataPacket(net.minecraft.network.NetworkManager net, net.minecraft.network.play.server.SPacketUpdateTileEntity pkt) { readFromNBT(pkt.getNbtCompound()); }
}
