package com.nort8985.buildvision.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Component helpers. All player facing strings are translation keys so the mod can be localised.
 */
public final class Text {
	private Text() {
	}

	public static MutableComponent tr(String key, Object... args) {
		return Component.translatable(key, args);
	}

	public static MutableComponent lit(String text) {
		return Component.literal(text);
	}

	public static MutableComponent colored(MutableComponent component, ChatFormatting formatting) {
		return component.withStyle(formatting);
	}

	/** Formats a byte size in a human readable way. */
	public static String bytes(long size) {
		if (size < 1024L) {
			return size + " B";
		}
		if (size < 1024L * 1024L) {
			return String.format("%.1f KiB", size / 1024.0D);
		}
		return String.format("%.1f MiB", size / (1024.0D * 1024.0D));
	}

	/** Formats a horizontal size triple, e.g. {@code 12 x 7 x 34}. */
	public static String size(int x, int y, int z) {
		return x + " x " + y + " x " + z;
	}

	public static String percent(int correct, int total) {
		if (total <= 0) {
			return "100%";
		}
		return String.format("%.1f%%", 100.0D * correct / total);
	}
}
