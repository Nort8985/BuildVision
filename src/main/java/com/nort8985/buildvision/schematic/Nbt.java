package com.nort8985.buildvision.schematic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/**
 * Thin, null safe helpers around Minecraft's NBT API (1.21.11 uses {@code Optional} based getters).
 * Keeping every NBT access in one file means a Minecraft update only ever touches this class.
 */
public final class Nbt {
	private Nbt() {
	}

	public static int getInt(CompoundTag tag, String key, int fallback) {
		return tag.getIntOr(key, fallback);
	}

	public static int getInt(CompoundTag tag, String key) {
		return getInt(tag, key, 0);
	}

	/** Tries several keys, returns the first present one. */
	public static int getIntAny(CompoundTag tag, int fallback, String... keys) {
		for (String key : keys) {
			if (tag.contains(key)) {
				return tag.getIntOr(key, fallback);
			}
		}
		return fallback;
	}

	public static short getShort(CompoundTag tag, String key, short fallback) {
		return tag.getShortOr(key, fallback);
	}

	public static long getLong(CompoundTag tag, String key, long fallback) {
		return tag.getLongOr(key, fallback);
	}

	public static String getString(CompoundTag tag, String key, String fallback) {
		return tag.getStringOr(key, fallback);
	}

	public static int[] getIntArray(CompoundTag tag, String key) {
		return tag.getIntArray(key).orElse(null);
	}

	public static byte[] getByteArray(CompoundTag tag, String key) {
		return tag.getByteArray(key).orElse(null);
	}

	public static long[] getLongArray(CompoundTag tag, String key) {
		return tag.getLongArray(key).orElse(null);
	}

	public static CompoundTag getCompound(CompoundTag tag, String key) {
		return tag.getCompoundOrEmpty(key);
	}

	public static ListTag getList(CompoundTag tag, String key) {
		return tag.getListOrEmpty(key);
	}

	public static boolean has(CompoundTag tag, String key) {
		return tag.contains(key);
	}

	/** Width/Height/Length style dimension read that accepts byte, short and int tags. */
	public static int getDimension(CompoundTag tag, String key) throws SchematicLoadException {
		if (!tag.contains(key)) {
			throw new SchematicLoadException("Schematic is missing the '" + key + "' dimension");
		}
		int value = tag.getIntOr(key, Integer.MIN_VALUE);
		if (value == Integer.MIN_VALUE) {
			value = tag.getShortOr(key, Short.MIN_VALUE);
		}
		if (value <= 0) {
			throw new SchematicLoadException("Schematic has an invalid '" + key + "': " + value);
		}
		return value;
	}
}
