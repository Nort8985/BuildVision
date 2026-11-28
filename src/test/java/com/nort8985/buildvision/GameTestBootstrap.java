package com.nort8985.buildvision;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/**
 * Boots the vanilla registries so block states can be created in plain JVM tests (no client, no window).
 * This is the standard way to unit test code that touches {@code BuiltInRegistries}.
 */
public final class GameTestBootstrap {
	private static boolean booted;

	private GameTestBootstrap() {
	}

	public static synchronized void boot() {
		if (booted) {
			return;
		}
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		booted = true;
	}
}
