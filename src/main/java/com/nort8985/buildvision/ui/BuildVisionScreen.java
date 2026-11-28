package com.nort8985.buildvision.ui;

import com.nort8985.buildvision.compare.ProgressStats;
import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.util.Colors;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Main menu: entry point to loading, the schematic list, positioning, display settings and the material list,
 * plus a compact summary of the current build.
 */
public final class BuildVisionScreen extends BvScreen {
	public BuildVisionScreen(Screen parent) {
		super(Component.translatable("buildvision.screen.main.title"), parent);
	}

	@Override
	protected int preferredHeight() {
		return 268;
	}

	@Override
	protected void init() {
		super.init();
		int buttonWidth = (this.contentWidth() - 6) / 2;
		int left = this.contentX();
		int right = left + buttonWidth + 6;
		int y = this.panelY + this.panelHeight - 96;

		addButton(left, y, buttonWidth, 20, Component.translatable("buildvision.button.load"),
				Component.translatable("buildvision.button.load.tooltip"), button -> open(new SchematicBrowserScreen(this)));
		addButton(right, y, buttonWidth, 20, Component.translatable("buildvision.button.list"),
				button -> open(new SchematicListScreen(this)));
		y += 24;
		addButton(left, y, buttonWidth, 20, Component.translatable("buildvision.button.placement"),
				button -> open(new PlacementScreen(this)));
		addButton(right, y, buttonWidth, 20, Component.translatable("buildvision.button.settings"),
				button -> open(new SettingsScreen(this)));
		y += 24;
		addButton(left, y, buttonWidth, 20, Component.translatable("buildvision.button.materials"),
				button -> open(new MaterialListScreen(this)));
		BuildVisionConfig config = this.client().config();
		addButton(right, y, buttonWidth, 20,
				Component.translatable(config.renderEnabled ? "buildvision.button.hide" : "buildvision.button.show"),
				button -> {
					config.renderEnabled = !config.renderEnabled;
					this.client().configManager().save();
					this.clearWidgets();
					this.init();
				});
		y += 24;
		addButton(left, y, buttonWidth, 20, Component.translatable("buildvision.button.reset"),
				button -> {
					if (this.minecraft != null && this.minecraft.player != null) {
						this.client().placementManager().reset(this.minecraft.player.blockPosition().above(1));
					}
				});
		addButton(right, y, buttonWidth, 20, Component.translatable("buildvision.button.close"), button -> onClose());
	}

	private void open(Screen screen) {
		if (this.minecraft != null) {
			this.minecraft.setScreen(screen);
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		drawTitle(graphics, Component.translatable("buildvision.screen.main.subtitle"));

		SchematicPlacement placement = this.client().placementManager().placement();
		int x = this.contentX();
		int y = this.panelY + 36;
		if (placement == null) {
			graphics.drawString(this.font, Component.translatable("buildvision.message.no_schematics"), x, y, TEXT_DIM);
			graphics.drawString(this.font, Text.tr("buildvision.screen.main.hint"), x, y + 12, TEXT_DIM);
			return;
		}
		ProgressStats stats = this.client().progressTracker().stats();
		graphics.drawString(this.font, Component.literal(placement.schematic().name()), x, y, TEXT);
		graphics.drawString(this.font, Component.literal(placement.schematic().formatName() + "  "
				+ Text.size(placement.sizeX(), placement.sizeY(), placement.sizeZ())), x, y + 12, TEXT_DIM);
		graphics.drawString(this.font, Text.tr("buildvision.label.blocks", placement.schematic().blockCount()), x, y + 24, TEXT_DIM);
		graphics.drawString(this.font, Text.tr("buildvision.label.rotation",
				placement.rotationDegrees(), placement.mirrorOrDefault().displayName().getString()), x, y + 36, TEXT_DIM);

		int barX = x;
		int barY = y + 52;
		int barWidth = this.contentWidth();
		graphics.fill(barX, barY, barX + barWidth, barY + 6, 0xFF2A3138);
		graphics.fill(barX, barY, barX + (int) (barWidth * stats.percent() / 100.0F), barY + 6,
				Colors.opaque(this.client().config().colorCorrect));
		graphics.drawString(this.font, Text.tr("buildvision.label.progress", String.format("%.1f", stats.percent()),
				stats.placed(), stats.total()), x, barY + 10, TEXT);
		graphics.drawString(this.font, Text.tr("buildvision.label.missing", stats.missing(), stats.wrong(), stats.unknown()),
				x, barY + 22, TEXT_DIM);
	}
}
