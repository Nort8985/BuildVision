package com.nort8985.buildvision.render;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import com.nort8985.buildvision.schematic.Schematic;

/**
 * Spatial index over the non-air blocks of a schematic, grouped into 16x16x16 sections.
 *
 * <p>Rendering walks the index instead of the raw volume: a 500x500x500 schematic that only contains a small
 * castle costs as many iterations as it has blocks, and empty sections are rejected with a single distance test
 * before their contents are touched. The index only depends on schematic data, so it can be rebuilt whenever
 * the placement is rebound (a few hundred microseconds for a million blocks).
 */
public final class BlockIndex {
	private static final int SECTION = 16;

	private final int[] cells;
	private final long[] sectionKeys;
	private final int[] sectionOffsets;

	private BlockIndex(int[] cells, long[] sectionKeys, int[] sectionOffsets) {
		this.cells = cells;
		this.sectionKeys = sectionKeys;
		this.sectionOffsets = sectionOffsets;
	}

	public static BlockIndex build(Schematic schematic) {
		int sizeX = schematic.sizeX();
		int sizeY = schematic.sizeY();
		int sizeZ = schematic.sizeZ();
		int plane = sizeX * sizeZ;
		short[] blocks = schematic.rawBlocks();

		Map<Long, Integer> counts = new HashMap<>();
		int total = 0;
		for (int index = 0; index < blocks.length; index++) {
			short palette = blocks[index];
			if (palette < 0 || schematic.isAirPalette(palette)) {
				continue;
			}
			total++;
			int y = index / plane;
			int rest = index - y * plane;
			int z = rest / sizeX;
			int x = rest - z * sizeX;
			counts.merge(sectionKey(x / SECTION, y / SECTION, z / SECTION), 1, Integer::sum);
		}

		int[] cells = new int[total];
		long[] keys = new long[counts.size()];
		int keyIndex = 0;
		for (Long key : counts.keySet()) {
			keys[keyIndex++] = key;
		}
		Arrays.sort(keys);

		int[] offsets = new int[keys.length + 1];
		Map<Long, Integer> cursor = new HashMap<>(keys.length * 2);
		for (int i = 0; i < keys.length; i++) {
			offsets[i] = i == 0 ? 0 : offsets[i - 1] + counts.get(keys[i - 1]);
			cursor.put(keys[i], offsets[i]);
		}
		offsets[keys.length] = total;

		for (int index = 0; index < blocks.length; index++) {
			short palette = blocks[index];
			if (palette < 0 || schematic.isAirPalette(palette)) {
				continue;
			}
			int y = index / plane;
			int rest = index - y * plane;
			int z = rest / sizeX;
			int x = rest - z * sizeX;
			long key = sectionKey(x / SECTION, y / SECTION, z / SECTION);
			int slot = cursor.get(key);
			cells[slot] = index;
			cursor.put(key, slot + 1);
		}

		return new BlockIndex(cells, keys, offsets);
	}

	/** Packs section coordinates into a single long. */
	public static long sectionKey(int sx, int sy, int sz) {
		return ((long) (sx & 0x1FFFFF) << 42) | ((long) (sy & 0x1FFFFF) << 21) | (sz & 0x1FFFFF);
	}

	public int sectionCount() {
		return this.sectionKeys.length;
	}

	public long sectionKey(int index) {
		return this.sectionKeys[index];
	}

	public int sectionStart(int index) {
		return this.sectionOffsets[index];
	}

	public int sectionEnd(int index) {
		return this.sectionOffsets[index + 1];
	}

	public int cell(int index) {
		return this.cells[index];
	}

	public int blockCount() {
		return this.cells.length;
	}

	public static int sectionOf(int coordinate) {
		return coordinate >> 4;
	}

	/** Center of a section in local schematic coordinates, used for distance culling. */
	public static double sectionCenterX(long key) {
		int sx = (int) (key >> 42) & 0x1FFFFF;
		if ((sx & 0x100000) != 0) {
			sx -= 0x200000;
		}
		return (sx << 4) + SECTION * 0.5D;
	}

	public static double sectionCenterY(long key) {
		int sy = (int) (key >> 21) & 0x1FFFFF;
		if ((sy & 0x100000) != 0) {
			sy -= 0x200000;
		}
		return (sy << 4) + SECTION * 0.5D;
	}

	public static double sectionCenterZ(long key) {
		int sz = (int) key & 0x1FFFFF;
		if ((sz & 0x100000) != 0) {
			sz -= 0x200000;
		}
		return (sz << 4) + SECTION * 0.5D;
	}
}
