package train.common.core.util;

import train.common.library.Info;

import net.minecraft.block.BlockRailBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import train.common.api.EntityRollingStock;
import train.common.api.Locomotive;


public class TraincraftUtil{

    public static Item getItemFromName(String name){
        net.minecraft.util.ResourceLocation rl = new net.minecraft.util.ResourceLocation(name);
        if (Item.REGISTRY.containsKey(rl)){
            return Item.REGISTRY.getObject(rl);
        } else {
            return null;
        }
    }

    public static ItemStack getItemFromUnlocalizedName(String itemName, int meta){
        Item item = getItemFromName(itemName);
        if(item != null){
            return new ItemStack(item, 1, meta);
        }
        return null;
    }

    public static byte getByteFromColor(String c){
        if(c.equals("Black")){
            return 0;
        } else if (c.equals("Red")){
            return 1;
        } else if(c.equals("Green")){
            return 2;
        } else if(c.equals("Brown")){
            return 3;
        } else if(c.equals("Blue")){
            return 4;
        } else if(c.equals("Purple")){
            return 5;
        } else if(c.equals("Cyan")){
            return 6;
        } else if(c.equals("LightGrey")){
            return 7;
        } else if(c.equals("Grey")){
            return 8;
        } else if(c.equals("Magenta")){
            return 13;
        } else if(c.equals("Lime")){
            return 10;
        } else if(c.equals("Yellow")){
            return 11;
        } else if(c.equals("LightBlue")){
            return 12;
        } else if(c.equals("Pink")){
            return 9;
        } else if(c.equals("Orange")){
            return 14;
        } else if(c.equals("White")){
            return 15;
        } else if(c.equals("Full")){
            return 101;
        } else if (c.equals("Empty")){
            return 100;
        }
        return 0;
    }

    public static byte[] getBytesFromColors(String[] c){
        byte[] ret = new byte[c.length];
        for(int i=0; i<c.length;i++){
            ret[i]=getByteFromColor(c[i]);
        }
        return ret;
    }

    public static boolean itemStackMatches(ItemStack item1, ItemStack item2){
    	return (item1.getItem() == item2.getItem()) && 
    			(item1.getItemDamage() == item2.getItemDamage() 
    				|| item1.getItemDamage() == OreDictionary.WILDCARD_VALUE
    				|| item2.getItemDamage() == OreDictionary.WILDCARD_VALUE);
    }

    public static boolean isRailBlockAt(World world, int x, int y, int z){
        return world.getBlockState(new net.minecraft.util.math.BlockPos(x,y,z)).getBlock() instanceof BlockRailBase;
    }

    public static final double degrees = (180d / Math.PI);
    public static final float radian = (float)(Math.PI / 180.0D);
    public static void updateRider(EntityRollingStock transport, double distance, double yOffset) {
        if(transport.getPassengers().isEmpty()){return;}
        net.minecraft.entity.Entity rider = transport.getPassengers().get(0);
        String cn = transport.getClass().getSimpleName();
        // Per-model, LIVE-tunable via ~/.config/dogpound/train-render.conf. Falls back to the
        // caller's hardcoded numbers so an untuned loco keeps its existing seat distance.
        //   seatFwd_<Class>  = blocks forward toward the cab (defaults to `distance`)
        //   seatSide_<Class> = sideways nudge (default 0)
        //   seatUp_<Class>   = raise/lower in the cab (defaults to `yOffset`)
        double dist = EntityRollingStock.seatConf("seatFwd_"  + cn, (float) distance);
        double side = EntityRollingStock.seatConf("seatSide_" + cn, 0.0F);
        double up   = EntityRollingStock.seatConf("seatUp_"   + cn, (float) yOffset);

        // #25: the seat follows the SAME yaw the renderer turned the model by (client: the value
        // RenderRollingStock stored in seatYaw; server: serverRealRotation, which is what gets synced
        // to the client for that render). Wagons keep rotationYaw.
        boolean loco = transport instanceof Locomotive;
        float basis = !loco ? transport.rotationYaw
                : (transport.world.isRemote && !Float.isNaN(transport.seatYaw)) ? transport.seatYaw : transport.serverRealRotation;
        double rr = Math.toRadians(basis);
        double dx, dz;
        if (loco) {
            // #25: Traincraft's seat distances are measured along (-sin, cos) of that yaw (upstream
            // updateRider used cos/sin(yaw + 90)); the 4.5.x code had this flipped, which put the
            // driver at the wrong end of the loco ("at the rear instead of the cab").
            dx = -dist * Math.sin(rr) + side * Math.cos(rr);
            dz =  dist * Math.cos(rr) + side * Math.sin(rr);
        } else {
            double th = Math.toRadians(90.0 - basis);
            double c = Math.cos(th), s = Math.sin(th);
            dx =  dist * c + side * s;
            dz = -dist * s + side * c;
        }
        // #25: no slope term. The model is not pitched by the renderer, and the synced pitch is
        // noisy on flat track (front bogie a few cm higher/lower than the body), so tan(pitch)*dist
        // bounced the rider up and down while driving.
        double y = transport.posY + transport.getMountedYOffset() + rider.getYOffset() + up;
        rider.setPosition(transport.posX + dx, y, transport.posZ + dz);
        // [TC-RIDE-DEBUG] where does the rider actually end up vs the train?
        if (transport.ticksExisted % 20 == 0) {
            if (Info.DEBUG_MOVEMENT) System.out.println("[TC-RIDE] side=" + (transport.world.isRemote ? "CLIENT" : "SERVER")
                + " trainY=" + String.format("%.3f", transport.posY)
                + " trainZ=" + String.format("%.3f", transport.posZ)
                + " riderY=" + String.format("%.3f", rider.posY)
                + " riderZ=" + String.format("%.3f", rider.posZ)
                + " mountY=" + String.format("%.3f", transport.getMountedYOffset())
                + " riderYOff=" + String.format("%.3f", rider.getYOffset())
                + " dist=" + String.format("%.3f", dist)
                + " basis=" + String.format("%.1f", basis)
                );
        }
    }

    public static float atan2f(double x, double z) {
        float pi =-3.141592653f;
        float multiplier = 1.0f;

        if (z < 0.0d) {
            if (x < 0.0d) {
                z = -z;
                x = -x;
            } else {
                z = -z;
                multiplier = -1.0f;
            }

        } else {
            if (x < 0.0d) {
                x = -x;
                multiplier = -1.0f;
            }

            pi = 0.0f;
        }

        double invDiv = 1.0D / (((z < x) ? x : z) * (1.0D / (ATAN2_SQRT - 1)));
        return (atan2[(int)(x * invDiv) * ATAN2_SQRT + (int)(z * invDiv)] + pi) * multiplier;
    }

    public static float atan2degreesf(double x, double y){
        return atan2f(x,y)*degreesF;
    }

    private static final int ATAN2_SQRT = (int) Math.sqrt(1024);
    private static final float[] atan2 = new float[1024];
    static {
        for (int i = 0; i < ATAN2_SQRT; i++) {
            for (int j = 0; j < ATAN2_SQRT; j++) {
                atan2[j * ATAN2_SQRT + i] = (float) Math.atan2((float) j / ATAN2_SQRT, (float) i / ATAN2_SQRT);
            }
        }
    }

    public static final float degreesF = (float) (180.0d / Math.PI);


}
