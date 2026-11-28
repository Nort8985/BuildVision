package com.nort8985.buildvision.util;

import java.util.HashMap;
import java.util.Map;

import com.nort8985.buildvision.BuildVision;

/**
 * Last line of defence around code that runs inside the game's frame.
 *
 * <p>A single exception thrown from a HUD element, a world render callback or a screen leaves Minecraft's GUI in a
 * broken state (the interface simply stops drawing until the game is restarted). Every entry point that the game
 * calls per frame therefore runs through {@link #run(String, Runnable)}, which logs the full stack trace once and
 * keeps the game alive instead of silently killing the interface.
 */
public final class Guard {
	/** Do not flood the log when the same place fails every frame. */
	private static final long COOLDOWN_MS = 5_000L;

	private static final Map<String, Long> LAST_REPORT = new HashMap<>();

	private Guard() {
	}

	public static void run(String where, Runnable body) {
		try {
			body.run();
		} catch (Throwable throwable) {
			report(where, throwable);
		}
	}

	public static void report(String where, Throwable throwable) {
		long now = System.currentTimeMillis();
		Long last = LAST_REPORT.get(where);
		if (last != null && now - last < COOLDOWN_MS) {
			return;
		}
		LAST_REPORT.put(where, now);
		BuildVision.LOGGER.error("BuildVision: error in {} - the game was kept running, please attach this log to a bug report",
				where, throwable);
	}
}
