package com.nort8985.buildvision.ui;

import java.util.List;

import com.nort8985.buildvision.BuildVisionClient;
import com.nort8985.buildvision.compare.ProgressStats;
import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.helper.MaterialEntry;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.util.Colors;
import com.nort8985.buildvision.util.Text;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The in-game information overlay: schematic name, dimensions, block counts, live completion percentage,
 * the next block to place and the most needed materials.
 *
 * <p>Registered as a HUD element (the 1.21.11 replacement for the removed HUD render callback), so it is drawn
 * with the rest of the HUD and respects F1 (hide GUI).
 */
public final class BuildOverlay implements HudElement {
	private static final int PADDING = 5;
	private static final int LINE_HEIGHT = 10;
	private static final int BACKGROUND = 0xC0101418;
	private static final int ACCENT = 0xFF3BA7D8;
	private static final int TEXT = 0xFFE8E8E8;
	private static final int TEXT_DIM = 0xFF9AA5AD;

	private final BuildVisionClient client;

	public BuildOverlay(BuildVisionClient client) {
		this.client = client;
	}

	@Override
	public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		BuildVisionConfig config = this.client.config();
		if (!config.overlayEnabled) {
			return;
		}
		SchematicPlacement placement = this.client.placementManager().placement();
		if (placement == null) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		Font font = minecraft.font;
		ProgressStats stats = this.client.progressTracker().stats();

		int x = config.overlayX + PADDING;
		int y = config.overlayY + PADDING;
		int maxWidth = 210;

		boolean compact = config.overlayCompact;
		String title = "BuildVision  " + placement.schematic().name();
		String sizeLine = Text.size(placement.sizeX(), placement.sizeY(), placement.sizeZ()) + "   "
				+ placement.schematic().blockCount() + " blocks";
		String progressLine = (compact ? "" : Text.tr("buildvision.overlay.progress").getString() + " ")
				+ String.format("%.1f%%", stats.percent());
		String countLine = Text.tr("buildvision.overlay.counts", stats.placed(), stats.wrong(), stats.remaining()).getString();

		int lines = compact ? 3 : 4;
		List<MaterialEntry> materials = !compact && config.overlayMaterialLines > 0
				? this.client.buildHelper().materials(minecraft.player, config.overlayMaterialLines)
				: List.of();
		boolean hasTarget = !compact && config.showTargetDistance && this.client.buildHelper().hasTarget();
		boolean scanning = stats.unknown() > 0 && stats.total() > 0;
		int extra = materials.size() + (hasTarget ? 1 : 0) + (scanning ? 1 : 0);
		int barWidth = Math.min(maxWidth, Math.max(font.width(title), Math.max(font.width(sizeLine), font.width(countLine))));
		int panelWidth = Math.max(barWidth, 150) + PADDING * 2;
		int panelHeight = (lines + extra) * LINE_HEIGHT + 10 + PADDING * 2;

		graphics.fill(config.overlayX, config.overlayY, config.overlayX + panelWidth, config.overlayY + panelHeight, BACKGROUND);
		graphics.fill(config.overlayX, config.overlayY, config.overlayX + panelWidth, config.overlayY + 1, ACCENT);

		int lineY = y;
		graphics.drawString(font, title, x, lineY, ACCENT);
		lineY += LINE_HEIGHT;
		if (!compact) {
			graphics.drawString(font, sizeLine, x, lineY, TEXT_DIM);
			lineY += LINE_HEIGHT;
		}
		graphics.drawString(font, progressLine, x, lineY, TEXT);
		lineY += LINE_HEIGHT;

		// progress bar
		int barY = lineY + 1;
		int barX = x;
		int width = Math.max(60, barWidth);
		graphics.fill(barX, barY, barX + width, barY + 4, 0xFF2A3138);
		int filled = (int) (width * Math.min(1.0F, stats.percent() / 100.0F));
		graphics.fill(barX, barY, barX + filled, barY + 4, Colors.opaque(config.colorCorrect));
		lineY += 8;

		graphics.drawString(font, countLine, x, lineY, TEXT_DIM);
		lineY += LINE_HEIGHT;

		if (hasTarget) {
			String target = Text.tr("buildvision.overlay.next",
					this.client.buildHelper().targetState().getBlock().getName(),
					String.format("%.1f", this.client.buildHelper().targetDistance())).getString();
			graphics.drawString(font, target, x, lineY, Colors.opaque(config.colorFor(this.client.buildHelper().targetStatus())));
			lineY += LINE_HEIGHT;
		}
		if (scanning) {
			graphics.drawString(font, Text.tr("buildvision.overlay.scanning").getString(), x, lineY, Colors.opaque(config.colorUnknown));
			lineY += LINE_HEIGHT;
		}
		if (!materials.isEmpty()) {
			graphics.drawString(font, Text.tr("buildvision.overlay.materials").getString(), x, lineY, TEXT_DIM);
			lineY += LINE_HEIGHT;
			for (MaterialEntry entry : materials) {
				String row = "  " + entry.needed() + "x " + entry.displayName().getString();
				graphics.drawString(font, row, x, lineY, entry.missing() == 0 ? Colors.opaque(config.colorCorrect) : TEXT);
				lineY += LINE_HEIGHT;
			}
		}
	}
}
