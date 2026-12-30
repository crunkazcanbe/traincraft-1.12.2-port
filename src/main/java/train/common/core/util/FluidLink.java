package train.common.core.util;

import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import java.util.function.Predicate;

/** Fluids to and from other mods, through Forge's fluid capability. Our tanks still speak the 1.7.10 interface inside
 *  (train.shim.forge.fluids), which no other 1.12.2 mod knows: filling a train from a tank under or over the track, and
 *  piping diesel into the generator, silently did nothing. */
public final class FluidLink {
	private FluidLink() {}

	/** Takes exactly this amount of a wanted fluid out of a block under the train or up to four blocks over it; null if there is none. */
	public static FluidStack draw(Entity train, int amount, Predicate<FluidStack> wanted) {
		for (int dy : new int[]{-1, 2, 3, 4}) {
			BlockPos pos = new BlockPos(train.posX, train.posY + dy, train.posZ);
			TileEntity tile = train.world.getTileEntity(pos);
			if (tile == null) continue;
			for (EnumFacing side : EnumFacing.values()) {
				IFluidHandler tank = tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side) ? tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side) : null;
				FluidStack test = tank == null ? null : tank.drain(amount, false);
				if (test != null && test.amount == amount && wanted.test(test)) return tank.drain(amount, true);
			}
		}
		return null;
	}

	/** Our side of it: hasCapability / getCapability of a machine or car with a tank ask this. Null for any other capability. */
	public static <T> T capability(Capability<T> capability, train.shim.forge.fluids.IFluidHandler tank, EnumFacing side) {
		if (capability != CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return null;
		EnumFacing from = side == null ? EnumFacing.UP : side;
		return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(new IFluidHandler() {
			@Override public IFluidTankProperties[] getTankProperties() {
				FluidTankInfo[] info = tank.getTankInfo(from);
				IFluidTankProperties[] out = new IFluidTankProperties[info == null ? 0 : info.length];
				for (int i = 0; i < out.length; i++) out[i] = new FluidTankProperties(info[i].fluid, info[i].capacity);
				return out;
			}
			@Override public int fill(FluidStack resource, boolean doFill) { return resource == null || !tank.canFill(from, resource.getFluid()) ? 0 : tank.fill(from, resource, doFill); }
			@Override public FluidStack drain(FluidStack resource, boolean doDrain) { return resource == null ? null : tank.drain(from, resource, doDrain); }
			@Override public FluidStack drain(int max, boolean doDrain) { return tank.drain(from, max, doDrain); }
		});
	}
}
