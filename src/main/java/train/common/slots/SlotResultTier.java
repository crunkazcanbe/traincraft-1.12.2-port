package train.common.slots;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import train.common.core.interfaces.ITier;
import train.common.core.managers.TierRecipe;
import train.common.core.managers.TierRecipeManager;

public class SlotResultTier extends Slot {

	private EntityPlayer thePlayer;
	private ITier tier2;
	/** The craft matrix inventory linked to this result slot. */
	private final IInventory craftMatrix;

	public SlotResultTier(EntityPlayer entityplayer, IInventory iinventory, int i, int j, int k) {
		super(iinventory, i, j, k);
		thePlayer = entityplayer;
		tier2 = (ITier) iinventory;
		craftMatrix = iinventory;
	}

	@Override
	public boolean isItemValid(ItemStack itemstack) {
		return false;
	}

	@Override
	public void onSlotChanged() {
		this.inventory.markDirty();
	}

	@Override
	public ItemStack onTake(EntityPlayer player, ItemStack itemstack) {
		// use up the ingredients of the recipe that actually matched (several recipes share an output item, e.g. dye
		// or coal variants); 1.12 never has null slots, so the old null check let toDecrease hit empty recipe slots (#30)
		ItemStack[] in = new ItemStack[10];
		for (int i = 0; i < 10; i++) {
			in[i] = inventory.getStackInSlot(i);
		}
		for (Object o : TierRecipeManager.getInstance().getTierRecipeList(tier2.Tier())) {
			TierRecipe recipe = (TierRecipe) o;
			ItemStack out = recipe.hasComponents(in);
			if (out != null && out.getItem() == itemstack.getItem()) {
				for (int i = 0; i < 10; i++) {
					int n = recipe.toDecrease(i);
					if (n > 0) {
						inventory.decrStackSize(i, n);
					}
				}
				break;
			}
		}
		this.onCrafting(itemstack);
		super.onTake(player, itemstack);
		FMLCommonHandler.instance().firePlayerCraftingEvent(player, itemstack, craftMatrix);
		return itemstack;
	}
}