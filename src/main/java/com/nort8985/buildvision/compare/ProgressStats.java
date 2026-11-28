package com.nort8985.buildvision.compare;

import com.nort8985.buildvision.schematic.BlockStatus;

/**
 * Immutable snapshot of the build progress, handed to the overlay and the GUI.
 */
public record ProgressStats(int total, int correct, int wrongBlock, int wrongState, int missing, int unknown, int scanned,
		boolean complete) {
	public static final ProgressStats EMPTY = new ProgressStats(0, 0, 0, 0, 0, 0, 0, true);

	public int placed() {
		return this.correct;
	}

	public int wrong() {
		return this.wrongBlock + this.wrongState;
	}

	public int remaining() {
		return this.missing + wrong();
	}

	/** Completion in percent, 0..100. */
	public float percent() {
		return this.total <= 0 ? 100.0F : (100.0F * this.correct / this.total);
	}

	public int count(BlockStatus status) {
		return switch (status) {
			case CORRECT -> this.correct;
			case WRONG_BLOCK -> this.wrongBlock;
			case WRONG_STATE -> this.wrongState;
			case MISSING -> this.missing;
			case UNKNOWN -> this.unknown;
		};
	}
}
