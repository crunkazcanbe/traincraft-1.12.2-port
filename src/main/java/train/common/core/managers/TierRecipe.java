/*******************************************************************************
 * Copyright (c) 2012 Mrbrutal. All rights reserved.
 * 
 * @name TrainCraft
 * @author Mrbrutal
 ******************************************************************************/

package train.common.core.managers;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import train.common.api.crafting.ITierRecipe;

import java.util.Arrays;
import java.util.List;

public class TierRecipe implements ITierRecipe {

	private final int tier;
	private final ItemStack output;
	private final int outputSize;

	private final ItemStack[] stacks;

	public TierRecipe(int tier, ItemStack planks, ItemStack wheels,
			ItemStack frame, ItemStack coupler, ItemStack chimney,
			ItemStack cab, ItemStack boiler, ItemStack firebox,
			ItemStack additional, ItemStack dye, ItemStack output,
			int outputSize) {
		this.tier = tier;
		this.output = output;
		this.outputSize = outputSize;

		stacks = new ItemStack[] {
			planks,
			wheels,
			frame,
			coupler,
			chimney,
			cab,
			boiler,
			firebox,
			additional,
			dye,
		};
	}

	@Override
	public int getTier() {
		return tier;
	}

	@Override
	public ItemStack getOutput() {
		return output;
	}

	@Override
	public List<ItemStack> getInput() {
		return Arrays.asList(stacks);
	}

	public ItemStack hasComponents(ItemStack... items) {
		for (int i = 0; i < stacks.length; i++) {
			if(!areItemsIdentical(items[i], stacks[i])) {
				return null;
			}
			if(!areSizesIdentical(items[i], stacks[i])) {
				return null;
			}
		}
		// a copy: the table puts this stack in its output slot and the player takes that very object (shift-click
		// shrinks it to 0) - handing out the recipe's own stack made that recipe output "nothing" until a restart
		return output.copy();
	}

	/** 1.12: an empty slot can be null or ItemStack.EMPTY (or a stack shrunk to 0) - all mean "nothing". */
	private static boolean none(ItemStack s) {
		return s == null || s.isEmpty();
	}

	public static boolean areItemsIdentical(ItemStack inSlot, ItemStack inRecipe) {
		if (none(inRecipe) || none(inSlot)) {
			return none(inRecipe) && none(inSlot);
		} else {
			if (Item.getIdFromItem(inSlot.getItem()) != Item.getIdFromItem(inRecipe.getItem())) {
				return false;
			}
			if (inRecipe.getItemDamage() == OreDictionary.WILDCARD_VALUE) {
				return true;
			}
			return inSlot.getItemDamage() == inRecipe.getItemDamage();
		}
	}

	public static boolean areSizesIdentical(ItemStack inSlot, ItemStack inRecipe) {
		if (none(inRecipe) || none(inSlot)) {
			return none(inRecipe) && none(inSlot);
		}
		return inSlot.getCount() >= inRecipe.getCount();
	}

	@Override
	public int toDecrease(int slot) {
		if (slot < stacks.length && !none(stacks[slot])) {
			return stacks[slot].getCount();
		}
		return 0;
	}
}
