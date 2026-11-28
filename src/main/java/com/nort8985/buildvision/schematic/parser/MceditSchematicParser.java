package com.nort8985.buildvision.schematic.parser;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import com.nort8985.buildvision.schematic.LegacyBlockMapper;
import com.nort8985.buildvision.schematic.Nbt;
import com.nort8985.buildvision.schematic.PaletteResolver;
import com.nort8985.buildvision.schematic.Schematic;
import com.nort8985.buildvision.schematic.SchematicParser;
import com.nort8985.buildvision.schematic.SchematicLoadException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic MCEdit {@code .schematic} files.
 *
 * <p>Two dialects exist and both are supported:
 * <ul>
 *     <li>pre 1.13 numeric ids: {@code Blocks}, optional {@code Data} metadata and optional {@code AddBlocks}
 *     high nibbles, mapped through {@link LegacyBlockMapper};</li>
 *     <li>WorldEdit's palette dialect: a {@code Palette} compound plus varint encoded {@code BlockData}.</li>
 * </ul>
 */
public final class MceditSchematicParser implements SchematicParser {
	@Override
	public String id() {
		return "mcedit";
	}

	@Override
	public String displayName() {
		return "MCEdit Schematic";
	}

	@Override
	public List<String> extensions() {
		return List.of(".schematic");
	}

	@Override
	public boolean matches(String fileName, CompoundTag root) {
		if (fileName.toLowerCase(Locale.ROOT).endsWith(".schematic")) {
			return true;
		}
		return root.contains("Blocks") && root.contains("Width") && root.contains("Length");
	}

	@Override
	public Schematic parse(Path file, CompoundTag root) throws SchematicLoadException {
		CompoundTag schematic = root.contains("Schematic") ? Nbt.getCompound(root, "Schematic") : root;
		int sizeX = Nbt.getDimension(schematic, "Width");
		int sizeY = Nbt.getDimension(schematic, "Height");
		int sizeZ = Nbt.getDimension(schematic, "Length");

		try {
			Schematic.Builder builder = Schematic.builder(SpongeSchematicParser.stripExtension(file), file.toString(),
					displayName(), sizeX, sizeY, sizeZ);
			builder.fileSize(SpongeSchematicParser.fileSize(file));

			if (schematic.contains("Palette")) {
				parsePaletteDialect(builder, schematic, sizeX, sizeY, sizeZ);
			} else {
				parseLegacyDialect(builder, schematic, sizeX, sizeY, sizeZ);
			}
			return builder.build();
		} catch (IllegalArgumentException exception) {
			throw new SchematicLoadException("Corrupt .schematic file: " + exception.getMessage(), exception);
		}
	}

	private void parsePaletteDialect(Schematic.Builder builder, CompoundTag schematic, int sizeX, int sizeY, int sizeZ)
			throws SchematicLoadException {
		CompoundTag palette = Nbt.getCompound(schematic, "Palette");
		byte[] data = Nbt.getByteArray(schematic, "BlockData");
		if (data == null || data.length == 0) {
			throw new SchematicLoadException("Palette .schematic has no BlockData");
		}
		int max = 0;
		for (String key : palette.keySet()) {
			max = Math.max(max, palette.getIntOr(key, 0));
		}
		int[] lookup = new int[max + 1];
		java.util.Arrays.fill(lookup, -1);
		for (String key : palette.keySet()) {
			int index = palette.getIntOr(key, -1);
			if (index >= 0 && index < lookup.length) {
				BlockState state = PaletteResolver.resolve(key);
				lookup[index] = builder.addPaletteEntry(state, key);
			}
		}
		VarIntReader reader = new VarIntReader(data);
		int volume = sizeX * sizeY * sizeZ;
		for (int index = 0; index < volume && reader.hasNext(); index++) {
			int paletteIndex = reader.next();
			builder.setRaw(index, (short) (paletteIndex >= 0 && paletteIndex < lookup.length ? lookup[paletteIndex] : -1));
		}
	}

	private void parseLegacyDialect(Schematic.Builder builder, CompoundTag schematic, int sizeX, int sizeY, int sizeZ)
			throws SchematicLoadException {
		byte[] blocks = Nbt.getByteArray(schematic, "Blocks");
		if (blocks == null || blocks.length == 0) {
			throw new SchematicLoadException("Legacy .schematic has no Blocks array");
		}
		byte[] data = Nbt.getByteArray(schematic, "Data");
		byte[] addBlocks = Nbt.getByteArray(schematic, "AddBlocks");
		if (addBlocks == null) {
			addBlocks = Nbt.getByteArray(schematic, "Add");
		}
		int volume = sizeX * sizeY * sizeZ;
		if (blocks.length < volume) {
			throw new SchematicLoadException("Block array is shorter than the schematic (" + blocks.length + " < " + volume + ")");
		}
		// cache one resolved state per (id << 4 | meta) combination
		BlockState[] cache = new BlockState[4096 * 16];
		short[] cacheIndex = new short[4096 * 16];
		java.util.Arrays.fill(cacheIndex, (short) -2);

		for (int index = 0; index < volume; index++) {
			int id = blocks[index] & 0xFF;
			if (addBlocks != null) {
				int nibbleIndex = index >> 1;
				if (nibbleIndex < addBlocks.length) {
					int nibble = addBlocks[nibbleIndex] & 0xFF;
					int high = (index & 1) == 0 ? (nibble & 0x0F) : (nibble >> 4);
					id |= high << 8;
				}
			}
			int meta = data != null && index < data.length ? data[index] & 0x0F : 0;
			int key = (id << 4) | meta;
			short cached = cacheIndex[key];
			if (cached == (short) -2) {
				BlockState state = LegacyBlockMapper.map(id, meta);
				cached = (short) builder.addPaletteEntry(state, LegacyBlockMapper.describe(id, meta));
				cacheIndex[key] = cached;
				cache[key] = state;
			}
			builder.setRaw(index, cached);
		}
	}
}
