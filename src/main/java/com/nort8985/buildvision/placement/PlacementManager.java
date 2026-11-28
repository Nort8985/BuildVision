package com.nort8985.buildvision.placement;

import java.util.ArrayList;
import java.util.List;

import com.nort8985.buildvision.compare.BuildProgressTracker;
import com.nort8985.buildvision.render.BlockIndex;
import com.nort8985.buildvision.schematic.Schematic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Owns the active {@link SchematicPlacement} and every operation that changes it (move, rotate, mirror, snap,
 * re-anchor, reset). All mutations funnel through this class so the progress cache, the spatial index and the GUI
 * always stay in sync.
 */
public final class PlacementManager {
	private final BuildProgressTracker tracker;
	private final List<Runnable> listeners = new ArrayList<>();

	private SchematicPlacement placement;
	private BlockIndex blockIndex;

	public PlacementManager(BuildProgressTracker tracker) {
		this.tracker = tracker;
	}

	public SchematicPlacement placement() {
		return this.placement;
	}

	/** Spatial index of the active schematic; rebuilt when the placement is rebound. */
	public BlockIndex blockIndex() {
		if (this.blockIndex == null && this.placement != null) {
			this.blockIndex = BlockIndex.build(this.placement.schematic());
		}
		return this.blockIndex;
	}

	public void addChangeListener(Runnable listener) {
		this.listeners.add(listener);
	}

	private void changed(boolean invalidateProgress) {
		if (invalidateProgress) {
			this.tracker.invalidate();
		}
		for (Runnable listener : this.listeners) {
			listener.run();
		}
	}

	/** Binds a schematic at the given world position, replacing the previous placement. */
	public void bind(Schematic schematic, BlockPos origin) {
		this.placement = new SchematicPlacement(schematic, origin);
		this.blockIndex = null;
		this.tracker.bind(this.placement);
		changed(false);
	}

	public void clear() {
		this.placement = null;
		this.blockIndex = null;
		this.tracker.bind(null);
		changed(false);
	}

	public boolean hasPlacement() {
		return this.placement != null;
	}

	public void setOrigin(BlockPos origin) {
		if (this.placement == null) {
			return;
		}
		this.placement.setOrigin(origin);
		changed(true);
	}

	public void moveBy(int dx, int dy, int dz) {
		if (this.placement == null) {
			return;
		}
		this.placement.moveBy(dx, dy, dz);
		changed(true);
	}

	public void move(Direction direction) {
		if (this.placement == null) {
			return;
		}
		this.placement.move(direction);
		changed(true);
	}

	public void rotate(boolean clockwise) {
		if (this.placement == null) {
			return;
		}
		this.placement.rotate(clockwise);
		changed(true);
	}

	/** Sets an absolute rotation (0..3 quarter turns), used when restoring a saved placement. */
	public void setRotation(int rotation) {
		if (this.placement == null) {
			return;
		}
		this.placement.setRotation(((rotation % 4) + 4) % 4);
		changed(true);
	}

	public void setMirror(MirrorAxis mirror) {
		if (this.placement == null) {
			return;
		}
		this.placement.setMirror(mirror);
		changed(true);
	}

	public void cycleMirror() {
		if (this.placement == null) {
			return;
		}
		this.placement.cycleMirror();
		changed(true);
	}

	/** Snaps the origin onto the configured grid. */
	public void snapToGrid(int gridSize) {
		if (this.placement == null || gridSize <= 1) {
			return;
		}
		BlockPos origin = this.placement.origin();
		BlockPos snapped = new BlockPos(
				Math.round((float) origin.getX() / gridSize) * gridSize,
				Math.round((float) origin.getY() / gridSize) * gridSize,
				Math.round((float) origin.getZ() / gridSize) * gridSize);
		setOrigin(snapped);
	}

	/** Re-anchors the schematic so its minimum corner sits on the player's feet. */
	public void anchorTo(BlockPos position) {
		setOrigin(position);
	}

	public void reset(BlockPos playerPos) {
		if (this.placement == null) {
			return;
		}
		this.placement.setRotation(0);
		this.placement.setMirror(MirrorAxis.NONE);
		this.placement.setOrigin(playerPos);
		changed(true);
	}
}
