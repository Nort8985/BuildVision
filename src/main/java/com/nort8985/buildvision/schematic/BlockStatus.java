package com.nort8985.buildvision.schematic;

/**
 * Result of comparing one schematic block against the block that currently occupies its world position.
 */
public enum BlockStatus {
	/** The correct block with the correct state is present. */
	CORRECT(0),
	/** A different block type is present. */
	WRONG_BLOCK(1),
	/** The same block type, but the block state (facing, half, ...) differs. */
	WRONG_STATE(2),
	/** Nothing (or air) is present, the block still has to be placed. */
	MISSING(3),
	/** The chunk is not loaded, the block could not be resolved, or it was not scanned yet. */
	UNKNOWN(4);

	public static final BlockStatus[] VALUES = values();

	private final int id;

	BlockStatus(int id) {
		this.id = id;
	}

	public int id() {
		return this.id;
	}

	public static BlockStatus byId(int id) {
		return id >= 0 && id < VALUES.length ? VALUES[id] : UNKNOWN;
	}

	/** True when the block still has to be changed by the player. */
	public boolean needsWork() {
		return this == MISSING || this == WRONG_BLOCK || this == WRONG_STATE;
	}
}
