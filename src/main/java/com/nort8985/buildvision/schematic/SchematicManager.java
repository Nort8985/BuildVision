package com.nort8985.buildvision.schematic;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.nort8985.buildvision.BuildVision;
import com.nort8985.buildvision.placement.PlacementManager;
import com.nort8985.buildvision.util.Async;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Keeps the list of loaded schematics and the active one.
 *
 * <p>Loading happens on the IO worker and is handed back to the client thread, so a big file never freezes the
 * game and no client state is touched off-thread. Errors are reported as a readable chat message and through the
 * returned future, never as a crash.
 */
public final class SchematicManager {
	private final PlacementManager placementManager;
	private final List<Schematic> schematics = new ArrayList<>();
	private final List<Runnable> listeners = new ArrayList<>();
	private Schematic active;

	public SchematicManager(PlacementManager placementManager) {
		this.placementManager = placementManager;
	}

	public List<Schematic> all() {
		return Collections.unmodifiableList(this.schematics);
	}

	public Schematic active() {
		return this.active;
	}

	public void addChangeListener(Runnable listener) {
		this.listeners.add(listener);
	}

	private void notifyListeners() {
		for (Runnable listener : this.listeners) {
			listener.run();
		}
	}

	/** Loads a file asynchronously; the returned future completes on the client thread. */
	public CompletableFuture<SchematicLoadResult> loadAsync(Path path) {
		CompletableFuture<SchematicLoadResult> future = new CompletableFuture<>();
		BuildVision.LOGGER.info("Queued schematic load: {}", path);
		Async.submit(() -> {
			SchematicLoadResult result;
			try {
				result = SchematicLoadResult.success(SchematicLoader.load(path));
			} catch (SchematicLoadException exception) {
				result = SchematicLoadResult.failure(exception.getMessage());
			} catch (Throwable throwable) {
				BuildVision.LOGGER.error("Unexpected failure while loading {}", path, throwable);
				result = SchematicLoadResult.failure("Unexpected error: " + throwable.getClass().getSimpleName());
			}
			SchematicLoadResult finalResult = result;
			Async.client(() -> {
				if (finalResult.isSuccess()) {
					register(finalResult.schematic());
				} else {
					message(Component.translatable("buildvision.message.load_failed", path.getFileName().toString(),
							finalResult.error()));
				}
				future.complete(finalResult);
			});
		});
		return future;
	}

	/** Adds a loaded schematic and makes it the active build. */
	public void register(Schematic schematic) {
		this.schematics.removeIf(existing -> existing.sourcePath().equals(schematic.sourcePath()));
		this.schematics.add(schematic);
		select(schematic);
		message(Component.translatable("buildvision.message.loaded", schematic.name(),
				schematic.sizeX(), schematic.sizeY(), schematic.sizeZ(), schematic.blockCount()));
	}

	public void select(Schematic schematic) {
		if (schematic == null) {
			this.active = null;
			this.placementManager.clear();
		} else {
			if (!this.schematics.contains(schematic)) {
				this.schematics.add(schematic);
			}
			this.active = schematic;
			this.placementManager.bind(schematic, anchorPosition());
		}
		notifyListeners();
	}

	/** Where a freshly loaded schematic is placed: at the player's feet, or the origin when no world is loaded. */
	private static net.minecraft.core.BlockPos anchorPosition() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null) {
			return minecraft.player.blockPosition().above(1);
		}
		return net.minecraft.core.BlockPos.ZERO;
	}

	public boolean remove(Schematic schematic) {
		boolean removed = this.schematics.remove(schematic);
		if (removed && schematic == this.active) {
			this.active = this.schematics.isEmpty() ? null : this.schematics.get(0);
			if (this.active != null) {
				this.placementManager.bind(this.active, anchorPosition());
			} else {
				this.placementManager.clear();
			}
			notifyListeners();
		}
		return removed;
	}

	public Optional<Schematic> find(String path) {
		return Optional.ofNullable(path).flatMap(candidate -> this.schematics.stream()
				.filter(schematic -> schematic.sourcePath().equals(candidate)).findFirst());
	}

	public void forEach(Consumer<Schematic> consumer) {
		this.schematics.forEach(consumer);
	}

	/** Sends a chat message to the local player (client side only, works in singleplayer and on servers). */
	public static void message(Component component) {
		Minecraft minecraft = Minecraft.getInstance();
		boolean chatEnabled = true;
		com.nort8985.buildvision.BuildVisionClient client = com.nort8985.buildvision.BuildVisionClient.instanceOrNull();
		if (client != null && client.config() != null) {
			chatEnabled = client.config().chatFeedback;
		}
		if (chatEnabled && minecraft.player != null) {
			minecraft.player.displayClientMessage(component, false);
		} else {
			// still logged, so a disabled chat does not hide loading errors from the log
			BuildVision.LOGGER.info(component.getString());
		}
	}
}
