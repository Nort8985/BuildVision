package com.nort8985.buildvision.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.nort8985.buildvision.helper.MaterialEntry;
import com.nort8985.buildvision.helper.MaterialReport;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.util.Colors;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Remaining materials: what is still missing, how many the player already carries and how many more are needed.
 * Rows can be filtered by name and clicking a row hides/shows that block type in the world.
 */
public final class MaterialListScreen extends BvScreen {
	private static final int ROWS = 7;

	private EditBox searchField;
	private String query = "";
	private int page;

	public MaterialListScreen(Screen parent) {
		super(Component.translatable("buildvision.screen.materials.title"), parent);
	}

	@Override
	protected int preferredHeight() {
		return 260;
	}

	@Override
	protected void init() {
		super.init();
		int x = this.contentX();
		int width = this.contentWidth();
		this.searchField = new EditBox(this.font, x, this.panelY + 30, width, 18,
				Component.translatable("buildvision.screen.materials.search"));
		this.searchField.setValue(this.query);
		this.searchField.setMaxLength(64);
		this.addRenderableWidget(this.searchField);

		List<MaterialEntry> entries = filtered();
		int start = this.page * ROWS;
		for (int i = 0; i < ROWS; i++) {
			int index = start + i;
			if (index >= entries.size()) {
				break;
			}
			MaterialEntry entry = entries.get(index);
			int rowY = this.panelY + 54 + i * 18;
			addButton(x, rowY, width, 16, Component.empty(), button -> {
				this.client().renderFilter().toggleBlock(entry.state().getBlock());
				rebuild();
			});
		}

		int bottom = this.panelY + this.panelHeight - 22;
		addButton(x, bottom, 40, 18, Component.literal("<"), button -> {
			if (this.page > 0) {
				this.page--;
				rebuild();
			}
		});
		addButton(x + 44, bottom, 40, 18, Component.literal(">"), button -> {
			if ((this.page + 1) * ROWS < filtered().size()) {
				this.page++;
				rebuild();
			}
		});
		addButton(x + width - 200, bottom, 90, 18, Component.translatable("buildvision.button.export"), button -> {
			Player player = this.minecraft == null ? null : this.minecraft.player;
			SchematicPlacement placement = this.client().placementManager().placement();
			if (player != null && placement != null) {
				MaterialReport.send(player, placement, this.client().progressTracker().stats(),
						this.client().buildHelper().materials(player));
			}
		});
		addButton(x + width - 104, bottom, 104, 18, Component.translatable("buildvision.button.back"), button -> onClose());
	}

	private List<MaterialEntry> filtered() {
		List<MaterialEntry> entries = new ArrayList<>(this.client().buildHelper().materials(
				this.minecraft == null ? null : this.minecraft.player));
		if (this.query.isBlank()) {
			return entries;
		}
		String needle = this.query.toLowerCase(Locale.ROOT);
		entries.removeIf(entry -> !entry.displayName().getString().toLowerCase(Locale.ROOT).contains(needle));
		return entries;
	}

	private void rebuild() {
		this.query = this.searchField == null ? "" : this.searchField.getValue();
		this.clearWidgets();
		this.init();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		drawTitle(graphics, Component.translatable("buildvision.screen.materials.subtitle"));
		List<MaterialEntry> entries = filtered();
		if (entries.isEmpty()) {
			graphics.drawString(this.font, Component.translatable("buildvision.screen.materials.empty"),
					this.contentX(), this.panelY + 60, TEXT_DIM);
			return;
		}
		int start = this.page * ROWS;
		int x = this.contentX();
		for (int i = 0; i < ROWS; i++) {
			int index = start + i;
			if (index >= entries.size()) {
				break;
			}
			MaterialEntry entry = entries.get(index);
			int rowY = this.panelY + 54 + i * 18;
			ItemStack stack = entry.stack();
			int textX = x + 4;
			if (!stack.isEmpty()) {
				graphics.renderItem(stack, x + 4, rowY);
				textX = x + 24;
			}
			graphics.drawString(this.font, entry.displayName(), textX, rowY + 4, TEXT);
			String counts = Text.tr("buildvision.label.material_counts", entry.needed(), entry.have(), entry.missing()).getString();
			graphics.drawString(this.font, counts, x + this.contentWidth() - this.font.width(counts) - 4, rowY + 4,
					Colors.opaque(entry.missing() > 0 ? this.client().config().colorMissing
							: this.client().config().colorCorrect));
		}
	}
}
