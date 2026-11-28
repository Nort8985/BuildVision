package com.nort8985.buildvision.schematic.parser;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import com.nort8985.buildvision.schematic.Nbt;
import com.nort8985.buildvision.schematic.PaletteResolver;
import com.nort8985.buildvision.schematic.Schematic;
import com.nort8985.buildvision.schematic.SchematicFormat;
import com.nort8985.buildvision.schematic.SchematicLoadException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sponge Schematic Format ({@code .schem}), versions 1 to 3.
 *
 * <p>v1/v2 store {@code Palette} + {@code BlockData} next to the dimensions, v2 also stores {@code BlockEntities}.
 * v3 moved the block data into a {@code Blocks} compound. The block data is a run of unsigned varints, ordered
 * {@code index = (y * Length + z) * Width + x}.
 */
public final class SpongeSchematicFormat implements SchematicFormat {
	private static final int FORMAT_VERSION_MAX = 3;

	@Override
	public String id() {
		return "sponge";
	}

	@Override
	public String displayName() {
		return "Sponge Schematic";
	}

	@Override
	public List<String> extensions() {
		return List.of(".schem");
	}

	@Override
	public boolean matches(String fileName, CompoundTag root) {
		if (fileName.toLowerCase(Locale.ROOT).endsWith(".schem")) {
			return true;
		}
		CompoundTag schematic = root.contains("Schematic") ? Nbt.getCompound(root, "Schematic") : root;
		return schematic.contains("Palette") || schematic.contains("BlockPalette")
				|| (schematic.contains("Blocks") && Nbt.getCompound(schematic, "Blocks").contains("Palette"));
	}

	@Override
	public Schematic parse(Path file, CompoundTag root) throws SchematicLoadException {
		CompoundTag schematic = root.contains("Schematic") ? Nbt.getCompound(root, "Schematic") : root;
		int version = Nbt.getInt(schematic, "Version", 1);
		if (version > FORMAT_VERSION_MAX) {
			throw new SchematicLoadException("Unsupported Sponge schematic version " + version);
		}
		int sizeX = Nbt.getDimension(schematic, "Width");
		int sizeY = Nbt.getDimension(schematic, "Height");
		int sizeZ = Nbt.getDimension(schematic, "Length");

		CompoundTag blocksTag = Nbt.getCompound(schematic, "Blocks");
		CompoundTag paletteTag = blocksTag.contains("Palette") ? Nbt.getCompound(blocksTag, "Palette") : Nbt.getCompound(schematic, "Palette");
		byte[] data = blocksTag.contains("Data") ? Nbt.getByteArray(blocksTag, "Data") : Nbt.getByteArray(schematic, "BlockData");

		try {
			Schematic.Builder builder = Schematic.builder(stripExtension(file), file.toString(), displayName(), sizeX, sizeY, sizeZ);
			builder.fileSize(fileSize(file));

			int[] paletteLookup;
			if (!paletteTag.isEmpty()) {
				paletteLookup = buildPaletteTable(builder, paletteTag);
			} else {
				ListTag blockPalette = Nbt.getList(schematic, "BlockPalette");
				if (blockPalette.isEmpty()) {
					throw new SchematicLoadException("Sponge schematic has no block palette");
				}
				paletteLookup = buildPaletteTableFromList(builder, blockPalette);
			}

			if (data == null || data.length == 0) {
				throw new SchematicLoadException("Sponge schematic has no block data");
			}
			decodeBlocks(builder, data, paletteLookup, sizeX, sizeY, sizeZ);
			return builder.build();
		} catch (IllegalArgumentException exception) {
			throw new SchematicLoadException("Corrupt Sponge schematic: " + exception.getMessage(), exception);
		}
	}

	private static int[] buildPaletteTable(Schematic.Builder builder, CompoundTag paletteTag) {
		int max = 0;
		for (String key : paletteTag.keySet()) {
			max = Math.max(max, paletteTag.getIntOr(key, 0));
		}
		int[] lookup = new int[max + 1];
		java.util.Arrays.fill(lookup, -1);
		for (String key : paletteTag.keySet()) {
			int paletteIndex = paletteTag.getIntOr(key, -1);
			if (paletteIndex < 0 || paletteIndex >= lookup.length) {
				continue;
			}
			BlockState state = PaletteResolver.resolve(key);
			lookup[paletteIndex] = builder.addPaletteEntry(state, key);
		}
		return lookup;
	}

	private static int[] buildPaletteTableFromList(Schematic.Builder builder, ListTag blockPalette) {
		int[] lookup = new int[blockPalette.size()];
		for (int i = 0; i < blockPalette.size(); i++) {
			CompoundTag entry = blockPalette.getCompoundOrEmpty(i);
			String name = Nbt.getString(entry, "Name", "");
			String raw = withProperties(name, Nbt.getCompound(entry, "Properties"));
			lookup[i] = builder.addPaletteEntry(PaletteResolver.resolve(raw), raw);
		}
		return lookup;
	}

	static String withProperties(String name, CompoundTag properties) {
		if (properties.isEmpty()) {
			return name;
		}
		StringBuilder builder = new StringBuilder(name).append('[');
		boolean first = true;
		for (String key : properties.keySet()) {
			if (!first) {
				builder.append(',');
			}
			builder.append(key).append('=').append(Nbt.getString(properties, key, ""));
			first = false;
		}
		return builder.append(']').toString();
	}

	private static void decodeBlocks(Schematic.Builder builder, byte[] data, int[] paletteLookup, int sizeX, int sizeY, int sizeZ)
			throws SchematicLoadException {
		VarIntReader reader = new VarIntReader(data);
		int volume = sizeX * sizeY * sizeZ;
		for (int index = 0; index < volume; index++) {
			if (!reader.hasNext()) {
				// truncated files are common in the wild; the missing tail simply stays air
				break;
			}
			int paletteIndex = reader.next();
			int local = paletteIndex >= 0 && paletteIndex < paletteLookup.length ? paletteLookup[paletteIndex] : -1;
			builder.setRaw(index, (short) local);
		}
	}

	static String stripExtension(Path file) {
		String name = file.getFileName().toString();
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}

	static long fileSize(Path file) {
		try {
			return java.nio.file.Files.size(file);
		} catch (Exception exception) {
			return 0L;
		}
	}
}
