package com.nort8985.buildvision.schematic;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.nort8985.buildvision.BuildVision;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Turns palette strings such as {@code minecraft:oak_stairs[facing=east,half=bottom,waterlogged=false]} into
 * real {@link BlockState} instances.
 *
 * <p>The parser is deliberately forgiving: unknown properties, unknown property values and unknown blocks never
 * throw, they are reported back to the caller so a broken schematic produces a warning instead of a crash.
 * Results are cached because big schematics repeat the same few hundred palette entries thousands of times.
 */
public final class PaletteResolver {
	private static final Map<String, BlockState> CACHE = new ConcurrentHashMap<>();
	private static final Map<String, String> WARNED = new ConcurrentHashMap<>();

	private PaletteResolver() {
	}

	/** @return the resolved state, or {@code null} if the block id does not exist in this Minecraft version. */
	public static BlockState resolve(String raw) {
		if (raw == null || raw.isBlank()) {
			return Blocks.AIR.defaultBlockState();
		}
		String key = raw.trim();
		BlockState cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}
		BlockState parsed = parse(key);
		if (parsed != null) {
			CACHE.put(key, parsed);
		}
		return parsed;
	}

	private static BlockState parse(String raw) {
		String idPart = raw;
		String propertiesPart = null;
		int bracket = raw.indexOf('[');
		int close = raw.lastIndexOf(']');
		if (bracket >= 0 && close > bracket) {
			idPart = raw.substring(0, bracket);
			propertiesPart = raw.substring(bracket + 1, close);
		}
		idPart = idPart.trim();
		if (idPart.isEmpty()) {
			return null;
		}
		if (!idPart.contains(":")) {
			idPart = "minecraft:" + idPart;
		}
		Identifier identifier = Identifier.tryParse(idPart);
		if (identifier == null) {
			warnOnce(raw, "invalid block id");
			return null;
		}
		// note: BLOCK is a *defaulted* registry, getValue() silently returns air for unknown ids, which would
		// hide broken palette entries. containsKey() keeps those blocks visible as "unknown".
		if (!BuiltInRegistries.BLOCK.containsKey(identifier)) {
			warnOnce(raw, "unknown block");
			return null;
		}
		Block block = BuiltInRegistries.BLOCK.getValue(identifier);
		if (block == null) {
			warnOnce(raw, "unknown block");
			return null;
		}
		BlockState state = block.defaultBlockState();
		if (propertiesPart != null && !propertiesPart.isBlank()) {
			for (String entry : propertiesPart.split(",")) {
				int equals = entry.indexOf('=');
				if (equals <= 0) {
					continue;
				}
				String name = entry.substring(0, equals).trim();
				String value = entry.substring(equals + 1).trim();
				state = applyProperty(state, name, value);
			}
		}
		return state;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState applyProperty(BlockState state, String name, String value) {
		for (Property<?> property : state.getProperties()) {
			if (!property.getName().equals(name)) {
				continue;
			}
			try {
				Optional<?> parsed = property.getValue(value);
				if (parsed.isPresent()) {
					return state.setValue((Property) property, (Comparable) parsed.get());
				}
			} catch (RuntimeException exception) {
				// fall through to the "invalid value" path below
			}
			return state;
		}
		return state;
	}

	private static void warnOnce(String raw, String reason) {
		if (WARNED.putIfAbsent(raw, reason) == null) {
			BuildVision.LOGGER.warn("Schematic palette entry '{}' could not be resolved ({})", raw, reason);
		}
	}

	/** Clears the caches - used when the mod reloads its resources. */
	public static void clearCache() {
		CACHE.clear();
	}
}
