package com.nort8985.buildvision.render;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import com.nort8985.buildvision.schematic.BlockStatus;
import net.minecraft.world.level.block.Block;

/**
 * Client side visibility filter for ghost blocks: hide whole status groups (for example "already placed") or
 * single block types when only one material should be visible.
 */
public final class RenderFilter {
	private final Set<BlockStatus> hiddenStatuses = EnumSet.noneOf(BlockStatus.class);
	private final Set<Block> hiddenBlocks = new HashSet<>();

	public boolean isStatusVisible(BlockStatus status) {
		return !this.hiddenStatuses.contains(status);
	}

	public void setStatusVisible(BlockStatus status, boolean visible) {
		if (visible) {
			this.hiddenStatuses.remove(status);
		} else {
			this.hiddenStatuses.add(status);
		}
	}

	public boolean toggleStatus(BlockStatus status) {
		boolean visible = !isStatusVisible(status);
		setStatusVisible(status, visible);
		return visible;
	}

	public boolean isBlockVisible(Block block) {
		return block == null || !this.hiddenBlocks.contains(block);
	}

	public void toggleBlock(Block block) {
		if (block == null) {
			return;
		}
		if (!this.hiddenBlocks.remove(block)) {
			this.hiddenBlocks.add(block);
		}
	}

	public void clearBlocks() {
		this.hiddenBlocks.clear();
	}

	public Set<Block> hiddenBlocks() {
		return Collections.unmodifiableSet(this.hiddenBlocks);
	}

	public void reset() {
		this.hiddenStatuses.clear();
		this.hiddenBlocks.clear();
	}
}
