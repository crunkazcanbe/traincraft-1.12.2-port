package train.common.core.plugins;

import net.minecraftforge.fml.common.registry.GameRegistry;
import mods.railcraft.api.crafting.Crafters;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreDictionary;
import train.common.Traincraft;
import train.common.core.util.TraincraftUtil;
import train.common.library.ItemIDs;
import train.common.library.Tracks;

import java.util.List;

public class PluginRailcraft {

	public static void init(){
		registerRecipes();
	}

	private static void registerRecipes(){
		for(Tracks track : Tracks.values()){
			if(track.crafting == null) continue;
			Object[] recipe = track.crafting.clone();
			boolean complete = true;
			for (int i = 0; i < recipe.length; i++) {
				if (recipe[i] instanceof RailcraftParts) recipe[i] = ((RailcraftParts) recipe[i]).stack();
				complete &= recipe[i] != null;
			}
			// a part can be switched off in Railcraft's own config: then only this recipe is missing (#53)
			if (complete) GameRegistry.addShapedRecipe(new ResourceLocation("traincraft", "track_" + track.getTag().replace(".", "_")), null, track.getOutput(), recipe);
			else Traincraft.tcLog.warn("No recipe for " + track.getTag() + ": Railcraft does not have all of its parts");
		}
		GameRegistry.addShapelessRecipe(new ResourceLocation("traincraft", "snowy_steel_track"), (ResourceLocation) null, Tracks.SNOWY_STEEL_TRACK.getOutput(), Ingredient.fromStacks(Tracks.STEEL_TRACK.getTrackSpec().getItem(1)), Ingredient.fromItem(Items.SNOWBALL));
		GameRegistry.addShapelessRecipe(new ResourceLocation("traincraft", "snowy_copper_track"), (ResourceLocation) null, Tracks.SNOWY_COPPER_TRACK.getOutput(), Ingredient.fromStacks(Tracks.COPPER_TRACK.getTrackSpec().getItem(1)), Ingredient.fromItem(Items.SNOWBALL));
		GameRegistry.addShapelessRecipe(new ResourceLocation("traincraft", "vanilla_snowy_track"), (ResourceLocation) null, Tracks.VANILLA_SNOWY_TRACK.getOutput(), Ingredient.fromItem(Item.getItemFromBlock(Blocks.RAIL)), Ingredient.fromItem(Items.SNOWBALL));
		List<ItemStack> copper = OreDictionary.getOres("ingotCopper");
		if (copper != null && !copper.isEmpty()) {
			int i = 0;
			for(ItemStack aCopper : copper){
				Crafters.rollingMachine().newRecipe(new ItemStack(ItemIDs.copperRail.item, 8))
						.name("traincraft", "copper_rail_" + (i++))
						.shaped("XXX", "   ", "XXX", 'X', aCopper);
			}
		}
		List<ItemStack> steel = OreDictionary.getOres("ingotSteel");
		if (steel != null && !steel.isEmpty()) {
			int i = 0;
			for(ItemStack aSteel : steel){
				Crafters.rollingMachine().newRecipe(new ItemStack(ItemIDs.steelRail.item, 16))
						.name("traincraft", "steel_rail_" + (i++))
						.shaped("XXX", "   ", "XXX", 'X', aSteel);
			}
		}
	}

	public enum RailcraftParts{
		COKE("fuel_coke", 0),
		INGOT_STEEL("ingot", 0),
		RAIL_STANDARD("rail", 0),
		RAIL_ADVANCED("rail", 1),
		RAIL_WOOD("rail", 2),
		RAIL_SPEED("rail", 3),
		RAIL_REINFORCED("rail", 4),
		RAILBED_WOOD("railbed", 0),
		RAILBED_STONE("railbed", 1);

		private final String itemName;
		private final int meta;
		RailcraftParts(String itemName, int meta){
			this.itemName = itemName;
			this.meta = meta;
		}

		/** The Railcraft item, or null. Asked for when it is used: the item names are the ones of Railcraft 12, and the
		 *  list of tracks can be loaded before Railcraft has registered its items (#53). */
		public ItemStack stack() {
			return TraincraftUtil.getItemFromUnlocalizedName("railcraft:" + itemName, meta);
		}
	}

}
