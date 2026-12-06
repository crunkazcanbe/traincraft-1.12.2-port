package train.common.api;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.*;
import train.shim.forge.fluids.*;
import net.minecraftforge.fluids.capability.IFluidHandler;
import train.common.api.LiquidManager.StandardTank;
import train.common.core.handlers.FuelHandler;

public abstract class SteamTrain extends Locomotive {

	public int fuelSlot = 1;
	public int waterSlot = 1;
	protected int maxTank;
	private int maxFuel = 20000;
	private int update = 8;
	private StandardTank theTank;
	private IFluidTank[] tankArray = new IFluidTank[1];

	/**
	 * 
	 * @param world
	 * @param capacity
	 */
	public SteamTrain(World world, int capacity) {
		this(capacity, world, null);
	}

	public SteamTrain(World world, int capacity, FluidStack filter) {
		this(capacity, world, filter);
	}

	private SteamTrain(int capacity, World world, FluidStack filter) {
		super(world);
		this.maxTank = capacity;
		if (filter == null) {
			this.theTank = LiquidManager.getInstance().new StandardTank(capacity);
		} else {
			this.theTank = LiquidManager.getInstance().new FilteredTank(capacity, filter);
		}
		tankArray[0] = theTank;
		dataWatcher.addObject(4, 0);
		numCargoSlots = 3;
		numCargoSlots1 = 3;
		numCargoSlots2 = 3;
		inventorySize = numCargoSlots + numCargoSlots2 + numCargoSlots1 + fuelSlot + waterSlot;//
		this.dataWatcher.addObject(23, 0);
	}

	/**
	 * returns the waterConsumption for each steam loco default is 200: rand.nextInt(200)==0
	 * 
	 * @return
	 */
	public int getWaterConsumption() {
		if (trainSpec != null) {
			return trainSpec.getWaterConsumption();
		}
		return 200;
	}

	@Override
	public void onUpdate() {
		super.onUpdate();
		/**
		 * so the client side knows the water amount
		 */
		if (world.isRemote) {
			return;
		}
		if (theTank != null && theTank.getFluid() != null) {
			this.dataWatcher.updateObject(23, theTank.getFluid().amount);
			// the GUI only draws the water gauge when this id matches water (it was always 0 -> no gauge)
			Integer flId = net.minecraftforge.fluids.FluidRegistry.getRegisteredFluidIDs().get(theTank.getFluid().getFluid());
			this.dataWatcher.updateObject(4, flId != null ? flId : 0);
		}

		if (theTank != null && theTank.getFluid() != null && getIsFuelled()) {
			if (theTank.getFluid().amount <= 1) {
				motionX *= 0.94;
				motionZ *= 0.94;
			}
		}
		else if (theTank != null && theTank.getFluid() == null) {
			this.dataWatcher.updateObject(23, 0);
			this.dataWatcher.updateObject(4, 0);
		}
		if (rand.nextInt(100) == 0 && getWater() > 0 && getIsFuelled()) {
			drain(EnumFacing.UP, getWaterConsumption() / 5, true);
		}
	}

	/**
	 * added for SMP, used by the HUD
	 * 
	 * @return
	 */
	public int getWater() {
		return (this.dataWatcher.getWatchableObjectInt(23));
	}

	/**
	 * used by the GUI
	 * 
	 * @return int
	 */
	public int getLiquidItemID() {
		return (this.dataWatcher.getWatchableObjectInt(4));
	}

	public StandardTank getTank() {
		return theTank;
	}

	@Override
	protected void writeEntityToNBT(NBTTagCompound nbttagcompound) {
		super.writeEntityToNBT(nbttagcompound);
		this.theTank.writeToNBT(nbttagcompound);
		nbttagcompound.setBoolean("canBeAdjusted", canBeAdjusted);
	}

	@Override
	protected void readEntityFromNBT(NBTTagCompound nbttagcompound) {
		super.readEntityFromNBT(nbttagcompound);
		this.theTank.readFromNBT(nbttagcompound);
		canBeAdjusted = nbttagcompound.getBoolean("canBeAdjusted");
	}

