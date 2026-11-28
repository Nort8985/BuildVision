package com.nort8985.buildvision.schematic;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Immutable, format independent representation of a loaded schematic.
 *
 * <p>Blocks are stored palette based: every distinct {@link BlockState} is stored once in {@link #palette()}
 * and the block grid only stores 16 bit palette indices. A schematic of 1x1x1 million blocks therefore needs
 * about 2 MB for the grid instead of tens of megabytes of object references.
 *
 * <p>Palette index {@link #UNKNOWN_INDEX} marks a block whose palette entry could not be resolved
 * (a removed/unknown block id). Such blocks are reported as {@link BlockStatus#UNKNOWN} and are never rendered.
 */
public final class Schematic {
	public static final short UNKNOWN_INDEX = -1;
	/** Hard cap on the block count so a malicious or broken file can never exhaust the heap. */
	public static final int MAX_VOLUME = 33_554_432;

	private final String name;
	private final String sourcePath;
	private final String formatName;
	private final int sizeX;
	private final int sizeY;
	private final int sizeZ;
	private final BlockState[] palette;
	private final String[] paletteNames;
	private final boolean[] paletteAir;
	private final short[] blocks;
	private final int[] paletteCounts;
	private final int nonAirCount;
	private final long fileSize;
	private final long loadedAt;

	private Schematic(Builder builder) {
		this.name = builder.name;
		this.sourcePath = builder.sourcePath;
		this.formatName = builder.formatName;
		this.sizeX = builder.sizeX;
		this.sizeY = builder.sizeY;
		this.sizeZ = builder.sizeZ;
		this.palette = builder.palette.toArray(new BlockState[0]);
		this.paletteNames = builder.paletteNames.toArray(new String[0]);
		this.blocks = builder.blocks;
		this.fileSize = builder.fileSize;
		this.loadedAt = System.currentTimeMillis();

		this.paletteAir = new boolean[this.palette.length];
		this.paletteCounts = new int[this.palette.length];
		for (int i = 0; i < this.palette.length; i++) {
			BlockState state = this.palette[i];
			this.paletteAir[i] = state == null || state.isAir();
		}
		for (short index : this.blocks) {
			if (index >= 0 && index < this.paletteCounts.length && !this.paletteAir[index]) {
				this.paletteCounts[index]++;
			}
		}
		this.nonAirCount = countNonAir(this.blocks, this.paletteAir);
	}

	private static int countNonAir(short[] blocks, boolean[] paletteAir) {
		int count = 0;
		for (short index : blocks) {
			if (index >= 0 && index < paletteAir.length && !paletteAir[index]) {
				count++;
			}
		}
		return count;
	}

	public String name() {
		return this.name;
	}

	public String sourcePath() {
		return this.sourcePath;
	}

	public String formatName() {
		return this.formatName;
	}

	public int sizeX() {
		return this.sizeX;
	}

	public int sizeY() {
		return this.sizeY;
	}

	public int sizeZ() {
		return this.sizeZ;
	}

	public long fileSize() {
		return this.fileSize;
	}

	public long loadedAt() {
		return this.loadedAt;
	}

	/** Number of palette entries, including air and unresolved entries. */
	public int paletteSize() {
		return this.palette.length;
	}

	public BlockState paletteState(int index) {
		return index >= 0 && index < this.palette.length ? this.palette[index] : null;
	}

	public String paletteName(int index) {
		return index >= 0 && index < this.paletteNames.length ? this.paletteNames[index] : "?";
	}

	/** Number of blocks that are not air and not unresolved. */
	public int blockCount() {
		return this.nonAirCount;
	}

	/** Total number of cells, including air. */
	public int volume() {
		return this.sizeX * this.sizeY * this.sizeZ;
	}

	public int index(int x, int y, int z) {
		return index(x, y, z, this.sizeX, this.sizeZ);
	}

	public static int index(int x, int y, int z, int sizeX, int sizeZ) {
		return (y * sizeZ + z) * sizeX + x;
	}

	public boolean isInside(int x, int y, int z) {
		return x >= 0 && y >= 0 && z >= 0 && x < this.sizeX && y < this.sizeY && z < this.sizeZ;
	}

	/** Palette index at the given local position, possibly {@link #UNKNOWN_INDEX}. */
	public short paletteIndex(int x, int y, int z) {
		if (!isInside(x, y, z)) {
			return UNKNOWN_INDEX;
		}
		return this.blocks[index(x, y, z, this.sizeX, this.sizeZ)];
	}

	/** Block state at the given local position, {@code null} when unknown/air is not distinguishable. */
	public BlockState state(int x, int y, int z) {
		short index = paletteIndex(x, y, z);
		return index < 0 ? null : this.palette[index];
	}

	public boolean isAir(int x, int y, int z) {
		short index = paletteIndex(x, y, z);
		if (index < 0) {
			return true;
		}
		return this.paletteAir[index];
	}

	public boolean isAirPalette(int index) {
		return index < 0 || index >= this.paletteAir.length || this.paletteAir[index];
	}

	public int paletteCount(int index) {
		return index >= 0 && index < this.paletteCounts.length ? this.paletteCounts[index] : 0;
	}

	/** Aggregated block type counts (ignoring block states), ordered by count descending. */
	public Map<Block, Integer> blockTypeCounts() {
		Map<Block, Integer> counts = new HashMap<>();
		for (int i = 0; i < this.palette.length; i++) {
			if (this.paletteCounts[i] == 0 || this.palette[i] == null) {
				continue;
			}
			counts.merge(this.palette[i].getBlock(), this.paletteCounts[i], Integer::sum);
		}
		return counts;
	}

	/** Map of every block state that occurs in the schematic to its block count, ordered by count descending. */
	public Map<BlockState, Integer> stateCounts() {
		Map<BlockState, Integer> counts = new LinkedHashMap<>();
		Integer[] order = new Integer[this.palette.length];
		for (int i = 0; i < order.length; i++) {
			order[i] = i;
		}
		Arrays.sort(order, (a, b) -> Integer.compare(this.paletteCounts[b], this.paletteCounts[a]));
		for (int i : order) {
			if (this.paletteCounts[i] > 0 && this.palette[i] != null) {
				counts.put(this.palette[i], this.paletteCounts[i]);
			}
		}
		return Collections.unmodifiableMap(counts);
	}

	/** Raw palette index array. Must not be modified. */
	public short[] rawBlocks() {
		return this.blocks;
	}

	public static Builder builder(String name, String sourcePath, String formatName, int sizeX, int sizeY, int sizeZ) {
		return new Builder(name, sourcePath, formatName, sizeX, sizeY, sizeZ);
	}

	/** Accumulates blocks and assigns palette indices. */
	public static final class Builder {
		private final String name;
		private final String sourcePath;
		private final String formatName;
		private final int sizeX;
		private final int sizeY;
		private final int sizeZ;
		private final short[] blocks;
		private final Map<BlockState, Integer> paletteIndex = new HashMap<>();
		private final java.util.List<BlockState> palette = new java.util.ArrayList<>();
		private final java.util.List<String> paletteNames = new java.util.ArrayList<>();
		private long fileSize;
		private int unresolvedCount;

		private Builder(String name, String sourcePath, String formatName, int sizeX, int sizeY, int sizeZ) {
			if (sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) {
				throw new IllegalArgumentException("Invalid schematic dimensions: " + sizeX + "x" + sizeY + "x" + sizeZ);
			}
			long volume = (long) sizeX * sizeY * sizeZ;
			if (volume > MAX_VOLUME) {
				throw new IllegalArgumentException("Schematic is too large: " + volume + " blocks (max " + MAX_VOLUME + ")");
			}
			this.name = name;
			this.sourcePath = sourcePath;
			this.formatName = formatName;
			this.sizeX = sizeX;
			this.sizeY = sizeY;
			this.sizeZ = sizeZ;
			this.blocks = new short[(int) volume];
			// index 0 is always air, so an unfilled grid defaults to "nothing to build here"
			index(Blocks.AIR.defaultBlockState(), "minecraft:air");
		}

		public Builder fileSize(long fileSize) {
			this.fileSize = fileSize;
			return this;
		}

		private int index(BlockState state, String rawName) {
			Integer existing = this.paletteIndex.get(state);
			if (existing != null) {
				return existing;
			}
			if (this.palette.size() >= Short.MAX_VALUE) {
				throw new IllegalArgumentException("Schematic palette is too large (" + this.palette.size() + " entries)");
			}
			int index = this.palette.size();
			this.palette.add(state);
			this.paletteNames.add(rawName);
			this.paletteIndex.put(state, index);
			return index;
		}

		/** Adds a palette entry (may be {@code null} for an unresolvable block) and returns its index. */
		public int addPaletteEntry(BlockState state, String rawName) {
			if (state == null) {
				// unresolved entries are never deduplicated, they are rare and must keep their own raw name
				int index = this.palette.size();
				this.palette.add(null);
				this.paletteNames.add(rawName);
				this.unresolvedCount++;
				return index;
			}
			return index(state, rawName);
		}

		public void setBlock(int x, int y, int z, int paletteIndex) {
			if (x < 0 || y < 0 || z < 0 || x >= this.sizeX || y >= this.sizeY || z >= this.sizeZ) {
				return;
			}
			this.blocks[Schematic.index(x, y, z, this.sizeX, this.sizeZ)] = (short) paletteIndex;
		}

		public void setBlock(int x, int y, int z, BlockState state) {
			setBlock(x, y, z, addPaletteEntry(state, state == null ? "unknown" : state.toString()));
		}

		/** Fills the whole grid with one palette index (used for bulk formats). */
		public void fill(int paletteIndex) {
			Arrays.fill(this.blocks, (short) paletteIndex);
		}

		/** Direct access to the grid, used by bit packed formats. Callers must stay inside the bounds. */
		public void setRaw(int index, short paletteIndex) {
			this.blocks[index] = paletteIndex;
		}

		public int unresolvedCount() {
			return this.unresolvedCount;
		}

		public int paletteSize() {
			return this.palette.size();
		}

		public int sizeX() {
			return this.sizeX;
		}

		public int sizeY() {
			return this.sizeY;
		}

		public int sizeZ() {
			return this.sizeZ;
		}

		public Schematic build() {
			return new Schematic(this);
		}
	}
}
