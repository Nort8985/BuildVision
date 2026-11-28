package com.nort8985.buildvision.helper;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One row of the material list: a block state, how many are still needed and how many the player carries.
 */
public record MaterialEntry(BlockState state, ItemStack stack, int needed, int have) {
	public int missing() {
		return Math.max(0, this.needed - this.have);
	}

	public Component displayName() {
		return this.stack.isEmpty() ? this.state.getBlock().getName() : this.stack.getHoverName();
	}
}