	public int getCartTankCapacity() {
		return maxTank;
	}

	private void placeInInvent(ItemStack itemstack1, SteamTrain loco) {
		for (int i = 2; i < loco.locoInvent.length; i++) {
			if (loco.locoInvent[i] == null) {
				loco.locoInvent[i] = itemstack1;
				return;
			}
			else if (loco.locoInvent[i] != null && loco.locoInvent[i].getItem() == itemstack1.getItem() && itemstack1.isStackable() &&
					(!itemstack1.getHasSubtypes() || locoInvent[i].getItemDamage() == itemstack1.getItemDamage()) && ItemStack.areItemStackTagsEqual(locoInvent[i], itemstack1)) {
				int var9 = locoInvent[i].getCount() + itemstack1.getCount();
				if (var9 <= itemstack1.getMaxStackSize()) {
					loco.locoInvent[i].setCount(var9);
					return;
				}
				else if (locoInvent[i].getCount() < locoInvent[i].getMaxStackSize()) {
					loco.locoInvent[i].grow(1);
					return;
				}
			}
			else if (i == loco.locoInvent.length - 1) {
				entityDropItem(itemstack1,1);
				return;
			}
		}
	}

	/**
	 * The water slot in the loco's GUI: empty a bucket (or any mod's fluid container) of water into the boiler and give
	 * the empty container back in a cargo slot. Forge's FluidUtil does the work, so it decrements the slot exactly once
	 * (GitHub issue #9).
	 */
	public void liquidInSlot(ItemStack itemstack, SteamTrain loco) {
		if (world.isRemote) return;
		this.update += 1;
		if (this.update % 8 != 0 || itemstack == null || itemstack.isEmpty() || theTank == null) return;
		ItemStack one = itemstack.copy();
		one.setCount(1);
		net.minecraftforge.fluids.FluidActionResult r = net.minecraftforge.fluids.FluidUtil.tryEmptyContainer(one, (net.minecraftforge.fluids.capability.IFluidHandler) theTank, Integer.MAX_VALUE, null, true);
		if (!r.isSuccess()) return;
		decrStackSize(1, 1);
		ItemStack empty = r.getResult();
		if (!empty.isEmpty()) placeInInvent(empty, loco);
		markDirty();
	}

