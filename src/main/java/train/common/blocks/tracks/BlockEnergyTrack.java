/**
 * A track that provides energy to ElectricTrains
 *
 * @author Spitfire4466
 */
package train.common.blocks.tracks;

import net.minecraftforge.energy.IEnergyStorage;
import train.common.core.util.EnergyCell;
import net.minecraftforge.fml.common.FMLCommonHandler;
import mods.railcraft.api.items.IToolCrowbar;
import train.common.tracks.ChargeHandler;
import train.common.tracks.ITrackPowered;
import train.common.tracks.ITrackTile;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import train.common.api.ElectricTrain;
import train.common.api.EntityRollingStock;
import train.common.core.handlers.ConfigHandler;
import train.common.library.Tracks;

public class BlockEnergyTrack extends TrackBaseTraincraft implements ITrackPowered, IEnergyStorage {
	public int maxEnergy = 2000;
	public int output = 500;
	public boolean isProvider = false;
	private Block thisBlock;
	private int updateTicks = 0;
	protected boolean powered = false;
	private ChargeHandler RFChandler;

	public BlockEnergyTrack() {
		this.speedController = SpeedControllerSteel.getInstance();
		RFChandler = new ChargeHandler(this, ChargeHandler.ConnectType.TRACK);
	}

	@Override
	public Tracks getTrackType() {
		return Tracks.ENERGY_TRACK;
	}

	private BlockPos pos() {
		return new BlockPos(getX(), getY(), getZ());
	}

	private Block getThisBlock() {
		if (thisBlock == null) {
			thisBlock = getWorld().getBlockState(pos()).getBlock();
		}
		return thisBlock;
	}

	public boolean isSimulating() {
		return !FMLCommonHandler.instance().getEffectiveSide().isClient();
	}

	@Override
	public void updateEntity() {
		if (getWorld().isRemote) {
			return;
		}
		updateTicks++;
		if (!ConfigHandler.ENERGYTRACK_USES_RF) {
			if (isPowered() && updateTicks % 2 == 0) {
				if (this.RFChandler.getCharge() < this.getMaxEnergy())
					this.RFChandler.addCharge(1);
			}

			if (updateTicks % 50 == 0)
				markBlockNeedsUpdate();

			return;
		}

		if (this.updateTicks % 10 == 0) {
			if (this.maxEnergy > this.RFChandler.getCharge()) {
				int x = this.getX();
				int y = this.getY();
				int z = this.getZ();
				drawFrom(pos().down(), EnumFacing.UP);
				for (EnumFacing side : EnumFacing.HORIZONTALS) {
					drawFrom(pos().offset(side), side.getOpposite());
					drawFrom(pos().offset(side).down(), side.getOpposite());
				}

				for (int[] p : new int[][]{{x - 1, z}, {x + 1, z}, {x, z - 1}, {x, z + 1}}) {
					for (int dy : new int[]{0, -1, 1}) {
						TileEntity te = this.getWorld().getTileEntity(new BlockPos(p[0], y + dy, p[1]));
						if (te instanceof ITrackTile && ((ITrackTile) te).getTrackInstance() instanceof BlockEnergyTrack) {
							BlockEnergyTrack neighbor = (BlockEnergyTrack) ((ITrackTile) te).getTrackInstance();
							if ((int) neighbor.getChargeHandler().getCharge() - (int) this.RFChandler.getCharge() > 1) {
								double diff = (neighbor.getChargeHandler().getCharge() - this.RFChandler.getCharge()) / 2.0;
								this.RFChandler.addCharge(diff);
								neighbor.getChargeHandler().removeCharge(diff);
							}
						}
					}
				}
			}
		}

		if (updateTicks % 50 == 0)
			markBlockNeedsUpdate();
	}

	@Override
	public TextureAtlasSprite getIcon() {
		if (RFChandler.getCharge() > 0)
			return getIcon(1);
		return getIcon(0);
	}

	@Override
	public boolean isFlexibleRail() {
		return true;
	}

	private void notifyNeighbors() {
		Block block = getThisBlock();
		getWorld().notifyNeighborsOfStateChange(pos(), block, true);
		getWorld().notifyNeighborsOfStateChange(pos().down(), block, true);

		markBlockNeedsUpdate();
	}

	@Override
	public boolean blockActivated(EntityPlayer player) {
		if (getWorld().isRemote) {
			return false;
		}
		ItemStack current = player.getHeldItemMainhand();

		if (train.common.tracks.RailTools.isCrowbar(current)) {
			IToolCrowbar crowbar = (IToolCrowbar) current.getItem();
			player.sendMessage(new TextComponentString("stored: " + (this.RFChandler.getCharge()) + "/" + (int) this.getMaxEnergy() + " RF"));
			markBlockNeedsUpdate();
			crowbar.onWhack(player, EnumHand.MAIN_HAND, current, pos());
			sendUpdateToClient();
			return true;
		}

		return false;
	}

	@Override
	public void onMinecartPass(EntityMinecart cart) {
		if (!(cart instanceof ElectricTrain)) {
			return;
		}
		if ((this.RFChandler.getCharge() > 20) && (((ElectricTrain) cart).fuelTrain) < (((ElectricTrain) cart).maxEnergy)) {
			double transfered = this.RFChandler.getCharge() * 0.05;
			(((EntityRollingStock) cart).fuelTrain) += transfered;
			this.RFChandler.removeCharge(transfered);
		}
	}

	@Override
	public boolean canUpdate() {
		return true;
	}

	@Override
	public void writeToNBT(NBTTagCompound nbttagcompound) {
		super.writeToNBT(nbttagcompound);
		nbttagcompound.setDouble("energy", RFChandler.getCharge());
		nbttagcompound.setBoolean("powered", this.powered);
	}

	@Override
	public void readFromNBT(NBTTagCompound nbttagcompound) {
		super.readFromNBT(nbttagcompound);
		RFChandler.setCharge(nbttagcompound.getDouble("energy"));
		this.powered = nbttagcompound.getBoolean("powered");
	}

	@Override
	public boolean isPowered() {
		return this.powered;
	}

	@Override
	public void setPowered(boolean powered) {
		this.powered = powered;
	}

	@Override
	public int getPowerPropagation() {
		return 5;
	}

	public double getMaxEnergy() {
		return this.maxEnergy;
	}

	private void drawFrom(BlockPos from, EnumFacing side) {
		// not from another energy track: those level their charge with each other below
		TileEntity tile = getWorld().getTileEntity(from);
		if (tile instanceof ITrackTile) return;
		receiveEnergy(EnergyCell.draw(getWorld(), from, side, Math.min(100, receiveEnergy(100, true))), false);
	}

	// Forge energy, reached through TileEntityTraincraftTrack
	@Override
	public int receiveEnergy(int amount, boolean simulate) {
		int n = Math.max(0, Math.min(amount, (int) (maxEnergy - RFChandler.getCharge())));
		if (!simulate && n > 0) RFChandler.addCharge(n);
		return n;
	}
	@Override
	public int extractEnergy(int amount, boolean simulate) {
		int n = Math.max(0, Math.min(amount, (int) RFChandler.getCharge()));
		if (!simulate && n > 0) RFChandler.removeCharge(n);
		return n;
	}
	@Override public int getEnergyStored() { return (int) RFChandler.getCharge(); }
	@Override public int getMaxEnergyStored() { return maxEnergy; }
	@Override public boolean canExtract() { return true; }
	@Override public boolean canReceive() { return true; }

	public ChargeHandler getChargeHandler() {
		return RFChandler;
	}
}
