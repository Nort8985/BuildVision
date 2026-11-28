package com.nort8985.buildvision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.nort8985.buildvision.schematic.Schematic;
import com.nort8985.buildvision.schematic.SchematicLoadException;
import com.nort8985.buildvision.schematic.SchematicLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SchematicParsingTest {
	@TempDir
	static Path directory;

	@BeforeAll
	static void boot() {
		GameTestBootstrap.boot();
	}

	// ---------------------------------------------------------------- sponge

	@Test
	void readsSpongeSchematicWithPaletteAndVarInts() throws Exception {
		// 3x2x2 grid, index order (y * length + z) * width + x
		String[] labels = {"minecraft:air", "minecraft:stone", "minecraft:oak_stairs[facing=east,half=top]"};
		int[] indices = new int[3 * 2 * 2];
		java.util.Arrays.fill(indices, 0);
		indices[0] = 1;   // x=0,y=0,z=0
		indices[5] = 2;   // x=2,y=0,z=1
		indices[11] = 1;  // x=2,y=1,z=1

		CompoundTag root = new CompoundTag();
		CompoundTag schematic = new CompoundTag();
		schematic.putInt("Version", 2);
		schematic.putShort("Width", (short) 3);
		schematic.putShort("Height", (short) 2);
		schematic.putShort("Length", (short) 2);
		CompoundTag palette = new CompoundTag();
		for (int i = 0; i < labels.length; i++) {
			palette.putInt(labels[i], i);
		}
		schematic.put("Palette", palette);
		schematic.putByteArray("BlockData", varInts(indices));
		root.put("Schematic", schematic);

		Path file = write("demo.schem", root);
		Schematic loaded = SchematicLoader.load(file);

		assertEquals(3, loaded.sizeX());
		assertEquals(2, loaded.sizeY());
		assertEquals(2, loaded.sizeZ());
		assertEquals(Blocks.STONE.defaultBlockState(), loaded.state(0, 0, 0));
		BlockState stairs = loaded.state(2, 0, 1);
		assertNotNull(stairs);
		assertEquals(Blocks.OAK_STAIRS.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
				.setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.TOP), stairs);
		assertEquals(Blocks.STONE.defaultBlockState(), loaded.state(2, 1, 1));
		assertTrue(loaded.isAir(1, 0, 0));
		assertEquals(3, loaded.blockCount());
	}

	// ------------------------------------------------------------- litematica

	@Test
	void readsLitematicaFileWithBitPackedRegions() throws Exception {
		// two regions: 2x1x1 at (0,0,0) and 1x1x1 at (2,0,0)
		CompoundTag root = new CompoundTag();
		CompoundTag regions = new CompoundTag();
		regions.put("main", region(0, 0, 0, 2, 1, 1, new String[]{"minecraft:stone", "minecraft:oak_planks"},
				new int[]{0, 1}));
		regions.put("extra", region(2, 0, 0, 1, 1, 1, new String[]{"minecraft:dirt"}, new int[]{0}));
		root.put("Regions", regions);
		root.putInt("Version", 6);

		Path file = write("demo.litematic", root);
		Schematic loaded = SchematicLoader.load(file);

		assertEquals(3, loaded.sizeX());
		assertEquals(1, loaded.sizeY());
		assertEquals(1, loaded.sizeZ());
		assertEquals(Blocks.STONE.defaultBlockState(), loaded.state(0, 0, 0));
		assertEquals(Blocks.OAK_PLANKS.defaultBlockState(), loaded.state(1, 0, 0));
		assertEquals(Blocks.DIRT.defaultBlockState(), loaded.state(2, 0, 0));
	}

	@Test
	void litematicaHandlesFourBitPalettes() throws Exception {
		// 20 blocks forces 4 bit packing (16 entries per long)
		int volume = 20;
		String[] palette = {"minecraft:air", "minecraft:stone", "minecraft:dirt", "minecraft:gravel",
				"minecraft:sand", "minecraft:glass", "minecraft:oak_log", "minecraft:birch_log",
				"minecraft:coal_ore", "minecraft:iron_ore", "minecraft:gold_ore", "minecraft:diamond_ore",
				"minecraft:emerald_ore", "minecraft:lapis_ore", "minecraft:redstone_ore", "minecraft:netherrack"};
		int[] indices = new int[volume];
		for (int i = 0; i < volume; i++) {
			indices[i] = i % palette.length;
		}
		CompoundTag root = new CompoundTag();
		CompoundTag regions = new CompoundTag();
		regions.put("region", region(0, 0, 0, volume, 1, 1, palette, indices));
		root.put("Regions", regions);

		Schematic loaded = SchematicLoader.load(write("four-bit.litematic", root));
		assertEquals(volume, loaded.sizeX());
		assertEquals(Blocks.STONE.defaultBlockState(), loaded.state(1, 0, 0));
		assertEquals(Blocks.NETHERRACK.defaultBlockState(), loaded.state(15, 0, 0));
		assertEquals(Blocks.GRAVEL.defaultBlockState(), loaded.state(19, 0, 0));
	}

	// ----------------------------------------------------------------- mcedit

	@Test
	void readsLegacyMceditSchematic() throws Exception {
		byte[] blocks = new byte[2 * 1 * 1];
		blocks[0] = 1;    // stone
		blocks[1] = 35;   // wool
		byte[] data = new byte[]{0, 14}; // wool metadata 14 = red
		CompoundTag root = new CompoundTag();
		root.putShort("Width", (short) 2);
		root.putShort("Height", (short) 1);
		root.putShort("Length", (short) 1);
		root.putByteArray("Blocks", blocks);
		root.putByteArray("Data", data);

		Schematic loaded = SchematicLoader.load(write("legacy.schematic", root));
		assertEquals(Blocks.STONE.defaultBlockState(), loaded.state(0, 0, 0));
		assertEquals(Blocks.RED_WOOL.defaultBlockState(), loaded.state(1, 0, 0));
	}

	@Test
	void legacyAddBlocksNibblesExtendTheId() throws Exception {
		CompoundTag root = new CompoundTag();
		root.putShort("Width", (short) 2);
		root.putShort("Height", (short) 1);
		root.putShort("Length", (short) 1);
		root.putByteArray("Blocks", new byte[]{2, 2});     // grass_block / grass_block
		root.putByteArray("Data", new byte[]{0, 0});
		root.putByteArray("AddBlocks", new byte[]{(byte) 0x01}); // first cell gets high nibble 1 -> id 258 (broken id)
		Schematic loaded = SchematicLoader.load(write("addblocks.schematic", root));
		assertEquals(Blocks.GRASS_BLOCK.defaultBlockState(), loaded.state(1, 0, 0));
		// id 258 does not exist: it must be reported as unknown instead of crashing or becoming air
		assertEquals(null, loaded.state(0, 0, 0));
	}

	// ----------------------------------------------------------------- errors

	@Test
	void corruptFileIsReportedNotThrown() throws Exception {
		Path file = directory.resolve("broken.schem");
		Files.write(file, new byte[]{0x1F, (byte) 0x8B, 0x08, 0x00, 0x00});
		assertThrows(SchematicLoadException.class, () -> SchematicLoader.load(file));
	}

	@Test
	void emptyFileIsRejected() throws Exception {
		Path file = directory.resolve("empty.schem");
		Files.write(file, new byte[0]);
		assertThrows(SchematicLoadException.class, () -> SchematicLoader.load(file));
	}

	@Test
	void unknownExtensionIsRejectedWithReadableMessage() throws Exception {
		CompoundTag root = new CompoundTag();
		root.putInt("Version", 1);
		Path file = write("mystery.xyz", root);
		SchematicLoadException exception = assertThrows(SchematicLoadException.class, () -> SchematicLoader.load(file));
		assertTrue(exception.getMessage().contains("Supported"), exception.getMessage());
	}

	// --------------------------------------------------------------- examples

	@Test
	void shippedExampleFilesLoad() throws Exception {
		for (String name : new String[]{"examples/demo-house.schem", "examples/demo-house-legacy.schematic"}) {
			Schematic loaded = SchematicLoader.load(Path.of(name));
			assertEquals(9, loaded.sizeX(), name);
			assertEquals(6, loaded.sizeY(), name);
			assertEquals(9, loaded.sizeZ(), name);
			assertTrue(loaded.blockCount() > 150, name + " only has " + loaded.blockCount() + " blocks");
			int air = 0;
			for (int y = 0; y < loaded.sizeY(); y++) {
				for (int z = 0; z < loaded.sizeZ(); z++) {
					for (int x = 0; x < loaded.sizeX(); x++) {
						if (loaded.isAir(x, y, z)) {
							air++;
						}
					}
				}
			}
			assertEquals(loaded.volume(), loaded.blockCount() + air, name + " palette counts must add up");
			assertEquals(Blocks.OAK_PLANKS.defaultBlockState(), loaded.state(0, 1, 1), name + " wall");
			assertEquals(Blocks.OAK_STAIRS.defaultBlockState()
					.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
					.setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.BOTTOM),
					loaded.state(0, 4, 1), name + " roof stairs must keep their orientation");
			assertEquals(Blocks.STONE_BRICKS.defaultBlockState(), loaded.state(0, 0, 0), name);
			assertEquals(Blocks.AIR.defaultBlockState(), loaded.state(4, 1, 0), name + " door");
		}
	}

	// ---------------------------------------------------------------- helpers

	private static Path write(String name, CompoundTag tag) throws Exception {
		Path file = directory.resolve(name);
		try (OutputStream output = Files.newOutputStream(file)) {
			NbtIo.writeCompressed(tag, output);
		}
		return file;
	}

	private static byte[] varInts(int[] values) {
		java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
		for (int value : values) {
			int current = value;
			while (true) {
				if ((current & ~0x7F) == 0) {
					out.write(current);
					break;
				}
				out.write((current & 0x7F) | 0x80);
				current >>>= 7;
			}
		}
		return out.toByteArray();
	}

	private static CompoundTag region(int x, int y, int z, int sizeX, int sizeY, int sizeZ, String[] palette, int[] indices) {
		CompoundTag region = new CompoundTag();
		CompoundTag position = new CompoundTag();
		position.putInt("x", x);
		position.putInt("y", y);
		position.putInt("z", z);
		region.put("Position", position);
		CompoundTag size = new CompoundTag();
		size.putInt("x", sizeX);
		size.putInt("y", sizeY);
		size.putInt("z", sizeZ);
		region.put("Size", size);

		ListTag paletteTag = new ListTag();
		for (String entry : palette) {
			CompoundTag block = new CompoundTag();
			block.putString("Name", entry);
			paletteTag.add(block);
		}
		region.put("BlockStatePalette", paletteTag);

		int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.length - 1)));
		int perLong = 64 / bits;
		long[] packed = new long[(indices.length + perLong - 1) / perLong];
		for (int i = 0; i < indices.length; i++) {
			packed[i / perLong] |= (long) indices[i] << ((i % perLong) * bits);
		}
		region.putLongArray("BlockStates", packed);
		return region;
	}

}