	protected void checkInvent(ItemStack locoInvent0, ItemStack locoInvent1, SteamTrain loco) {
		if (!this.canCheckInvent)
			return;

		boolean hasCoalInTender = false;
		if (isLocoTurnedOn() && ticksExisted%10==0) {
			FluidStack drain = null;

			if(fill(EnumFacing.UP,new FluidStack(FluidRegistry.WATER, 100), false)==100) {
				blocksToCheck = new TileEntity[]{world.getTileEntity(new net.minecraft.util.math.BlockPos(MathHelper.floor(posX), MathHelper.floor(posY - 1), MathHelper.floor(posZ))),
						world.getTileEntity(new net.minecraft.util.math.BlockPos(MathHelper.floor(posX), MathHelper.floor(posY + 2), MathHelper.floor(posZ))),
						world.getTileEntity(new net.minecraft.util.math.BlockPos(MathHelper.floor(posX), MathHelper.floor(posY + 3), MathHelper.floor(posZ))),
						world.getTileEntity(new net.minecraft.util.math.BlockPos(MathHelper.floor(posX), MathHelper.floor(posY + 4), MathHelper.floor(posZ)))
				};

				for (TileEntity block : blocksToCheck) {
					if (drain == null && block instanceof IFluidHandler) {
						FluidStack testDrain = ((IFluidHandler) block).drain(100, false);
						if (testDrain != null &&
								testDrain.getFluid() == FluidRegistry.WATER &&
								testDrain.amount == 100) {
							drain = ((IFluidHandler) block).drain(100, true);
						}
					}
				}
			}

			if(cartLinked1 instanceof Tender){
				if(drain==null && fill(EnumFacing.UP,new FluidStack(FluidRegistry.WATER, 100), false)==100) {
					if (getFluid() == null || getFluid().getFluid() == FluidRegistry.WATER) {
						drain = ((Tender) cartLinked1).drain(EnumFacing.UP, new FluidStack(FluidRegistry.WATER, 100), true);
					}
				}
				for (int h = 0; h < ((Tender) cartLinked1).tenderItems.length; h++) {
					if (((Tender) cartLinked1).tenderItems[h] != null && FuelHandler.steamFuelLast(((Tender) cartLinked1).tenderItems[h]) != 0) {
						if (getFuel() < maxFuel && ((getFuel() + FuelHandler.steamFuelLast(((Tender) cartLinked1).tenderItems[h])) <= maxFuel)) {
							fuelTrain += FuelHandler.steamFuelLast(((Tender) cartLinked1).tenderItems[h]);
							hasCoalInTender = true;
							((Tender) cartLinked1).decrStackSize(h, 1);
							break;
						}
					}
				}


			} else if (cartLinked2 instanceof Tender){

				if(drain==null && fill(EnumFacing.UP,new FluidStack(FluidRegistry.WATER, 100), false)==100) {
					if (getFluid() == null || getFluid().getFluid() == FluidRegistry.WATER) {
						drain = ((Tender) cartLinked2).drain(EnumFacing.UP, new FluidStack(FluidRegistry.WATER, 100), true);
					}
				}


				for (int h = 0; h < ((Tender) cartLinked2).tenderItems.length; h++) {
					if (((Tender) cartLinked2).tenderItems[h] != null && FuelHandler.steamFuelLast(((Tender) cartLinked2).tenderItems[h]) != 0) {
						if (getFuel() < maxFuel && ((getFuel() + FuelHandler.steamFuelLast(((Tender) cartLinked2).tenderItems[h])) <= maxFuel)) {
							fuelTrain += FuelHandler.steamFuelLast(((Tender) cartLinked2).tenderItems[h]);
							hasCoalInTender = true;
							((Tender) cartLinked2).decrStackSize(h, 1);
							break;
						}
					}
				}
			}
			if (drain != null){
				fill(EnumFacing.UP, drain, true);
			}
		}
		if (!hasCoalInTender && locoInvent0 != null && FuelHandler.steamFuelLast(locoInvent0) != 0) {
			if (getFuel() < maxFuel && ((getFuel() + FuelHandler.steamFuelLast(locoInvent0) <= maxFuel))) {
				fuelTrain += FuelHandler.steamFuelLast(locoInvent0);
				decrStackSize(0, 1);
			}
		}


		if (locoInvent1 != null) {
			liquidInSlot(locoInvent1, loco);
			return;
		}
		if (getFuel() <= 0) {
			motionX *= 0.88;
			motionZ *= 0.88;
		}
	}

	/** Used for the gui */
	@Override
	public int getFuelDiv(int i) {
		if (world.isRemote) {
			return ((this.dataWatcher.getWatchableObjectInt(24) * i) / maxFuel);
		}
		return (this.fuelTrain * i) / maxFuel;
	}

	public void setCapacity(int capacity) {
		this.maxTank = capacity;
	}

	public int getCapacity() {
		return this.maxTank;
	}

	public int fill(EnumFacing from, FluidStack resource, boolean doFill) {
		return theTank.fill(resource, doFill);
	}

	public FluidStack drain(EnumFacing from, FluidStack resource, boolean doDrain) {
		if (resource == null || !resource.isFluidEqual(theTank.getFluid())) {
			return null;
		}
		return theTank.drain(resource.amount, doDrain);
	}

	public FluidStack drain(EnumFacing from, int maxDrain, boolean doDrain) {
		return theTank.drain(maxDrain, doDrain);
	}

	public boolean canFill(EnumFacing from, Fluid fluid) {
		return true;
	}

	public boolean canDrain(EnumFacing from, Fluid fluid) {
		return true;
	}

	public FluidTankInfo[] getTankInfo(EnumFacing from) {
		return new FluidTankInfo[] { theTank.getInfo() };
	}

	public FluidStack getFluid() {
		return theTank.getFluid();
	}

	public int getFluidAmount() {
		return theTank.getFluidAmount();
	}
}