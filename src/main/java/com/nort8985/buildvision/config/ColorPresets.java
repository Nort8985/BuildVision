package com.nort8985.buildvision.config;

/**
 * The palette offered by the colour picker. Keeping colours as plain 0xRRGGBB ints makes them easy to edit by
 * hand in {@code config/buildvision.json} as well.
 */
public final class ColorPresets {
	private static final int[] PRESETS = {
			0x7FD8FF, 0x35D96B, 0xFF4D4D, 0xFFD24A, 0xB388FF, 0x00E5C0,
			0x4D8CFF, 0xFF9D3B, 0xFF6B9D, 0xA0FF4D, 0xE8E8E8, 0x46E3FF
	};

	private ColorPresets() {
	}

	/** @return the next preset after {@code current}, wrapping around. */
	public static int next(int current) {
		int index = 0;
		for (int i = 0; i < PRESETS.length; i++) {
			if (PRESETS[i] == (current & 0xFFFFFF)) {
				index = i + 1;
				break;
			}
		}
		return PRESETS[index % PRESETS.length];
	}

	public static int[] all() {
		return PRESETS.clone();
	}

	public static int previous(int current) {
		int index = PRESETS.length - 1;
		for (int i = 0; i < PRESETS.length; i++) {
			if (PRESETS[i] == (current & 0xFFFFFF)) {
				index = i - 1;
				break;
			}
		}
		return PRESETS[(index + PRESETS.length) % PRESETS.length];
	}
}
