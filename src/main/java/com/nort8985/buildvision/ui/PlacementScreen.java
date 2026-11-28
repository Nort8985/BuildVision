package com.nort8985.buildvision.ui;

import com.nort8985.buildvision.placement.MirrorAxis;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Move, rotate, mirror, re-anchor, snap and reset the active schematic.
 */
public final class PlacementScreen extends BvScreen {
	public PlacementScreen(Screen parent) {
		super(Component.translatable("buildvision.screen.placement.title"), parent);
	}

	@Override
	protected int preferredHeight() {
		return 250;
	}

	@Override
	protected void init() {
		super.init();
		int step = 22;
		int small = 26;
		int x = this.contentX();
		int y = this.panelY + 78;

		addButton(x, y, 40, 18, Component.literal("-X"), button -> move(-1, 0, 0));
		addButton(x + 44, y, 40, 18, Component.literal("+X"), button -> move(1, 0, 0));
		addButton(x + 96, y, 40, 18, Component.literal("-Y"), button -> move(0, -1, 0));
		addButton(x + 140, y, 40, 18, Component.literal("+Y"), button -> move(0, 1, 0));
		addButton(x + 192, y, 40, 18, Component.literal("-Z"), button -> move(0, 0, -1));
		addButton(x + 236, y, 40, 18, Component.literal("+Z"), button -> move(0, 0, 1));

		y += step;
		int half = (this.contentWidth() - 6) / 2;
		addButton(x, y, half, 18, Component.translatable("buildvision.button.rotate_cw"),
				button -> this.client().placementManager().rotate(true));
		addButton(x + half + 6, y, half, 18, Component.translatable("buildvision.button.rotate_ccw"),
				button -> this.client().placementManager().rotate(false));

		y += step;
		addButton(x, y, half, 18, Component.translatable("buildvision.button.mirror"),
				button -> this.client().placementManager().cycleMirror());
		addButton(x + half + 6, y, half, 18, Component.translatable("buildvision.button.snap"),
				button -> this.client().placementManager().snapToGrid(this.client().config().gridSize));

		y += step;
		addButton(x, y, half, 18, Component.translatable("buildvision.button.anchor"),
				Component.translatable("buildvision.button.anchor.tooltip"), button -> {
					if (this.minecraft != null && this.minecraft.player != null) {
						this.client().placementManager().anchorTo(this.minecraft.player.blockPosition().above(1));
					}
				});
		addButton(x + half + 6, y, half, 18, Component.translatable("buildvision.button.reset"),
				button -> {
					if (this.minecraft != null && this.minecraft.player != null) {
						this.client().placementManager().reset(this.minecraft.player.blockPosition().above(1));
					}
				});

		y += step;
		addButton(x, y, this.contentWidth(), 18, Component.translatable("buildvision.button.back"), button -> onClose());
	}

	private void move(int dx, int dy, int dz) {
		this.client().placementManager().moveBy(dx, dy, dz);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		drawTitle(graphics, Component.translatable("buildvision.screen.placement.subtitle"));
		SchematicPlacement placement = this.client().placementManager().placement();
		if (placement == null) {
			graphics.drawString(this.font, Component.translatable("buildvision.message.no_placement"),
					this.contentX(), this.panelY + 40, TEXT_DIM);
			return;
		}
		int x = this.contentX();
		int y = this.panelY + 34;
		graphics.drawString(this.font, Text.tr("buildvision.label.origin", placement.minX(), placement.minY(), placement.minZ()),
				x, y, TEXT);
		graphics.drawString(this.font, Text.tr("buildvision.label.rotation", placement.rotationDegrees(),
				placement.mirrorOrDefault().displayName().getString()), x, y + 12, TEXT_DIM);
		graphics.drawString(this.font, Text.tr("buildvision.label.size", Text.size(placement.sizeX(), placement.sizeY(),
				placement.sizeZ())), x, y + 24, TEXT_DIM);
		graphics.drawString(this.font, Text.tr("buildvision.label.grid", this.client().config().gridSize), x, y + 36, TEXT_DIM);
		MirrorAxis mirror = placement.mirrorOrDefault();
		graphics.drawString(this.font, Text.tr("buildvision.label.mirror_state", mirror.displayName().getString()),
				x, y + 48, TEXT_DIM);
	}
}
