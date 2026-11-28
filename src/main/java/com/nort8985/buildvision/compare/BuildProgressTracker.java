package com.nort8985.buildvision.compare;

import java.util.HashMap;
import java.util.Map;

import com.nort8985.buildvision.placement.MirrorAxis;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.placement.TransformMath;
import com.nort8985.buildvision.schematic.BlockStatus;
import com.nort8985.buildvision.schematic.Schematic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Keeps a per block status cache for the active placement and refreshes it incrementally.
 *
 * <p>Design notes (performance):
 * <ul>
 *     <li>All world access happens on the client thread, inside {@link #tick(Level, int)}. The render thread and
 *     the tick thread are the same thread, so no locking is needed and no world object is ever touched from the
 *     IO worker.</li>
 *     <li>Only a configurable number of blocks is compared per tick, so a 5 million block schematic does not
 *     cause a frame spike. The scan walks the schematic cyclically and re-checks blocks continuously, which keeps
 *     the statistics correct while the player builds.</li>
 *     <li>Statuses are stored as primitive bytes, one per schematic cell.</li>
 * </ul>
 */
public final class BuildProgressTracker {
	private final BlockPos.MutableBlockPos cursorPos = new BlockPos.MutableBlockPos();

	private SchematicPlacement placement;
	private byte[] statuses;
	private int[] statusCounts = new int[BlockStatus.VALUES.length];
	private int totalBlocks;
	private int scannedBlocks;
	private int scanCursor;
	private int cellsPerTick = 8192;

	/** Aggregated "still missing" block states, kept in sync with the status cache. */
	private final Map<BlockState, Integer> missingStates = new HashMap<>();

	private ProgressStats stats = ProgressStats.EMPTY;
	private boolean statsDirty = true;

	/** Must be called whenever the placement object or its rotation/mirror changes. */
	public void bind(SchematicPlacement placement) {
		if (this.placement == placement && this.statuses != null && this.statuses.length == placement.schematic().volume()) {
			invalidate();
			return;
		}
		this.placement = placement;
		if (placement == null) {
			this.statuses = null;
			this.totalBlocks = 0;
			this.stats = ProgressStats.EMPTY;
			this.missingStates.clear();
			return;
		}
		Schematic schematic = placement.schematic();
		this.statuses = new byte[schematic.volume()];
		java.util.Arrays.fill(this.statuses, (byte) BlockStatus.UNKNOWN.ordinal());
		this.totalBlocks = schematic.blockCount();
		this.scanCursor = 0;
		this.scannedBlocks = 0;
		resetCounts();
		this.statsDirty = true;
	}

	/** Marks every cached status as unknown, e.g. after moving or rotating the schematic. */
	public void invalidate() {
		if (this.statuses != null) {
			java.util.Arrays.fill(this.statuses, (byte) BlockStatus.UNKNOWN.ordinal());
		}
		this.scanCursor = 0;
		this.scannedBlocks = 0;
		resetCounts();
		this.statsDirty = true;
	}

	private void resetCounts() {
		this.statusCounts = new int[BlockStatus.VALUES.length];
		this.missingStates.clear();
		this.statsDirty = true;
	}

	public void setScanBudget(int cellsPerTick) {
		this.cellsPerTick = Math.max(256, cellsPerTick);
	}

	public SchematicPlacement placement() {
		return this.placement;
	}

	public boolean isActive() {
		return this.placement != null && this.statuses != null;
	}

	/** Current status of a local schematic position. */
	public BlockStatus statusAt(int localX, int localY, int localZ) {
		if (this.placement == null || this.statuses == null) {
			return BlockStatus.UNKNOWN;
		}
		Schematic schematic = this.placement.schematic();
		if (localX < 0 || localY < 0 || localZ < 0 || localX >= schematic.sizeX() || localY >= schematic.sizeY()
				|| localZ >= schematic.sizeZ()) {
			return BlockStatus.UNKNOWN;
		}
		int index = Schematic.index(localX, localY, localZ, schematic.sizeX(), schematic.sizeZ());
		return BlockStatus.byId(this.statuses[index]);
	}

	/** Status for a flat local index; used by the renderer to avoid recomputing coordinates. */
	public BlockStatus statusAtIndex(int index) {
		if (this.statuses == null || index < 0 || index >= this.statuses.length) {
			return BlockStatus.UNKNOWN;
		}
		return BlockStatus.byId(this.statuses[index]);
	}

	/** Scans up to {@code cellsPerTick} cells. Called once per client tick. */
	public void tick(Level level, BlockPos playerPos) {
		if (this.placement == null || this.statuses == null || level == null) {
			return;
		}
		Schematic schematic = this.placement.schematic();
		BlockState[] palette = this.placement.transformedPalette();
		int sizeX = schematic.sizeX();
		int sizeY = schematic.sizeY();
		int sizeZ = schematic.sizeZ();
		int volume = this.statuses.length;
		int budget = Math.min(this.cellsPerTick, volume);
		int originX = this.placement.minX();
		int originY = this.placement.minY();
		int originZ = this.placement.minZ();
		int rotation = this.placement.rotation();
		MirrorAxis mirror = this.placement.mirrorOrDefault();
		int plane = sizeX * sizeZ;

		for (int step = 0; step < budget; step++) {
			int index = this.scanCursor;
			this.scanCursor = index + 1 >= volume ? 0 : index + 1;

			short paletteIndex = schematic.rawBlocks()[index];
			if (paletteIndex < 0 || schematic.isAirPalette(paletteIndex)) {
				// air is "nothing to build here" and keeps its UNKNOWN placeholder; stats exclude it
				continue;
			}

			int y = index / plane;
			int rest = index - y * plane;
			int z = rest / sizeX;
			int x = rest - z * sizeX;

			BlockState wanted = palette[paletteIndex];
			BlockStatus previous = BlockStatus.byId(this.statuses[index]);
			BlockStatus current;

			if (wanted == null) {
				current = BlockStatus.UNKNOWN;
			} else {
				int mx = TransformMath.mirrorX(mirror, x, sizeX);
				int mz = TransformMath.mirrorZ(mirror, z, sizeZ);
				int rx = TransformMath.rotateX(rotation, mx, mz, sizeX, sizeZ);
				int rz = TransformMath.rotateZ(rotation, mx, mz, sizeX, sizeZ);
				int wx = originX + rx;
				int wy = originY + y;
				int wz = originZ + rz;
				if (!level.hasChunkAt(this.cursorPos.set(wx, wy, wz))) {
					current = BlockStatus.UNKNOWN;
				} else {
					current = BlockComparator.compare(wanted, level.getBlockState(this.cursorPos), true);
				}
			}

			if (current != previous) {
				this.statuses[index] = (byte) current.ordinal();
				this.statusCounts[previous.ordinal()]--;
				this.statusCounts[current.ordinal()]++;
				if (previous == BlockStatus.UNKNOWN && current != BlockStatus.UNKNOWN) {
					this.scannedBlocks++;
				}
				updateMissingStates(previous, current, paletteIndex, schematic);
				this.statsDirty = true;
			}
		}
	}

	private void updateMissingStates(BlockStatus previous, BlockStatus current, short paletteIndex, Schematic schematic) {
		BlockState state = schematic.paletteState(paletteIndex);
		if (state == null) {
			return;
		}
		if (previous == BlockStatus.MISSING) {
			decrement(state);
		}
		if (current == BlockStatus.MISSING) {
			increment(state);
		}
	}

	private void increment(BlockState state) {
		this.missingStates.merge(state, 1, Integer::sum);
	}

	private void decrement(BlockState state) {
		Integer value = this.missingStates.get(state);
		if (value == null) {
			return;
		}
		if (value <= 1) {
			this.missingStates.remove(state);
		} else {
			this.missingStates.put(state, value - 1);
		}
	}

	/** Aggregated list of block states that still have to be placed. */
	public Map<BlockState, Integer> missingStates() {
		return this.missingStates;
	}

	public ProgressStats stats() {
		if (this.statsDirty) {
			int correct = this.statusCounts[BlockStatus.CORRECT.ordinal()];
			int wrongBlock = this.statusCounts[BlockStatus.WRONG_BLOCK.ordinal()];
			int wrongState = this.statusCounts[BlockStatus.WRONG_STATE.ordinal()];
			int missing = this.statusCounts[BlockStatus.MISSING.ordinal()];
			// air cells keep their UNKNOWN placeholder, so they have to be removed from the unknown count
			int unknown = Math.max(0, this.statusCounts[BlockStatus.UNKNOWN.ordinal()] - airCount());
			int total = this.totalBlocks;
			this.stats = new ProgressStats(total, correct, wrongBlock, wrongState, missing, unknown,
					this.scannedBlocks, unknown == 0 && missing == 0 && wrongBlock == 0 && wrongState == 0);
			this.statsDirty = false;
		}
		return this.stats;
	}

	private int airCount() {
		Schematic schematic = this.placement == null ? null : this.placement.schematic();
		if (schematic == null) {
			return 0;
		}
		return schematic.volume() - schematic.blockCount();
	}
}
