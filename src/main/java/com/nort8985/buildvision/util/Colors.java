package com.nort8985.buildvision.util;

/**
 * Small ARGB helper collection (no dependency on the client in order to stay unit testable).
 */
public final class Colors {
	private Colors() {
	}

	public static int argb(int a, int r, int g, int b) {
		return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	/** Forces full opacity on an 0xRRGGBB colour: GUI drawing treats a zero alpha byte as transparent. */
	public static int opaque(int rgb) {
		return 0xFF000000 | (rgb & 0xFFFFFF);
	}

	public static int alpha(int argb) {
		return (argb >>> 24) & 0xFF;
	}

	public static int red(int argb) {
		return (argb >>> 16) & 0xFF;
	}

	public static int green(int argb) {
		return (argb >>> 8) & 0xFF;
	}

	public static int blue(int argb) {
		return argb & 0xFF;
	}

	public static int withAlpha(int rgb, float alpha) {
		return argb((int) (alpha * 255.0F), red(rgb), green(rgb), blue(rgb));
	}

	public static int withAlpha(int rgb, int alpha) {
		return argb(alpha, red(rgb), green(rgb), blue(rgb));
	}

	public static int multiplyAlpha(int argb, float factor) {
		int a = Math.max(0, Math.min(255, (int) (alpha(argb) * factor)));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	public static int modulate(int rgb, int tint, float strength) {
		float inv = 1.0F - strength;
		int r = (int) (red(rgb) * (inv + strength * red(tint) / 255.0F));
		int g = (int) (green(rgb) * (inv + strength * green(tint) / 255.0F));
		int b = (int) (blue(rgb) * (inv + strength * blue(tint) / 255.0F));
		return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	public static int lerp(int from, int to, float delta) {
		float d = Math.max(0.0F, Math.min(1.0F, delta));
		int a = (int) (alpha(from) + (alpha(to) - alpha(from)) * d);
		int r = (int) (red(from) + (red(to) - red(from)) * d);
		int g = (int) (green(from) + (green(to) - green(from)) * d);
		int b = (int) (blue(from) + (blue(to) - blue(from)) * d);
		return argb(a, r, g, b);
	}

	/** Parses {@code #RRGGBB}, {@code RRGGBB} or {@code 0xRRGGBB}; returns {@code fallback} on bad input. */
	public static int parse(String value, int fallback) {
		if (value == null) {
			return fallback;
		}
		String text = value.trim();
		if (text.startsWith("#")) {
			text = text.substring(1);
		} else if (text.startsWith("0x") || text.startsWith("0X")) {
			text = text.substring(2);
		}
		try {
			return (int) (Long.parseLong(text, 16) & 0xFFFFFFL);
		} catch (NumberFormatException exception) {
			return fallback;
		}
	}

	/** Drops the alpha channel (used when a colour has to be written into a config file). */
	public static int hexToRgb(int argb) {
		return argb & 0xFFFFFF;
	}

	public static String toHex(int rgb) {
		return String.format("#%06X", rgb & 0xFFFFFF);
	}

	private static int clamp(int value) {
		return Math.max(0, Math.min(255, value));
	}
}
