package com.nort8985.buildvision.config;

import com.nort8985.buildvision.render.RenderMode;
import com.nort8985.buildvision.schematic.BlockStatus;

/**
 * Plain data holder for every user tweakable option. Serialised as JSON by {@link ConfigManager}.
 *
 * <p>Every field is public and has a sane default so an old config file keeps working after an update
 * (missing fields simply keep the default value).
 */
public final class BuildVisionConfig {
	// ---- ghost rendering -------------------------------------------------
	/** 0.05 - 1.0, global ghost block opacity. */
	public float ghostAlpha = 0.45F;
	/** 0 - 1, how strongly the status colour tints the block texture. */
	public float tintStrength = 0.65F;
	public RenderMode renderMode = RenderMode.TINTED;
	/** Maximum distance (in blocks) at which ghost blocks are drawn. */
	public int renderDistance = 96;
	/** Hard per frame budget so huge schematics can never tank the frame rate. */
	public int maxBlocksPerFrame = 6000;
	public boolean renderEnabled = true;
	public boolean hideCorrectBlocks = false;

	// ---- status colours (0xRRGGBB) ---------------------------------------
	public int colorMissing = 0x7FD8FF;
	public int colorCorrect = 0x35D96B;
	public int colorWrong = 0xFF4D4D;
	public int colorUnknown = 0xFFD24A;

	// ---- highlight / helper ----------------------------------------------
	public boolean highlightEnabled = true;
	public int colorHighlight = 0xFFF2A0;
	public boolean showTargetDistance = true;
	/** Radius (blocks) searched for the next block to place. */
	public int helperRadius = 24;

	// ---- overlay ---------------------------------------------------------
	public boolean overlayEnabled = true;
	public boolean overlayCompact = false;
	public int overlayX = 6;
	public int overlayY = 6;
	public int overlayMaterialLines = 3;

	// ---- placement -------------------------------------------------------
	public boolean snapToGrid = true;
	public int gridSize = 4;

	// ---- scanning --------------------------------------------------------
	/** Blocks compared against the world per client tick. */
	public int scanBudgetPerTick = 8192;

	// ---- files -----------------------------------------------------------
	public String schematicFolder = "schematics";

	// ------------------------------------------------------------------ session restore
	/** Absolute path of the last loaded schematic, empty when nothing should be restored. */
	public String lastSchematic = "";
	public int lastOriginX;
	public int lastOriginY;
	public int lastOriginZ;
	public int lastRotation;
	public String lastMirror = "none";
	public boolean chatFeedback = true;

	public int colorFor(BlockStatus status) {
		return switch (status) {
			case CORRECT -> this.colorCorrect;
			case WRONG_BLOCK, WRONG_STATE -> this.colorWrong;
			case MISSING -> this.colorMissing;
			case UNKNOWN -> this.colorUnknown;
		};
	}

	/** Clamps every value into a sane range; called after loading and before saving. */
	public void sanitise() {
		this.ghostAlpha = clamp(this.ghostAlpha, 0.05F, 1.0F);
		this.tintStrength = clamp(this.tintStrength, 0.0F, 1.0F);
		this.renderDistance = clamp(this.renderDistance, 8, 512);
		this.maxBlocksPerFrame = clamp(this.maxBlocksPerFrame, 256, 200_000);
		this.helperRadius = clamp(this.helperRadius, 4, 128);
		this.overlayX = clamp(this.overlayX, 0, 4096);
		this.overlayY = clamp(this.overlayY, 0, 4096);
		this.overlayMaterialLines = clamp(this.overlayMaterialLines, 0, 12);
		this.gridSize = clamp(this.gridSize, 1, 64);
		this.scanBudgetPerTick = clamp(this.scanBudgetPerTick, 256, 262_144);
		if (this.renderMode == null) {
			this.renderMode = RenderMode.TINTED;
		}
		if (this.schematicFolder == null || this.schematicFolder.isBlank()) {
			this.schematicFolder = "schematics";
		}
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}
}
