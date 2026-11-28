package com.nort8985.buildvision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.nort8985.buildvision.schematic.LegacyBlockMapper;
import com.nort8985.buildvision.schematic.PaletteResolver;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PaletteTest {
	@BeforeAll
	static void boot() {
		GameTestBootstrap.boot();
	}

	@Test
	void parsesNameAndProperties() {
		BlockState state = PaletteResolver.resolve("minecraft:oak_stairs[facing=west,half=top,shape=straight]");
		assertNotNull(state);
		assertEquals(Blocks.OAK_STAIRS.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
				.setValue(BlockStateProperties.HALF, Half.TOP), state);
	}

	@Test
	void defaultsNamespaceToMinecraft() {
		assertEquals(Blocks.STONE.defaultBlockState(), PaletteResolver.resolve("stone"));
	}

	@Test
	void unknownBlockResolvesToNull() {
		assertNull(PaletteResolver.resolve("realmysteries:not_a_block"));
	}

	@Test
	void unknownPropertyIsIgnoredInsteadOfCrashing() {
		BlockState state = PaletteResolver.resolve("minecraft:stone[no_such_property=true]");
		assertNotNull(state);
		assertEquals(Blocks.STONE.defaultBlockState(), state);
	}

	@Test
	void airIsAir() {
		assertEquals(Blocks.AIR.defaultBlockState(), PaletteResolver.resolve("minecraft:air"));
	}

	@Test
	void legacyIdsMapToModernBlocks() {
		assertEquals(Blocks.GRASS_BLOCK.defaultBlockState(), LegacyBlockMapper.map(2, 0));
		assertEquals(Blocks.RED_WOOL.defaultBlockState(), LegacyBlockMapper.map(35, 14));
		assertEquals(Blocks.OAK_STAIRS.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
				.setValue(BlockStateProperties.HALF, Half.BOTTOM), LegacyBlockMapper.map(53, 0));
		assertEquals(Blocks.OAK_STAIRS.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
				.setValue(BlockStateProperties.HALF, Half.TOP), LegacyBlockMapper.map(53, 4 | 3));
		assertEquals(Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X),
				LegacyBlockMapper.map(17, 4));
		assertEquals(Blocks.LIME_CONCRETE.defaultBlockState(), LegacyBlockMapper.map(251, 5));
		assertEquals(Blocks.CYAN_TERRACOTTA.defaultBlockState(), LegacyBlockMapper.map(159, 9));
		assertEquals(Blocks.CHORUS_PLANT.defaultBlockState(), LegacyBlockMapper.map(199, 0));
	}
}
