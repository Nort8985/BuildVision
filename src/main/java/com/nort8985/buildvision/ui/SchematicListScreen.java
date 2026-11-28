package com.nort8985.buildvision.ui;

import java.util.List;

import com.nort8985.buildvision.schematic.Schematic;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * All schematics loaded in this session with a select/remove action per row.
 */
public final class SchematicListScreen extends BvScreen {
	private static final int ROWS = 6;

	private int page;

	public SchematicListScreen(Screen parent) {
		super(Component.translatable("buildvision.screen.list.title"), parent);
	}

	@Override
	protected int preferredHeight() {
		return 240;
	}

	@Override
	protected void init() {
		super.init();
		List<Schematic> schematics = this.client().schematicManager().all();
		int start = this.page * ROWS;
		int top = this.panelY + 34;
		int width = this.contentWidth();
		int rowHeight = 26;
		for (int i = 0; i < ROWS; i++) {
			int index = start + i;
			if (index >= schematics.size()) {
				break;
			}
			Schematic schematic = schematics.get(index);
			int rowY = top + i * rowHeight;
			Button select = addButton(this.contentX() + width - 118, rowY + 2, 58, 16,
					Component.translatable("buildvision.button.select"), button -> {
						this.client().schematicManager().select(schematic);
						rebuild();
					});
			select.active = schematic != this.client().schematicManager().active();
			addButton(this.contentX() + width - 56, rowY + 2, 56, 16, Component.translatable("buildvision.button.remove"),
					button -> {
						this.client().schematicManager().remove(schematic);
						rebuild();
					});
		}

		int bottom = this.panelY + this.panelHeight - 22;
		addButton(this.contentX(), bottom, 40, 18, Component.literal("<"), button -> {
			if (this.page > 0) {
				this.page--;
				rebuild();
			}
		});
		addButton(this.contentX() + 44, bottom, 40, 18, Component.literal(">"), button -> {
			if ((this.page + 1) * ROWS < this.client().schematicManager().all().size()) {
				this.page++;
				rebuild();
			}
		});
		addButton(this.contentX() + this.contentWidth() - 100, bottom, 100, 18,
				Component.translatable("buildvision.button.back"), button -> onClose());
	}

	private void rebuild() {
		this.clearWidgets();
		this.init();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		drawTitle(graphics, Component.translatable("buildvision.screen.list.subtitle"));
		List<Schematic> schematics = this.client().schematicManager().all();
		if (schematics.isEmpty()) {
			graphics.drawString(this.font, Component.translatable("buildvision.message.no_schematics"),
					this.contentX(), this.panelY + 40, TEXT_DIM);
			return;
		}
		Schematic active = this.client().schematicManager().active();
		int top = this.panelY + 34;
		int start = this.page * ROWS;
		for (int i = 0; i < ROWS; i++) {
			int index = start + i;
			if (index >= schematics.size()) {
				break;
			}
			Schematic schematic = schematics.get(index);
			int rowY = top + i * 26;
			int color = schematic == active ? ACCENT : TEXT;
			graphics.drawString(this.font, Component.literal((schematic == active ? "> " : "  ") + schematic.name()),
					this.contentX(), rowY, color);
			graphics.drawString(this.font, Component.literal(schematic.formatName() + "  "
							+ Text.size(schematic.sizeX(), schematic.sizeY(), schematic.sizeZ()) + "  "
							+ Text.tr("buildvision.label.blocks", schematic.blockCount()).getString()),
					this.contentX() + 8, rowY + 10, TEXT_DIM);
		}
	}
}
