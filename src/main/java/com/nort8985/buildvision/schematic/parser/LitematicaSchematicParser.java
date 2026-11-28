package com.nort8985.buildvision.schematic.parser;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import com.nort8985.buildvision.schematic.Nbt;
import com.nort8985.buildvision.schematic.PaletteResolver;
import com.nort8985.buildvision.schematic.Schematic;
import com.nort8985.buildvision.schematic.SchematicParser;
import com.nort8985.buildvision.schematic.SchematicLoadException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Litematica {@code .litematic} files.
 *
 * <p>A litematica file holds one or more rectangular regions. Every region has its own palette and a
 * bit packed {@code BlockStates} long array where each entry uses {@code max(2, ceil(log2(paletteSize)))} bits.
 * The regions are merged into a single schematic, which keeps the rest of the mod (one placement, one progress
 * tracker) simple.
 */
public final class LitematicaSchematicParser implements SchematicParser {
	@Override
	public String id() {
		return "litematica";
	}

	@Override
	public String displayName() {
		return "Litematica";
	}

	@Override
	public List<String> extensions() {
		return List.of(".litematic");
	}

	@Override
	public boolean matches(String fileName, CompoundTag root) {
		if (fileName.toLowerCase(Locale.ROOT).endsWith(".litematic")) {
			return true;
		}
		return root.contains("Regions") && (root.contains("Version") || root.contains("MinecraftDataVersion"));
	}

	@Override
	public Schematic parse(Path file, CompoundTag root) throws SchematicLoadException {
		CompoundTag regions = Nbt.getCompound(root, "Regions");
		if (regions.isEmpty()) {
			throw new SchematicLoadException("Litematica file contains no regions");
		}

		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;

		for (String name : regions.keySet()) {
			CompoundTag region = regions.getCompoundOrEmpty(name);
			int[] position = readPosition(region);
			int[] size = readSize(region);
			minX = Math.min(minX, Math.min(position[0], position[0] + size[0]));
			minY = Math.min(minY, Math.min(position[1], position[1] + size[1]));
			minZ = Math.min(minZ, Math.min(position[2], position[2] + size[2]));
			maxX = Math.max(maxX, Math.max(position[0], position[0] + size[0]));
			maxY = Math.max(maxY, Math.max(position[1], position[1] + size[1]));
			maxZ = Math.max(maxZ, Math.max(position[2], position[2] + size[2]));
		}

		int totalX = maxX - minX;
		int totalY = maxY - minY;
		int totalZ = maxZ - minZ;
		if (totalX <= 0 || totalY <= 0 || totalZ <= 0) {
			throw new SchematicLoadException("Litematica file has an empty bounding box");
		}

		try {
			Schematic.Builder builder = Schematic.builder(SpongeSchematicParser.stripExtension(file), file.toString(),
					displayName(), totalX, totalY, totalZ);
			builder.fileSize(SpongeSchematicParser.fileSize(file));

			for (String name : regions.keySet()) {
				CompoundTag region = regions.getCompoundOrEmpty(name);
				int[] position = readPosition(region);
				int[] size = readSize(region);
				// negative sizes grow towards the negative axis
				int startX = size[0] >= 0 ? position[0] : position[0] + size[0] + 1;
				int startY = size[1] >= 0 ? position[1] : position[1] + size[1] + 1;
				int startZ = size[2] >= 0 ? position[2] : position[2] + size[2] + 1;
				int sizeX = Math.abs(size[0]);
				int sizeY = Math.abs(size[1]);
				int sizeZ = Math.abs(size[2]);
				int[] palette = buildPalette(builder, Nbt.getList(region, "BlockStatePalette"));
				long[] states = Nbt.getLongArray(region, "BlockStates");
				if (states == null || states.length == 0) {
					continue;
				}
				unpackRegion(builder, palette, states, sizeX, sizeY, sizeZ,
						startX - minX, startY - minY, startZ - minZ);
			}
			return builder.build();
		} catch (IllegalArgumentException exception) {
			throw new SchematicLoadException("Corrupt litematica file: " + exception.getMessage(), exception);
		}
	}

	private static int[] readPosition(CompoundTag region) {
		CompoundTag position = Nbt.getCompound(region, "Position");
		return new int[]{
				Nbt.getInt(position, "x", 0),
				Nbt.getInt(position, "y", 0),
				Nbt.getInt(position, "z", 0)
		};
	}

	private static int[] readSize(CompoundTag region) {
		CompoundTag size = Nbt.getCompound(region, "Size");
		return new int[]{
				Nbt.getInt(size, "x", 0),
				Nbt.getInt(size, "y", 0),
				Nbt.getInt(size, "z", 0)
		};
	}

	private static int[] buildPalette(Schematic.Builder builder, ListTag paletteTag) {
		int[] lookup = new int[paletteTag.size()];
		for (int i = 0; i < paletteTag.size(); i++) {
			CompoundTag entry = paletteTag.getCompoundOrEmpty(i);
			String name = Nbt.getString(entry, "Name", "");
			String raw = SpongeSchematicParser.withProperties(name, Nbt.getCompound(entry, "Properties"));
			BlockState state = PaletteResolver.resolve(raw);
			lookup[i] = builder.addPaletteEntry(state, raw);
		}
		return lookup;
	}

	private static void unpackRegion(Schematic.Builder builder, int[] palette, long[] states, int sizeX, int sizeY, int sizeZ,
			int offsetX, int offsetY, int offsetZ) {
		int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.length - 1)));
		int perLong = 64 / bits;
		long mask = (1L << bits) - 1L;
		int volume = sizeX * sizeY * sizeZ;
		int plane = sizeX * sizeZ;

		for (int index = 0; index < volume; index++) {
			long container = states[index / perLong];
			int shift = (index % perLong) * bits;
			int paletteIndex = (int) ((container >>> shift) & mask);
			int local = paletteIndex >= 0 && paletteIndex < palette.length ? palette[paletteIndex] : -1;
			int y = index / plane;
			int rest = index - y * plane;
			int z = rest / sizeX;
			int x = rest - z * sizeX;
			builder.setBlock(offsetX + x, offsetY + y, offsetZ + z, local);
		}
	}
}
