package com.nort8985.buildvision.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.nort8985.buildvision.compare.BuildProgressTracker;
import com.nort8985.buildvision.placement.MirrorAxis;
import com.nort8985.buildvision.placement.PlacementManager;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.placement.TransformMath;
import com.nort8985.buildvision.render.BlockIndex;
import com.nort8985.buildvision.schematic.BlockStatus;
import com.nort8985.buildvision.schematic.Schematic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The "what should I place next" brain: finds the closest block that is missing or wrong, reports its distance and
 * aggregates the remaining materials (optionally compared against the player's inventory).
 */
public final class BuildHelper {
	private final PlacementManager placementManager;
	private final BuildProgressTracker tracker;
	private final BlockPos.MutableBlockPos localCursor = new BlockPos.MutableBlockPos();

	private List<MaterialEntry> cachedMaterials = List.of();
	private int ticks;

	private BlockPos targetPos;
	private BlockState targetState;
	private BlockStatus targetStatus = BlockStatus.UNKNOWN;
	private double targetDistance = -1.0D;
	private int refreshTimer;

	public BuildHelper(PlacementManager placementManager, BuildProgressTracker tracker) {
		this.placementManager = placementManager;
		this.tracker = tracker;
	}

	public BlockPos targetPos() {
		return this.targetPos;
	}

	public BlockState targetState() {
		return this.targetState;
	}

	public BlockStatus targetStatus() {
		return this.targetStatus;
	}

	public double targetDistance() {
		return this.targetDistance;
	}

	public boolean hasTarget() {
		return this.targetPos != null;
	}

	/** Re-scans for the closest block every {@code interval} ticks. */
	public void tick(Player player, int radius, int interval) {
		this.ticks++;
		if (this.ticks % 20 == 0) {
			this.cachedMaterials = computeMaterials(player);
		}
		if (this.refreshTimer > 0) {
			this.refreshTimer--;
			return;
		}
		this.refreshTimer = Math.max(2, interval);
		refresh(player, radius);
	}

	public void invalidate() {
		this.targetPos = null;
		this.targetState = null;
		this.targetStatus = BlockStatus.UNKNOWN;
		this.targetDistance = -1.0D;
		this.refreshTimer = 0;
	}

	private void refresh(Player player, int radius) {
		SchematicPlacement placement = this.placementManager.placement();
		BlockIndex index = this.placementManager.blockIndex();
		if (placement == null || index == null || player == null) {
			invalidate();
			return;
		}
		int playerX = (int) Math.floor(player.getX());
		int playerY = (int) Math.floor(player.getY());
		int playerZ = (int) Math.floor(player.getZ());
		if (!placement.worldToLocal(playerX, playerY, playerZ, this.localCursor)) {
			// the player is outside the build: search starting from the closest point of the schematic
			int clampedX = Math.max(placement.minX(), Math.min(placement.maxX(), playerX));
			int clampedY = Math.max(placement.minY(), Math.min(placement.maxY(), playerY));
			int clampedZ = Math.max(placement.minZ(), Math.min(placement.maxZ(), playerZ));
			if (!placement.worldToLocal(clampedX, clampedY, clampedZ, this.localCursor)) {
				invalidate();
				return;
			}
		}
		Schematic schematic = placement.schematic();
		int localX = this.localCursor.getX();
		int localY = this.localCursor.getY();
		int localZ = this.localCursor.getZ();

		double best = Double.MAX_VALUE;
		BlockPos bestPos = null;
		BlockState bestState = null;
		BlockStatus bestStatus = BlockStatus.UNKNOWN;

		int sectionMinX = BlockIndex.sectionOf(Math.max(0, localX - radius));
		int sectionMaxX = BlockIndex.sectionOf(Math.min(schematic.sizeX() - 1, localX + radius));
		int sectionMinY = BlockIndex.sectionOf(Math.max(0, localY - radius));
		int sectionMaxY = BlockIndex.sectionOf(Math.min(schematic.sizeY() - 1, localY + radius));
		int sectionMinZ = BlockIndex.sectionOf(Math.max(0, localZ - radius));
		int sectionMaxZ = BlockIndex.sectionOf(Math.min(schematic.sizeZ() - 1, localZ + radius));

		int sizeX = schematic.sizeX();
		int sizeZ = schematic.sizeZ();
		int plane = sizeX * sizeZ;
		short[] raw = schematic.rawBlocks();
		BlockState[] palette = placement.transformedPalette();
		double radiusSq = (double) radius * radius;
		double px = player.getX();
		double py = player.getY();
		double pz = player.getZ();

		for (int section = 0; section < index.sectionCount(); section++) {
			long key = index.sectionKey(section);
			int sx = sectionKeyX(key);
			int sy = sectionKeyY(key);
			int sz = sectionKeyZ(key);
			if (sx < sectionMinX || sx > sectionMaxX || sy < sectionMinY || sy > sectionMaxY || sz < sectionMinZ || sz > sectionMaxZ) {
				continue;
			}
			for (int i = index.sectionStart(section); i < index.sectionEnd(section); i++) {
				int cell = index.cell(i);
				BlockStatus status = this.tracker.statusAtIndex(cell);
				if (status != BlockStatus.MISSING && status != BlockStatus.WRONG_BLOCK && status != BlockStatus.WRONG_STATE) {
					continue;
				}
				short paletteIndex = raw[cell];
				if (paletteIndex < 0 || paletteIndex >= palette.length) {
					continue;
				}
				int y = cell / plane;
				int rest = cell - y * plane;
				int z = rest / sizeX;
				int x = rest - z * sizeX;

				MirrorAxis mirror = placement.mirrorOrDefault();
				int mx = TransformMath.mirrorX(mirror, x, sizeX);
				int mz = TransformMath.mirrorZ(mirror, z, sizeZ);
				int wx = placement.minX() + TransformMath.rotateX(placement.rotation(), mx, mz, sizeX, sizeZ);
				int wy = placement.minY() + y;
				int wz = placement.minZ() + TransformMath.rotateZ(placement.rotation(), mx, mz, sizeX, sizeZ);

				double dx = wx + 0.5D - px;
				double dy = wy + 0.5D - py;
				double dz = wz + 0.5D - pz;
				double distance = dx * dx + dy * dy + dz * dz;
				if (distance > radiusSq || distance >= best) {
					continue;
				}
				best = distance;
				bestPos = new BlockPos(wx, wy, wz);
				bestState = palette[paletteIndex];
				bestStatus = status;
			}
		}

		this.targetPos = bestPos;
		this.targetState = bestState;
		this.targetStatus = bestStatus;
		this.targetDistance = bestPos == null ? -1.0D : Math.sqrt(best);
	}

	private static int sectionKeyX(long key) {
		int value = (int) (key >> 42) & 0x1FFFFF;
		return (value & 0x100000) != 0 ? value - 0x200000 : value;
	}

	private static int sectionKeyY(long key) {
		int value = (int) (key >> 21) & 0x1FFFFF;
		return (value & 0x100000) != 0 ? value - 0x200000 : value;
	}

	private static int sectionKeyZ(long key) {
		int value = (int) key & 0x1FFFFF;
		return (value & 0x100000) != 0 ? value - 0x200000 : value;
	}

	/** Remaining materials, most needed first. Cached and refreshed once per second. */
	public List<MaterialEntry> materials(Player player, int limit) {
		if (limit <= 0 || this.cachedMaterials.size() <= limit) {
			return this.cachedMaterials;
		}
		return this.cachedMaterials.subList(0, limit);
	}

	public List<MaterialEntry> materials(Player player) {
		return materials(player, 0);
	}

	private List<MaterialEntry> computeMaterials(Player player) {
		List<MaterialEntry> entries = new ArrayList<>();
		if (this.placementManager.placement() == null) {
			return entries;
		}
		Inventory inventory = player == null ? null : player.getInventory();
		for (Map.Entry<BlockState, Integer> entry : this.tracker.missingStates().entrySet()) {
			BlockState state = entry.getKey();
			int needed = entry.getValue();
			if (needed <= 0) {
				continue;
			}
			ItemStack stack = state.getBlock().asItem().getDefaultInstance();
			int have = 0;
			if (inventory != null && !stack.isEmpty()) {
				have = inventory.countItem(stack.getItem());
			}
			entries.add(new MaterialEntry(state, stack, needed, have));
		}
		entries.sort((a, b) -> Integer.compare(b.missing(), a.missing()));
		return entries;
	}
}
