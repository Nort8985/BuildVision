package com.nort8985.buildvision.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.config.ColorPresets;
import com.nort8985.buildvision.util.Colors;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Colour picker for the four status colours and the highlight colour. Colours cycle through a fixed palette so the
 * picker stays usable without a colour wheel, and the raw values remain editable in the JSON config.
 */
public final class ColorScreen extends BvScreen {
	private record Row(String labelKey, IntSupplier getter, IntConsumer setter) {
	}

	private final List<Row> rows = new ArrayList<>();
	private final Screen settingsParent;

	public ColorScreen(Screen parent) {
		super(Component.translatable("buildvision.screen.colors.title"), parent);
		this.settingsParent = parent;
	}

	@Override
	protected int preferredWidth() {
		return 320;
	}

	@Override
	protected int preferredHeight() {
		return 190;
	}

	@Override
	protected void init() {
		super.init();
		BuildVisionConfig config = this.client().config();
		this.rows.clear();
		this.rows.add(new Row("buildvision.status.missing", () -> config.colorMissing, value -> config.colorMissing = value));
		this.rows.add(new Row("buildvision.status.correct", () -> config.colorCorrect, value -> config.colorCorrect = value));
		this.rows.add(new Row("buildvision.status.wrong_block", () -> config.colorWrong, value -> config.colorWrong = value));
		this.rows.add(new Row("buildvision.status.unknown", () -> config.colorUnknown, value -> config.colorUnknown = value));
		this.rows.add(new Row("buildvision.setting.color_highlight", () -> config.colorHighlight, value -> config.colorHighlight = value));

		int x = this.contentX();
		int y = this.panelY + 32;
		int width = this.contentWidth();
		for (Row row : this.rows) {
			addButton(x, y, width - 26, 18, Component.translatable(row.labelKey()), button -> {
				row.setter().accept(ColorPresets.next(row.getter().getAsInt()));
				save();
			});
			y += 22;
		}
		addButton(x, this.panelY + this.panelHeight - 22, (width - 6) / 2, 18,
				Component.translatable("buildvision.button.reset_colors"), button -> {
					BuildVisionConfig defaults = new BuildVisionConfig();
					config.colorMissing = defaults.colorMissing;
					config.colorCorrect = defaults.colorCorrect;
					config.colorWrong = defaults.colorWrong;
					config.colorUnknown = defaults.colorUnknown;
					config.colorHighlight = defaults.colorHighlight;
					save();
				});
		addButton(x + (width - 6) / 2 + 6, this.panelY + this.panelHeight - 22, (width - 6) / 2, 18,
				Component.translatable("buildvision.button.back"), button -> this.minecraft.setScreen(this.settingsParent));
	}

	private void save() {
		this.client().configManager().save();
		this.client().notifyConfigChanged();
		rebuild();
	}

	private void rebuild() {
		this.clearWidgets();
		this.init();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		drawTitle(graphics, Component.translatable("buildvision.screen.colors.subtitle"));
		int x = this.contentX();
		int y = this.panelY + 32;
		for (Row row : this.rows) {
			int color = row.getter().getAsInt();
			graphics.fill(x + this.contentWidth() - 22, y + 1, x + this.contentWidth() - 4, y + 17, 0xFF000000 | color);
			graphics.drawString(this.font, Colors.toHex(color), x + this.contentWidth() - 74, y + 5, TEXT_DIM);
			y += 22;
		}
	}
}
