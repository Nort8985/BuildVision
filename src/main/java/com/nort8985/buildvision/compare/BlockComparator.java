package com.nort8985.buildvision.compare;

import com.nort8985.buildvision.schematic.BlockStatus;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Compares a wanted block state with the state that is currently in the world.
 *
 * <p>The comparison is state based, not NBT based: two chests with different contents still count as correct,
 * because a client cannot know the contents of a chest it has not opened.
 */
public final class BlockComparator {
	private BlockComparator() {
	}

	/**
	 * @param wanted   the state the schematic asks for, never {@code null}
	 * @param actual   the state in the world, {@code null} when the chunk is not loaded
	 * @param inLoadedChunk whether the world data for this position is trustworthy
	 */
	public static BlockStatus compare(BlockState wanted, BlockState actual, boolean inLoadedChunk) {
		if (wanted == null) {
			return BlockStatus.UNKNOWN;
		}
		if (!inLoadedChunk || actual == null) {
			return BlockStatus.UNKNOWN;
		}
		if (wanted.equals(actual)) {
			return BlockStatus.CORRECT;
		}
		if (wanted.getBlock() != actual.getBlock()) {
			return actual.isAir() ? BlockStatus.MISSING : BlockStatus.WRONG_BLOCK;
		}
		return BlockStatus.WRONG_STATE;
	}
}
