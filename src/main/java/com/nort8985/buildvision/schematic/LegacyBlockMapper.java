package com.nort8985.buildvision.schematic;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Maps pre 1.13 numeric block ids plus their 4 bit metadata (as used by classic {@code .schematic} files)
 * onto modern block state strings.
 *
 * <p>The table covers every id that is still commonly found in old WorldEdit/MCEdit files: the stone, wood,
 * wool, terracotta, concrete and glass colour families, all stairs and slabs, logs, plants, rails, torches,
 * doors, fences, redstone components and the 1.8-1.12 additions. Ids that are unknown (modded ids, removed
 * blocks) resolve to {@code null} so the schematic reports them as {@link BlockStatus#UNKNOWN} instead of
 * silently placing the wrong block.
 */
public final class LegacyBlockMapper {
	private static final String[] COLORS = {
			"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
	};

	private static final String[] DEFAULT_NAMES = new String[256];

	private static final String[] FACING4 = {"north", "east", "south", "west"};
	private static final String[] STAIR_FACING = {"east", "west", "south", "north"};

	static {
		DEFAULT_NAMES[0] = "minecraft:air";
		DEFAULT_NAMES[2] = "minecraft:grass_block";
		DEFAULT_NAMES[4] = "minecraft:cobblestone";
		DEFAULT_NAMES[7] = "minecraft:bedrock";
		DEFAULT_NAMES[8] = "minecraft:water";
		DEFAULT_NAMES[9] = "minecraft:water";
		DEFAULT_NAMES[10] = "minecraft:lava";
		DEFAULT_NAMES[11] = "minecraft:lava";
		DEFAULT_NAMES[13] = "minecraft:gravel";
		DEFAULT_NAMES[14] = "minecraft:gold_ore";
		DEFAULT_NAMES[15] = "minecraft:iron_ore";
		DEFAULT_NAMES[16] = "minecraft:coal_ore";
		DEFAULT_NAMES[20] = "minecraft:glass";
		DEFAULT_NAMES[21] = "minecraft:lapis_ore";
		DEFAULT_NAMES[22] = "minecraft:lapis_block";
		DEFAULT_NAMES[25] = "minecraft:note_block";
		DEFAULT_NAMES[30] = "minecraft:cobweb";
		DEFAULT_NAMES[32] = "minecraft:dead_bush";
		DEFAULT_NAMES[37] = "minecraft:dandelion";
		DEFAULT_NAMES[39] = "minecraft:brown_mushroom";
		DEFAULT_NAMES[40] = "minecraft:red_mushroom";
		DEFAULT_NAMES[41] = "minecraft:gold_block";
		DEFAULT_NAMES[42] = "minecraft:iron_block";
		DEFAULT_NAMES[45] = "minecraft:bricks";
		DEFAULT_NAMES[46] = "minecraft:tnt";
		DEFAULT_NAMES[47] = "minecraft:bookshelf";
		DEFAULT_NAMES[48] = "minecraft:mossy_cobblestone";
		DEFAULT_NAMES[49] = "minecraft:obsidian";
		DEFAULT_NAMES[51] = "minecraft:fire";
		DEFAULT_NAMES[52] = "minecraft:spawner";
		DEFAULT_NAMES[56] = "minecraft:diamond_ore";
		DEFAULT_NAMES[57] = "minecraft:diamond_block";
		DEFAULT_NAMES[58] = "minecraft:crafting_table";
		DEFAULT_NAMES[59] = "minecraft:wheat";
		DEFAULT_NAMES[60] = "minecraft:farmland";
		DEFAULT_NAMES[61] = "minecraft:furnace";
		DEFAULT_NAMES[62] = "minecraft:furnace[lit=true]";
		DEFAULT_NAMES[63] = "minecraft:oak_sign";
		DEFAULT_NAMES[64] = "minecraft:oak_door";
		DEFAULT_NAMES[67] = "minecraft:cobblestone_stairs";
		DEFAULT_NAMES[68] = "minecraft:oak_wall_sign";
		DEFAULT_NAMES[71] = "minecraft:iron_door";
		DEFAULT_NAMES[73] = "minecraft:redstone_ore";
		DEFAULT_NAMES[74] = "minecraft:redstone_ore";
		DEFAULT_NAMES[75] = "minecraft:redstone_torch";
		DEFAULT_NAMES[76] = "minecraft:redstone_torch";
		DEFAULT_NAMES[78] = "minecraft:snow";
		DEFAULT_NAMES[79] = "minecraft:ice";
		DEFAULT_NAMES[80] = "minecraft:snow_block";
		DEFAULT_NAMES[81] = "minecraft:cactus";
		DEFAULT_NAMES[82] = "minecraft:clay";
		DEFAULT_NAMES[83] = "minecraft:sugar_cane";
		DEFAULT_NAMES[84] = "minecraft:jukebox";
		DEFAULT_NAMES[85] = "minecraft:oak_fence";
		DEFAULT_NAMES[86] = "minecraft:pumpkin";
		DEFAULT_NAMES[87] = "minecraft:netherrack";
		DEFAULT_NAMES[88] = "minecraft:soul_sand";
		DEFAULT_NAMES[89] = "minecraft:glowstone";
		DEFAULT_NAMES[90] = "minecraft:nether_portal";
		DEFAULT_NAMES[91] = "minecraft:jack_o_lantern";
		DEFAULT_NAMES[92] = "minecraft:cake";
		DEFAULT_NAMES[95] = "minecraft:white_stained_glass";
		DEFAULT_NAMES[98] = "minecraft:stone_bricks";
		DEFAULT_NAMES[101] = "minecraft:iron_bars";
		DEFAULT_NAMES[102] = "minecraft:glass_pane";
		DEFAULT_NAMES[103] = "minecraft:melon";
		DEFAULT_NAMES[106] = "minecraft:vine";
		DEFAULT_NAMES[107] = "minecraft:oak_fence_gate";
		DEFAULT_NAMES[108] = "minecraft:brick_stairs";
		DEFAULT_NAMES[109] = "minecraft:stone_brick_stairs";
		DEFAULT_NAMES[110] = "minecraft:mycelium";
		DEFAULT_NAMES[111] = "minecraft:lily_pad";
		DEFAULT_NAMES[112] = "minecraft:nether_bricks";
		DEFAULT_NAMES[113] = "minecraft:nether_brick_fence";
		DEFAULT_NAMES[114] = "minecraft:nether_brick_stairs";
		DEFAULT_NAMES[115] = "minecraft:nether_wart";
		DEFAULT_NAMES[116] = "minecraft:enchanting_table";
		DEFAULT_NAMES[117] = "minecraft:brewing_stand";
		DEFAULT_NAMES[118] = "minecraft:cauldron";
		DEFAULT_NAMES[119] = "minecraft:end_portal";
		DEFAULT_NAMES[120] = "minecraft:end_portal_frame";
		DEFAULT_NAMES[121] = "minecraft:end_stone";
		DEFAULT_NAMES[122] = "minecraft:dragon_egg";
		DEFAULT_NAMES[123] = "minecraft:redstone_lamp";
		DEFAULT_NAMES[124] = "minecraft:redstone_lamp[lit=true]";
		DEFAULT_NAMES[128] = "minecraft:sandstone_stairs";
		DEFAULT_NAMES[129] = "minecraft:emerald_ore";
		DEFAULT_NAMES[130] = "minecraft:ender_chest";
		DEFAULT_NAMES[131] = "minecraft:tripwire_hook";
		DEFAULT_NAMES[132] = "minecraft:tripwire";
		DEFAULT_NAMES[133] = "minecraft:emerald_block";
		DEFAULT_NAMES[137] = "minecraft:command_block";
		DEFAULT_NAMES[138] = "minecraft:beacon";
		DEFAULT_NAMES[139] = "minecraft:cobblestone_wall";
		DEFAULT_NAMES[140] = "minecraft:flower_pot";
		DEFAULT_NAMES[141] = "minecraft:carrots";
		DEFAULT_NAMES[142] = "minecraft:potatoes";
		DEFAULT_NAMES[144] = "minecraft:skeleton_skull";
		DEFAULT_NAMES[146] = "minecraft:trapped_chest";
		DEFAULT_NAMES[151] = "minecraft:daylight_detector";
		DEFAULT_NAMES[152] = "minecraft:redstone_block";
		DEFAULT_NAMES[153] = "minecraft:nether_quartz_ore";
		DEFAULT_NAMES[154] = "minecraft:hopper";
		DEFAULT_NAMES[158] = "minecraft:dropper";
		DEFAULT_NAMES[159] = "minecraft:white_terracotta";
		DEFAULT_NAMES[160] = "minecraft:white_stained_glass_pane";
		DEFAULT_NAMES[165] = "minecraft:slime_block";
		DEFAULT_NAMES[166] = "minecraft:barrier";
		DEFAULT_NAMES[167] = "minecraft:iron_trapdoor";
		DEFAULT_NAMES[169] = "minecraft:sea_lantern";
		DEFAULT_NAMES[171] = "minecraft:white_carpet";
		DEFAULT_NAMES[172] = "minecraft:terracotta";
		DEFAULT_NAMES[173] = "minecraft:coal_block";
		DEFAULT_NAMES[174] = "minecraft:packed_ice";
		DEFAULT_NAMES[176] = "minecraft:white_banner";
		DEFAULT_NAMES[177] = "minecraft:white_wall_banner";
		DEFAULT_NAMES[178] = "minecraft:daylight_detector[inverted=true]";
		DEFAULT_NAMES[198] = "minecraft:end_rod";
		DEFAULT_NAMES[199] = "minecraft:chorus_plant";
		DEFAULT_NAMES[200] = "minecraft:chorus_flower";
		DEFAULT_NAMES[201] = "minecraft:purpur_block";
		DEFAULT_NAMES[206] = "minecraft:end_stone_bricks";
		DEFAULT_NAMES[208] = "minecraft:dirt_path";
		DEFAULT_NAMES[209] = "minecraft:end_gateway";
		DEFAULT_NAMES[210] = "minecraft:repeating_command_block";
		DEFAULT_NAMES[211] = "minecraft:chain_command_block";
		DEFAULT_NAMES[212] = "minecraft:frosted_ice";
		DEFAULT_NAMES[213] = "minecraft:magma_block";
		DEFAULT_NAMES[214] = "minecraft:nether_wart_block";
		DEFAULT_NAMES[215] = "minecraft:red_nether_bricks";
		DEFAULT_NAMES[217] = "minecraft:structure_void";
		DEFAULT_NAMES[218] = "minecraft:observer";
		DEFAULT_NAMES[251] = "minecraft:white_concrete";
		DEFAULT_NAMES[252] = "minecraft:white_concrete_powder";
		DEFAULT_NAMES[255] = "minecraft:structure_block";
	}

	private LegacyBlockMapper() {
	}

	/** @return the modern state, or {@code null} if the id is unknown. */
	public static BlockState map(int id, int meta) {
		String raw = describe(id, meta);
		return raw == null ? null : PaletteResolver.resolve(raw);
	}

	/** @return a palette string such as {@code minecraft:stone[variant=granite]}, or {@code null}. */
	public static String describe(int id, int meta) {
		String special = describeSpecial(id, meta & 0x0F);
		if (special != null) {
			return special;
		}
		String name = id >= 0 && id < DEFAULT_NAMES.length ? DEFAULT_NAMES[id] : null;
		return name;
	}

	private static String describeSpecial(int id, int meta) {
		switch (id) {
			case 1:
				return switch (Math.min(meta, 6)) {
					case 1 -> "minecraft:granite";
					case 2 -> "minecraft:polished_granite";
					case 3 -> "minecraft:diorite";
					case 4 -> "minecraft:polished_diorite";
					case 5 -> "minecraft:andesite";
					case 6 -> "minecraft:polished_andesite";
					default -> "minecraft:stone";
				};
			case 3:
				return switch (Math.min(meta, 2)) {
					case 1 -> "minecraft:coarse_dirt";
					case 2 -> "minecraft:podzol";
					default -> "minecraft:dirt";
				};
			case 5:
				return wood(meta, "planks", "_planks");
			case 6:
				return wood(meta & 7, "sapling", "_sapling");
			case 12:
				return meta == 1 ? "minecraft:red_sand" : "minecraft:sand";
			case 17:
			case 162:
				return log(id == 162 ? 4 + (meta & 3) : (meta & 3), (meta >> 2) & 3);
			case 18:
			case 161:
				return leaves(id == 161 ? 4 + (meta & 3) : (meta & 3));
			case 19:
				return meta == 1 ? "minecraft:wet_sponge" : "minecraft:sponge";
			case 23:
				return "minecraft:dispenser[facing=" + facing6(meta) + "]";
			case 24:
				return switch (meta) {
					case 1 -> "minecraft:chiseled_sandstone";
					case 2 -> "minecraft:cut_sandstone";
					default -> "minecraft:sandstone";
				};
			case 26:
				return "minecraft:red_bed[facing=" + FACING4[meta & 3] + (meta >= 8 ? ",part=head" : ",part=foot") + "]";
			case 27:
				return "minecraft:powered_rail[shape=" + railShape(meta) + "]";
			case 28:
				return "minecraft:detector_rail[shape=" + railShape(meta) + "]";
			case 29:
				return "minecraft:sticky_piston[facing=" + facing6(meta) + "]";
			case 31:
				return switch (meta) {
					case 1 -> "minecraft:short_grass";
					case 2 -> "minecraft:fern";
					default -> "minecraft:dead_bush";
				};
			case 33:
				return "minecraft:piston[facing=" + facing6(meta) + "]";
			case 34:
				return "minecraft:piston_head[facing=" + facing6(meta) + "]";
			case 35:
				return colored("wool", meta);
			case 38:
				return switch (Math.min(meta, 8)) {
					case 1 -> "minecraft:blue_orchid";
					case 2 -> "minecraft:allium";
					case 3 -> "minecraft:azure_bluet";
					case 4 -> "minecraft:red_tulip";
					case 5 -> "minecraft:orange_tulip";
					case 6 -> "minecraft:white_tulip";
					case 7 -> "minecraft:pink_tulip";
					case 8 -> "minecraft:oxeye_daisy";
					default -> "minecraft:poppy";
				};
			case 43:
				return switch (meta & 7) {
					case 1 -> "minecraft:sandstone";
					case 2 -> "minecraft:oak_planks";
					case 3 -> "minecraft:cobblestone";
					case 4 -> "minecraft:bricks";
					case 5 -> "minecraft:stone_bricks";
					case 6 -> "minecraft:nether_bricks";
					case 7 -> "minecraft:quartz_block";
					default -> "minecraft:smooth_stone";
				};
			case 44:
				return slab(switch (meta & 7) {
					case 1 -> "sandstone";
					case 2 -> "petrified_oak";
					case 3 -> "cobblestone";
					case 4 -> "brick";
					case 5 -> "stone_brick";
					case 6 -> "nether_brick";
					case 7 -> "quartz";
					default -> "smooth_stone";
				}, meta);
			case 50:
			case 75:
			case 76:
				return (id == 50 ? "minecraft:torch" : "minecraft:redstone_torch") + (meta == 5 ? "" : "[facing=" + FACING4[(meta - 1) & 3] + "]");
			case 53:
				return stairs("oak", meta);
			case 54:
			case 146:
				return (id == 54 ? "minecraft:chest" : "minecraft:trapped_chest") + "[facing=" + FACING4[meta & 3] + "]";
			case 65:
				return "minecraft:ladder[facing=" + FACING4[meta & 3] + "]";
			case 66:
				return "minecraft:rail[shape=" + railShape(meta) + "]";
			case 69:
				return "minecraft:lever[facing=" + (meta >= 8 ? "down_x" : "up_x") + "]";
			case 70:
				return "minecraft:stone_pressure_plate";
			case 72:
				return "minecraft:oak_pressure_plate";
			case 77:
				return "minecraft:stone_button";
			case 93:
			case 94:
				return "minecraft:repeater[facing=" + FACING4[meta & 3] + (id == 94 ? ",powered=true" : "") + "]";
			case 95:
				return colored("stained_glass", meta);
			case 96:
				return "minecraft:oak_trapdoor[facing=" + FACING4[meta & 3] + ",half=" + ((meta & 8) != 0 ? "top" : "bottom")
						+ ",open=" + ((meta & 4) != 0) + "]";
			case 97:
				return switch (Math.min(meta & 3, 2)) {
					case 1 -> "minecraft:infested_cobblestone";
					case 2 -> "minecraft:infested_stone_bricks";
					default -> "minecraft:infested_stone";
				};
			case 98:
				return switch (Math.min(meta, 3)) {
					case 1 -> "minecraft:mossy_stone_bricks";
					case 2 -> "minecraft:cracked_stone_bricks";
					case 3 -> "minecraft:chiseled_stone_bricks";
					default -> "minecraft:stone_bricks";
				};
			case 99:
				return meta == 10 ? "minecraft:mushroom_stem" : "minecraft:brown_mushroom_block";
			case 100:
				return meta == 10 ? "minecraft:mushroom_stem" : "minecraft:red_mushroom_block";
			case 126:
				return slab(switch (meta & 7) {
					case 1 -> "spruce";
					case 2 -> "birch";
					case 3 -> "jungle";
					case 4 -> "acacia";
					case 5 -> "dark_oak";
					default -> "oak";
				}, meta);
			case 125:
			case 181:
			case 204:
				return switch (id) {
					case 181 -> "minecraft:red_sandstone";
					case 204 -> "minecraft:purpur_block";
					default -> wood(meta & 7, "", "_planks");
				};
			case 127:
				return "minecraft:cocoa[facing=" + FACING4[Math.min(meta & 3, 3)] + "]";
			case 134:
				return stairs("spruce", meta);
			case 135:
				return stairs("birch", meta);
			case 136:
				return stairs("jungle", meta);
			case 139:
				return switch (meta) {
					case 1 -> "minecraft:mossy_cobblestone_wall";
					default -> "minecraft:cobblestone_wall";
				};
			case 143:
				return "minecraft:oak_button";
			case 145:
				return "minecraft:anvil[facing=" + FACING4[meta & 3] + "]";
			case 147:
				return "minecraft:light_weighted_pressure_plate";
			case 148:
				return "minecraft:heavy_weighted_pressure_plate";
			case 149:
			case 150:
				return "minecraft:comparator[facing=" + FACING4[meta & 3] + "]";
			case 155:
				return switch (meta) {
					case 1 -> "minecraft:chiseled_quartz_block";
					case 2 -> "minecraft:quartz_pillar";
					case 3 -> "minecraft:smooth_quartz";
					case 4 -> "minecraft:smooth_quartz";
					default -> "minecraft:quartz_block";
				};
			case 156:
				return stairs("quartz", meta);
			case 157:
				return "minecraft:activator_rail[shape=" + railShape(meta) + "]";
			case 159:
				return colored("terracotta", meta);
			case 160:
				return colored("stained_glass_pane", meta);
			case 163:
				return stairs("acacia", meta);
			case 164:
				return stairs("dark_oak", meta);
			case 168:
				return switch (Math.min(meta, 2)) {
					case 1 -> "minecraft:prismarine_bricks";
					case 2 -> "minecraft:dark_prismarine";
					default -> "minecraft:prismarine";
				};
			case 170:
				return "minecraft:hay_block[axis=" + axis(meta) + "]";
			case 171:
				return colored("carpet", meta);
			case 175:
				return switch (Math.min(meta & 7, 5)) {
					case 1 -> "minecraft:lilac";
					case 2 -> "minecraft:tall_grass";
					case 3 -> "minecraft:large_fern";
					case 4 -> "minecraft:rose_bush";
					case 5 -> "minecraft:peony";
					default -> "minecraft:sunflower";
				};
			case 179:
				return switch (meta) {
					case 1 -> "minecraft:chiseled_red_sandstone";
					case 2 -> "minecraft:cut_red_sandstone";
					default -> "minecraft:red_sandstone";
				};
			case 180:
				return stairs("red_sandstone", meta);
			case 182:
				return slab("red_sandstone", meta);
			case 183:
				return "minecraft:spruce_fence_gate";
			case 184:
				return "minecraft:birch_fence_gate";
			case 185:
				return "minecraft:jungle_fence_gate";
			case 186:
				return "minecraft:dark_oak_fence_gate";
			case 187:
				return "minecraft:acacia_fence_gate";
			case 188:
				return "minecraft:spruce_fence";
			case 189:
				return "minecraft:birch_fence";
			case 190:
				return "minecraft:jungle_fence";
			case 191:
				return "minecraft:dark_oak_fence";
			case 192:
				return "minecraft:acacia_fence";
			case 193:
				return "minecraft:spruce_door";
			case 194:
				return "minecraft:birch_door";
			case 195:
				return "minecraft:jungle_door";
			case 196:
				return "minecraft:acacia_door";
			case 197:
				return "minecraft:dark_oak_door";
			case 202:
				return "minecraft:purpur_pillar[axis=" + axis(meta) + "]";
			case 203:
				return stairs("purpur", meta);
			case 205:
				return slab("purpur", meta);
			case 216:
				return "minecraft:bone_block[axis=" + axis(meta) + "]";
			case 219:
			case 220:
			case 221:
			case 222:
			case 223:
			case 224:
			case 225:
			case 226:
			case 227:
			case 228:
			case 229:
			case 230:
			case 231:
			case 232:
			case 233:
			case 234:
				return "minecraft:" + COLORS[id - 219] + "_shulker_box";
			case 235:
			case 236:
			case 237:
			case 238:
			case 239:
			case 240:
			case 241:
			case 242:
			case 243:
			case 244:
			case 245:
			case 246:
			case 247:
			case 248:
			case 249:
			case 250:
				return "minecraft:" + COLORS[id - 235] + "_glazed_terracotta[facing=" + FACING4[meta & 3] + "]";
			case 251:
				return colored("concrete", meta);
			case 252:
				return colored("concrete_powder", meta);
			default:
				return null;
		}
	}

	private static String colored(String suffix, int meta) {
		String color = COLORS[Math.max(0, Math.min(15, meta))];
		return "minecraft:" + color + "_" + suffix;
	}

	private static String wood(int type, String base, String suffix) {
		String name = switch (type) {
			case 1 -> "spruce";
			case 2 -> "birch";
			case 3 -> "jungle";
			case 4 -> "acacia";
			case 5 -> "dark_oak";
			default -> "oak";
		};
		return "minecraft:" + name + suffix;
	}

	private static String log(int type, int axisBits) {
		String name = switch (type) {
			case 1 -> "spruce";
			case 2 -> "birch";
			case 3 -> "jungle";
			case 4 -> "acacia";
			case 5 -> "dark_oak";
			default -> "oak";
		};
		return "minecraft:" + name + "_log[axis=" + switch (axisBits & 3) {
			case 1 -> "x";
			case 2 -> "z";
			default -> "y";
		} + "]";
	}

	private static String leaves(int type) {
		String name = switch (type) {
			case 1 -> "spruce";
			case 2 -> "birch";
			case 3 -> "jungle";
			case 4 -> "acacia";
			case 5 -> "dark_oak";
			default -> "oak";
		};
		return "minecraft:" + name + "_leaves";
	}

	private static String stairs(String material, int meta) {
		String facing = STAIR_FACING[meta & 3];
		String half = (meta & 4) != 0 ? "top" : "bottom";
		return "minecraft:" + material + "_stairs[facing=" + facing + ",half=" + half + ",shape=straight]";
	}

	private static String slab(String material, int meta) {
		boolean top = (meta & 8) != 0;
		return "minecraft:" + material + "_slab[type=" + (top ? "top" : "bottom") + "]";
	}

	private static String railShape(int meta) {
		return switch (meta & 7) {
			case 1 -> "east_west";
			case 2 -> "ascending_east";
			case 3 -> "ascending_west";
			case 4 -> "ascending_north";
			case 5 -> "ascending_south";
			default -> "north_south";
		};
	}

	private static String axis(int meta) {
		return switch (meta & 12) {
			case 4 -> "x";
			case 8 -> "z";
			default -> "y";
		};
	}

	private static String facing6(int meta) {
		return switch (meta & 7) {
			case 0 -> "down";
			case 1 -> "up";
			case 2 -> "north";
			case 3 -> "south";
			case 4 -> "west";
			case 5 -> "east";
			default -> "north";
		};
	}
}
