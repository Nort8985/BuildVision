package com.nort8985.buildvision;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BuildVisionClient implements ClientModInitializer {
	public static final String MOD_ID = "buildvision";
	public static final Logger LOGGER = LoggerFactory.getLogger("BuildVision");

	@Override
	public void onInitializeClient() {
		LOGGER.info("BuildVision initialising");
	}
}
