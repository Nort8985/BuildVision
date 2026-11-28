package com.nort8985.buildvision.ui;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.nort8985.buildvision.schematic.SchematicFormats;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Built-in file browser for schematic files. Shows the {@code schematics} folder of the instance, lets the player
 * navigate into sub folders and also accepts a typed absolute path, so no external file dialog (and no AWT) is
 * needed - which keeps the mod identical on Windows, Linux and macOS.
 */
public final class SchematicBrowserScreen extends BvScreen {
	private static final int ROWS = 8;

	private final List<Path> entries = new ArrayList<>();
	private Path directory;
	private int page;
	private String status = "";
	private EditBox pathField;

	public SchematicBrowserScreen(Screen parent) {
		super(Component.translatable("buildvision.screen.browser.title"), parent);
	}

	@Override
	protected int preferredHeight() {
		return 300;
	}

	@Override
	protected void init() {
		super.init();
		if (this.directory == null) {
			this.directory = this.client().schematicFolder();
		}
		refresh();

		int width = this.contentWidth();
		this.pathField = new EditBox(this.font, this.contentX(), this.panelY + this.panelHeight - 46, width - 66, 18,
				Component.translatable("buildvision.screen.browser.path"));
		this.pathField.setValue(this.directory.toString());
		this.pathField.setMaxLength(512);
		this.addRenderableWidget(this.pathField);
		addButton(this.contentX() + width - 62, this.panelY + this.panelHeight - 46, 62, 18,
				Component.translatable("buildvision.button.load"), button -> loadTypedPath());

		int rowsTop = this.panelY + 34;
		int start = this.page * ROWS;
		int visible = Math.max(0, Math.min(ROWS, this.entries.size() - start));
		for (int i = 0; i < visible; i++) {
			Path entry = this.entries.get(start + i);
			String name = entry.getFileName().toString();
			if (Files.isDirectory(entry)) {
				name = "[ " + name + " ]";
			}
			addButton(this.contentX(), rowsTop + i * 18, width, 16, Component.literal(name), button -> {
				if (Files.isDirectory(entry)) {
					this.directory = entry;
					this.page = 0;
					rebuild();
				} else {
					load(entry);
				}
			});
		}

		int bottom = this.panelY + this.panelHeight - 22;
		int third = (width - 8) / 3;
		addButton(this.contentX(), bottom, third, 18, Component.translatable("buildvision.button.up"), button -> {
			Path parentDir = this.directory.getParent();
			if (parentDir != null) {
				this.directory = parentDir;
				this.page = 0;
				rebuild();
			}
		});
		addButton(this.contentX() + third + 4, bottom, third, 18, Component.translatable("buildvision.button.refresh"), button -> rebuild());
		addButton(this.contentX() + (third + 4) * 2, bottom, third, 18, Component.translatable("buildvision.button.back"), button -> onClose());
		addButton(this.contentX(), bottom - 20, 40, 16, Component.literal("<"), button -> {
			if (this.page > 0) {
				this.page--;
				rebuild();
			}
		});
		addButton(this.contentX() + 44, bottom - 20, 40, 16, Component.literal(">"), button -> {
			if ((this.page + 1) * ROWS < this.entries.size()) {
				this.page++;
				rebuild();
			}
		});
	}

	private void rebuild() {
		this.clearWidgets();
		this.init();
	}

	private void refresh() {
		this.entries.clear();
		this.status = "";
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(this.directory)) {
			for (Path entry : stream) {
				if (Files.isDirectory(entry) || SchematicFormats.isSupportedFile(entry.getFileName().toString())) {
					this.entries.add(entry);
				}
			}
		} catch (IOException exception) {
			this.status = exception.getMessage();
		}
		this.entries.sort(Comparator
				.comparing((Path path) -> !Files.isDirectory(path))
				.thenComparing(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT)));
		int maxPage = Math.max(0, (this.entries.size() - 1) / ROWS);
		this.page = Math.max(0, Math.min(this.page, maxPage));
	}

	private void load(Path path) {
		this.client().schematicManager().loadAsync(path).thenAccept(result -> {
			if (result.isSuccess()) {
				this.status = Component.translatable("buildvision.message.loaded", result.schematic().name(),
						result.schematic().sizeX(), result.schematic().sizeY(), result.schematic().sizeZ(),
						result.schematic().blockCount()).getString();
			}
		});
		this.status = Component.translatable("buildvision.message.loading", path.getFileName().toString()).getString();
	}

	private void loadTypedPath() {
		String value = this.pathField == null ? "" : this.pathField.getValue().trim();
		if (value.isEmpty()) {
			return;
		}
		Path path = Path.of(value);
		if (Files.isDirectory(path)) {
			this.directory = path;
			this.page = 0;
			rebuild();
			return;
		}
		if (!Files.exists(path)) {
			this.status = Component.translatable("buildvision.message.file_missing", value).getString();
			return;
		}
		load(path);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		drawTitle(graphics, Component.literal(this.directory == null ? "" : shorten(this.directory.toString())));
		if (this.entries.isEmpty()) {
			graphics.drawString(this.font, Component.translatable("buildvision.screen.browser.empty"),
					this.contentX(), this.panelY + 40, TEXT_DIM);
		}
		if (!this.status.isEmpty()) {
			graphics.drawString(this.font, this.status, this.contentX(), this.panelY + this.panelHeight - 58, TEXT_DIM);
		}
		graphics.drawString(this.font, Text.tr("buildvision.label.page", this.page + 1,
				Math.max(1, (this.entries.size() + ROWS - 1) / ROWS)), this.contentX() + 90,
				this.panelY + this.panelHeight - 18, TEXT_DIM);
	}

	private static String shorten(String path) {
		return path.length() <= 60 ? path : "..." + path.substring(path.length() - 57);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreen(this.parent);
		}
	}
}
