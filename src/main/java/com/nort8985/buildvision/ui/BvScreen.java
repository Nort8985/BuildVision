package com.nort8985.buildvision.ui;

import com.nort8985.buildvision.BuildVisionClient;
import com.nort8985.buildvision.util.Guard;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Shared look and feel for every BuildVision screen: a translucent dark panel with a cyan accent line,
 * flat buttons and a consistent title/subtitle layout.
 */
public abstract class BvScreen extends Screen {
	protected static final int ACCENT = 0xFF3BA7D8;
	protected static final int TEXT = 0xFFE8E8E8;
	protected static final int TEXT_DIM = 0xFF9AA5AD;
	protected static final int PANEL = 0xE0101418;
	protected static final int PANEL_BORDER = 0xFF1E2A33;
	protected static final int ROW = 22;

	protected final Screen parent;
	protected int panelX;
	protected int panelY;
	protected int panelWidth;
	protected int panelHeight;

	protected BvScreen(Component title, Screen parent) {
		super(title);
		this.parent = parent;
	}

	protected BuildVisionClient client() {
		return BuildVisionClient.get();
	}

	protected int preferredWidth() {
		return 380;
	}

	protected int preferredHeight() {
		return 250;
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(this.width - 20, preferredWidth());
		this.panelHeight = Math.min(this.height - 20, preferredHeight());
		this.panelX = (this.width - this.panelWidth) / 2;
		this.panelY = (this.height - this.panelHeight) / 2;
	}

	protected void drawPanel(GuiGraphics graphics) {
		graphics.fill(this.panelX, this.panelY, this.panelX + this.panelWidth, this.panelY + this.panelHeight, PANEL);
		graphics.fill(this.panelX, this.panelY, this.panelX + this.panelWidth, this.panelY + 1, ACCENT);
		graphics.renderOutline(this.panelX, this.panelY, this.panelWidth, this.panelHeight, PANEL_BORDER);
	}

	protected void drawTitle(GuiGraphics graphics, Component subtitle) {
		graphics.drawCenteredString(this.font, this.title, this.panelX + this.panelWidth / 2, this.panelY + 8, ACCENT);
		if (subtitle != null) {
			graphics.drawCenteredString(this.font, subtitle, this.panelX + this.panelWidth / 2, this.panelY + 20, TEXT_DIM);
		}
	}

	protected Button addButton(int x, int y, int width, int height, Component label, Button.OnPress press) {
		return this.addRenderableWidget(Button.builder(label, press).pos(x, y).size(width, height).build());
	}

	protected Button addButton(int x, int y, int width, int height, Component label, Component tooltip,
			Button.OnPress press) {
		return this.addRenderableWidget(Button.builder(label, press).pos(x, y).size(width, height)
				.tooltip(Tooltip.create(tooltip)).build());
	}

	protected int contentX() {
		return this.panelX + 12;
	}

	protected int contentWidth() {
		return this.panelWidth - 24;
	}

	/**
	 * Draws the dimmed backdrop and the panel. Deliberately does <b>not</b> call {@code super.renderBackground}:
	 * since 1.21.9 that method blurs the world, and a second blur in the same frame throws
	 * {@code Can only blur once per frame}. Our screens do not need the blur at all, so skipping it removes that
	 * whole failure mode while staying visually consistent.
	 */
	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.renderTransparentBackground(graphics);
		this.drawPanel(graphics);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		try {
			// runs the background (and therefore the panel) once, then the widgets
			super.render(graphics, mouseX, mouseY, partialTick);
		} catch (Throwable throwable) {
			// never let a broken screen take the whole interface with it
			Guard.report("screen " + this.getClass().getSimpleName(), throwable);
			if (this.minecraft != null) {
				this.minecraft.setScreen(null);
			}
		}
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreen(this.parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
