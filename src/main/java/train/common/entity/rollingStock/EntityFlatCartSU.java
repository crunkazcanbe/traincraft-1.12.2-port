package train.common.entity.rollingStock;

import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import train.common.api.EntityRollingStock;
import train.common.api.IPassenger;

public class EntityFlatCartSU extends EntityRollingStock implements IPassenger {

	public EntityFlatCartSU(World world) {
		super(world);
	}

	public EntityFlatCartSU(World world, double d, double d1, double d2) {
		this(world);
		setPosition(d, d1 + (double) yOffset, d2);
		motionX = 0.0D;
		motionY = 0.0D;
		motionZ = 0.0D;
		prevPosX = d;
		prevPosY = d1;
		prevPosZ = d2;
	}

	@Override
	public void updatePassenger(net.minecraft.entity.Entity passenger) {
		if(riddenByEntity==null){return;}
		riddenByEntity.setPosition(posX, posY + getMountedYOffset() + riddenByEntity.getYOffset() + 0.4, posZ);
	}

	@Override
	public void onUpdate(){
		super.onUpdate();
		// from the bottom up: taking 1 off the box again and again left nothing of it off the rails, and the car fell out of the world
		net.minecraft.util.math.AxisAlignedBB bb = getEntityBoundingBox();
		setEntityBoundingBox(new net.minecraft.util.math.AxisAlignedBB(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.minY + height - 1, bb.maxZ));
	}

	@Override
	public void setDead() {
		super.setDead();
		isDead = true;
	}

	@Override
	public boolean processInitialInteract(EntityPlayer entityplayer, net.minecraft.util.EnumHand hand) {
		playerEntity = entityplayer;
		if ((super.processInitialInteract(entityplayer, hand))) {
			return false;
		}
		if (entityplayer.getRidingEntity() == this){
			return false;
		}
		if (!world.isRemote) {
			ItemStack itemstack = entityplayer.inventory.getCurrentItem();
			if(lockThisCart(itemstack, entityplayer))return true;
			if (riddenByEntity != null && (riddenByEntity instanceof EntityPlayer) && riddenByEntity != entityplayer) {
				return true;
			}
			if (!world.isRemote) {
				entityplayer.startRiding(this);
			}
		}
		return true;
	}
	
	@Override
	public boolean canBeRidden() {
		return true;
	}

	@Override
	public boolean isStorageCart() {
		return false;
	}

	@Override
	public boolean isPoweredCart() {
		return false;
	}

	@Override
	public float getOptimalDistance(EntityMinecart cart) {
		return 1.7F;
	}
}