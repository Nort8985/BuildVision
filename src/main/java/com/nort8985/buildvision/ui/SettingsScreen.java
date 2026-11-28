package com.nort8985.buildvision.ui;

import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.render.RenderMode;
import com.nort8985.buildvision.schematic.BlockStatus;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Display and performance settings. Numeric options use clickable steppers instead of text fields so the whole
 * screen stays usable with a mouse only, and every change is written to the config file immediately.
 */
public final class SettingsScreen extends BvScreen {
	private static final float ALPHA_STEP = 0.05F;
	private static final float TINT_STEP = 0.05F;

	public SettingsScreen(Screen parent) {
		super(Component.translatable("buildvision.screen.settings.title"), parent);
	}

	@Override
	protected int preferredHeight() {
		return 268;
	}

	@Override
	protected void init() {
		super.init();
		BuildVisionConfig config = this.client().config();
		int x = this.contentX();
		int y = this.panelY + 32;
		int width = this.contentWidth();
		int labelWidth = width - 96;
		int rowHeight = 20;

		stepper(x, y, labelWidth, Component.translatable("buildvision.setting.alpha",
				Math.round(config.ghostAlpha * 100.0F)), () -> config.ghostAlpha = clamp(config.ghostAlpha - ALPHA_STEP),
				() -> config.ghostAlpha = clamp(config.ghostAlpha + ALPHA_STEP));
		y += rowHeight;
		stepper(x, y, labelWidth, Component.translatable("buildvision.setting.tint",
				Math.round(config.tintStrength * 100.0F)), () -> config.tintStrength = clamp(config.tintStrength - TINT_STEP),
				() -> config.tintStrength = clamp(config.tintStrength + TINT_STEP));
		y += rowHeight;
		stepper(x, y, labelWidth, Component.translatable("buildvision.setting.distance", config.renderDistance),
				() -> config.renderDistance = Math.max(8, config.renderDistance - 8),
				() -> config.renderDistance = Math.min(512, config.renderDistance + 8));
		y += rowHeight;
		stepper(x, y, labelWidth, Component.translatable("buildvision.setting.budget", config.maxBlocksPerFrame),
				() -> config.maxBlocksPerFrame = Math.max(500, config.maxBlocksPerFrame - 2000),
				() -> config.maxBlocksPerFrame = Math.min(200000, config.maxBlocksPerFrame + 2000));
		y += rowHeight;
		stepper(x, y, labelWidth, Component.translatable("buildvision.setting.grid", config.gridSize),
				() -> config.gridSize = Math.max(1, config.gridSize - 1),
				() -> config.gridSize = Math.min(64, config.gridSize + 1));
		y += rowHeight;

		toggle(x, y, width, Component.translatable("buildvision.setting.mode", config.renderMode.displayName()),
				() -> config.renderMode = config.renderMode.next());
		y += rowHeight;
		toggle(x, y, width, Component.translatable("buildvision.setting.hide_correct", onOff(config.hideCorrectBlocks)),
				() -> config.hideCorrectBlocks = !config.hideCorrectBlocks);
		y += rowHeight;
		toggle(x, y, width, Component.translatable("buildvision.setting.highlight", onOff(config.highlightEnabled)),
				() -> config.highlightEnabled = !config.highlightEnabled);
		y += rowHeight;
		toggle(x, y, width, Component.translatable("buildvision.setting.overlay", onOff(config.overlayEnabled)),
				() -> config.overlayEnabled = !config.overlayEnabled);
		y += rowHeight;
		toggle(x, y, width, Component.translatable("buildvision.setting.distance_label",
				onOff(config.showTargetDistance)), () -> config.showTargetDistance = !config.showTargetDistance);

		int bottom = this.panelY + this.panelHeight - 22;
		int third = (width - 12) / 3;
		addButton(x, bottom, third, 18, Component.translatable("buildvision.button.filters"),
				button -> this.minecraft.setScreen(new FilterScreen(this)));
		addButton(x + third + 6, bottom, third, 18, Component.translatable("buildvision.button.colors"),
				button -> this.minecraft.setScreen(new ColorScreen(this)));
		addButton(x + (third + 6) * 2, bottom, third, 18, Component.translatable("buildvision.button.back"),
				button -> onClose());
	}

	private void stepper(int x, int y, int width, Component label, Runnable decrease, Runnable increase) {
		addButton(x + width, y, 18, 18, Component.literal("-"), button -> {
			decrease.run();
			commit();
		});
		addButton(x + width + 24, y, 18, 18, Component.literal("+"), button -> {
			increase.run();
			commit();
		});
	}

	private void toggle(int x, int y, int width, Component label, Runnable action) {
		addButton(x, y, width, 18, label, button -> {
			action.run();
			commit();
		});
	}

	private void commit() {
		this.client().configManager().save();
		this.client().notifyConfigChanged();
		rebuild();
	}

	private void rebuild() {
		this.clearWidgets();
		this.init();
	}

	private static Component onOff(boolean value) {
		return Component.translatable(value ? "buildvision.value.on" : "buildvision.value.off");
	}

	private static float clamp(float value) {
		return Math.max(0.05F, Math.min(1.0F, Math.round(value * 100.0F) / 100.0F));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		drawTitle(graphics, Component.translatable("buildvision.screen.settings.subtitle"));
	}

	/** Status visibility toggles (session only, not persisted). */
	static final class FilterScreen extends BvScreen {
		private final Screen settingsParent;

		FilterScreen(Screen parent) {
			super(Component.translatable("buildvision.screen.filters.title"), parent);
			this.settingsParent = parent;
		}

		@Override
		protected int preferredHeight() {
			return 200;
		}

		@Override
		protected void init() {
			super.init();
			int x = this.contentX();
			int y = this.panelY + 34;
			for (BlockStatus status : BlockStatus.values()) {
				boolean visible = this.client().renderFilter().isStatusVisible(status);
				addButton(x, y, this.contentWidth(), 18,
						Text.tr("buildvision.filter.row", Component.translatable(blockStatusKey(status)),
								Component.translatable(visible ? "buildvision.value.shown" : "buildvision.value.hidden")),
						button -> {
							this.client().renderFilter().toggleStatus(status);
							rebuild();
						});
				y += 22;
			}
			addButton(x, y, this.contentWidth(), 18, Component.translatable("buildvision.button.clear_block_filter"),
					button -> {
						this.client().renderFilter().clearBlocks();
						rebuild();
					});
			addButton(x, y + 22, this.contentWidth(), 18, Component.translatable("buildvision.button.back"),
					button -> this.minecraft.setScreen(this.settingsParent));
		}

		private void rebuild() {
			this.clearWidgets();
			this.init();
		}

		private static String blockStatusKey(BlockStatus status) {
			return switch (status) {
				case CORRECT -> "buildvision.status.correct";
				case WRONG_BLOCK -> "buildvision.status.wrong_block";
				case WRONG_STATE -> "buildvision.status.wrong_state";
				case MISSING -> "buildvision.status.missing";
				case UNKNOWN -> "buildvision.status.unknown";
			};
		}

		@Override
		public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			super.render(graphics, mouseX, mouseY, partialTick);
			drawTitle(graphics, Component.translatable("buildvision.screen.filters.subtitle"));
		}
	}
}
