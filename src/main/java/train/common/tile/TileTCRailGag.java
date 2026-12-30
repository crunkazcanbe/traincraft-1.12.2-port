package train.common.tile;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import java.util.Random;

public class TileTCRailGag extends TileEntity {

	protected Random rand = new Random();
	protected Side side;
	public int originX;
	public int originY;
	public int originZ;
	public String type = "";
	public float bbHeight = 0.125f;
	public boolean canPlaceRollingstock = true;

	/** False while a piece is still being laid. Its block would then ask about (0, 0, 0): in worlds with air there (the End,
	 *  void worlds) the piece took itself apart again and the click failed, and breaking one took away the block at 0, 0, 0. */
	public boolean hasOrigin() { return originX != 0 || originY != 0 || originZ != 0; }

	@Override
	public void readFromNBT(NBTTagCompound nbt) {

		originX = nbt.getInteger("originX");
		originY = nbt.getInteger("originY");
		originZ = nbt.getInteger("originZ");
		bbHeight = nbt.getFloat("bbHeight");
		type = nbt.getString("type");
		canPlaceRollingstock = nbt.getBoolean("canPlaceRollingstock");

		super.readFromNBT(nbt);
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt) {

		nbt.setInteger("originX", originX);
		nbt.setInteger("originY", originY);
		nbt.setInteger("originZ", originZ);
		nbt.setFloat("bbHeight", bbHeight);
		nbt.setBoolean("canPlaceRollingstock", canPlaceRollingstock);
		if (type.equals("")){
			type = "null";
		}
		nbt.setString("type", type);

		super.writeToNBT(nbt);
		return nbt;
	}

	/** Chunk-load sync (GitHub issue #3): without this the client got these blocks with no origin/type/height, so
	 *  its idea of the track's hitbox differed from the server's on long tracks. */
	@Override
	public NBTTagCompound getUpdateTag() {
		return this.writeToNBT(new NBTTagCompound());
	}

	@Override
	public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {

		NBTTagCompound nbt = new NBTTagCompound();
		this.writeToNBT(nbt);

		return new SPacketUpdateTileEntity(this.pos, 1, nbt);
	}
	
	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt){
		this.readFromNBT(pkt.getNbtCompound());
		super.onDataPacket(net, pkt);
	}
}