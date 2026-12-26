/*******************************************************************************
 * Copyright (c) 2014 Mrbrutal. All rights reserved.
 *
 * @name Traincraft
 * @author Mrbrutal
 ******************************************************************************/

package train.common.items;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import train.common.api.LiquidManager;
import train.common.Traincraft;
import train.common.library.ItemIDs;

public class ItemContainer extends ItemPart {

	public ItemContainer(String itemName){
		super(itemName);
		this.setMaxStackSize(64);
		this.setCreativeTab(Traincraft.tcTab);
	}

	@Override
	public Item getContainerItem() {
		return ItemIDs.emptyCanister.item;
	}

	@Override
	public ItemStack getContainerItem(ItemStack itemStack) {
		return new ItemStack(ItemIDs.emptyCanister.item);
	}


	/** Canister fluid (1000 mB) or null for the empty canister. */
	public static Fluid fluidOf(Item item) {
		// null until registered: other mods (Railcraft) scan every fluid container before our init runs
		// the REGISTERED instance: in big packs another mod owns "diesel", and a FluidStack of our own
		// unregistered instance has no registry delegate (NPE in any mod that compares it, e.g. Railcraft init)
		if (item == ItemIDs.diesel.item) return FluidRegistry.getFluid(LiquidManager.DIESEL.getName());
		if (item == ItemIDs.refinedFuel.item) return FluidRegistry.getFluid(LiquidManager.REFINED_FUEL.getName());
		return null;
	}

	/**
	 * 1.7.10 registered the canisters in FluidContainerRegistry (removed in 1.12), so the distillation tower,
	 * diesel trains and tanks saw no fluid in them (GitHub issue #31). This gives them the 1.12 fluid capability:
	 * full canister = 1000 mB, drained -> empty canister, empty canister + 1000 mB diesel/fuel -> full canister.
	 */
	@Override
	public ICapabilityProvider initCapabilities(ItemStack stack, NBTTagCompound nbt) {
		return new FluidBucketWrapper(stack) {
			@Override
			public FluidStack getFluid() {
				Fluid f = fluidOf(container.getItem());
				return f == null ? null : new FluidStack(f, Fluid.BUCKET_VOLUME);
			}

			@Override
			protected void setFluid(FluidStack fs) {
				if (fs == null) container = new ItemStack(ItemIDs.emptyCanister.item);
				else if (is(fs, LiquidManager.DIESEL)) container = new ItemStack(ItemIDs.diesel.item);
				else if (is(fs, LiquidManager.REFINED_FUEL)) container = new ItemStack(ItemIDs.refinedFuel.item);
			}

			@Override
			public boolean canFillFluidType(FluidStack fs) {
				return is(fs, LiquidManager.DIESEL) || is(fs, LiquidManager.REFINED_FUEL);
			}

			// by name: another mod may own the registered "diesel" fluid instance
			private boolean is(FluidStack fs, Fluid f) {
				return fs != null && fs.getFluid() != null && fs.getFluid().getName().equals(f.getName());
			}
		};
	}
}
