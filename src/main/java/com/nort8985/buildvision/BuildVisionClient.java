package com.nort8985.buildvision;

import java.nio.file.Files;
import java.nio.file.Path;

import com.nort8985.buildvision.command.BuildVisionCommand;
import com.nort8985.buildvision.compare.BuildProgressTracker;
import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.config.ConfigManager;
import com.nort8985.buildvision.ui.BvScreen;
import com.nort8985.buildvision.util.Guard;
import com.nort8985.buildvision.util.Text;
import com.nort8985.buildvision.helper.BuildHelper;
import com.nort8985.buildvision.keys.KeyBindings;
import com.nort8985.buildvision.placement.MirrorAxis;
import com.nort8985.buildvision.placement.PlacementManager;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.render.GhostBlockRenderer;
import com.nort8985.buildvision.render.HighlightRenderer;
import com.nort8985.buildvision.render.RenderFilter;
import com.nort8985.buildvision.schematic.Schematic;
import com.nort8985.buildvision.schematic.SchematicLoader;
import com.nort8985.buildvision.schematic.SchematicManager;
import com.nort8985.buildvision.ui.BuildOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Client entry point: wires every component together, registers the render, tick, HUD, key and command hooks.
 *
 * <p>The mod is purely client side. It never sends packets of its own and never changes the world; it only reads
 * block states that the client already knows about, which keeps it usable on any server.
 */
public final class BuildVisionClient implements ClientModInitializer {
	private static final Identifier OVERLAY_ID = Identifier.fromNamespaceAndPath(BuildVision.MOD_ID, "build_overlay");

	@Nullable
	private static BuildVisionClient instance;

	private ClientLevel lastLevel;
	private boolean worldChanged;
	private boolean persistDirty;
	private boolean restoreAttempted;
	private int persistTicks;

	private ConfigManager configManager;
	private BuildProgressTracker progressTracker;
	private PlacementManager placementManager;
	private SchematicManager schematicManager;
	private BuildHelper buildHelper;
	private RenderFilter renderFilter;
	private GhostBlockRenderer ghostRenderer;
	private HighlightRenderer highlightRenderer;
	private BuildOverlay overlay;
	private KeyBindings keyBindings;
	private Path schematicFolder;

	public static BuildVisionClient get() {
		if (instance == null) {
			throw new IllegalStateException("BuildVision is not initialised yet");
		}
		return instance;
	}

	@Nullable
	public static BuildVisionClient instanceOrNull() {
		return instance;
	}

	@Override
	public void onInitializeClient() {
		instance = this;
		BuildVision.LOGGER.info("BuildVision {} initialising for Minecraft 1.21.11", version());

		this.configManager = new ConfigManager();
		this.configManager.load();
		BuildVisionConfig config = this.configManager.config();

		this.progressTracker = new BuildProgressTracker();
		this.progressTracker.setScanBudget(config.scanBudgetPerTick);
		this.placementManager = new PlacementManager(this.progressTracker);
		this.schematicManager = new SchematicManager(this.placementManager);
		this.buildHelper = new BuildHelper(this.placementManager, this.progressTracker);
		this.renderFilter = new RenderFilter();
		this.ghostRenderer = new GhostBlockRenderer(this.configManager, this.placementManager, this.progressTracker, this.renderFilter);
		this.highlightRenderer = new HighlightRenderer(this.configManager, this.buildHelper);
		this.overlay = new BuildOverlay(this);
		this.keyBindings = new KeyBindings(this);

		this.schematicFolder = SchematicLoader.resolveSchematicFolder(config.schematicFolder, FabricLoader.getInstance().getGameDir());

		this.placementManager.addChangeListener(this::onPlacementChanged);
		this.schematicManager.addChangeListener(() -> {
			this.buildHelper.invalidate();
			this.ghostRenderer.invalidateIndex();
		});

		KeyBindings.register();
		// every per frame entry point is wrapped: one broken frame must never take down the game's interface
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> Guard.run("ghost rendering",
				() -> this.ghostRenderer.render(context)));
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> Guard.run("highlight rendering",
				() -> this.highlightRenderer.render(context)));
		HudElementRegistry.addLast(OVERLAY_ID, (graphics, deltaTracker) -> Guard.run("hud overlay",
				() -> this.overlay.render(graphics, deltaTracker)));
		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
		ClientCommandRegistrationCallback.EVENT.register(BuildVisionCommand::register);
	}

	private void onEndTick(Minecraft minecraft) {
		BuildVisionConfig config = this.configManager.config();
		this.progressTracker.setScanBudget(config.scanBudgetPerTick);
		this.handleWorldChange(minecraft);
		this.flushPersist(minecraft);
		if (minecraft.level != null && minecraft.player != null) {
			this.progressTracker.tick(minecraft.level, minecraft.player.blockPosition());
			this.buildHelper.tick(minecraft.player, config.helperRadius, 5);
		}
		this.keyBindings.tick();
	}

	/**
	 * Keeps BuildVision consistent across world (re)loads: the placement must not stay at the coordinates of a
	 * previous world, an open BuildVision screen must not survive the transition, and every cached status is stale.
	 */
	private void handleWorldChange(Minecraft minecraft) {
		if (minecraft.level == this.lastLevel && !this.worldChanged) {
			return;
		}
		if (minecraft.level != this.lastLevel) {
			this.lastLevel = minecraft.level;
			this.worldChanged = true;
		}
		if (minecraft.screen instanceof BvScreen) {
			minecraft.setScreen(null);
		}
		this.buildHelper.invalidate();
		this.progressTracker.invalidate();
		if (minecraft.level == null) {
			// left the world: nothing to re-anchor, wait for the next join
			this.worldChanged = false;
			return;
		}
		if (minecraft.player == null) {
			// the level exists but the player has not been added yet; retry on the next tick
			return;
		}
		Schematic active = this.schematicManager.active();
		if (active != null) {
			this.placementManager.bind(active, minecraft.player.blockPosition().above(1));
		} else if (!this.restoreAttempted) {
			this.restoreAttempted = true;
			this.restoreLastSchematic(minecraft);
		}
		this.worldChanged = false;
	}

	/** Called whenever the placement geometry changed. */
	public void onPlacementChanged() {
		this.buildHelper.invalidate();
		this.ghostRenderer.invalidateIndex();
		this.persistDirty = true;
	}

	/** Called after the config was changed from a GUI so dependent caches refresh. */
	public void notifyConfigChanged() {
		this.progressTracker.setScanBudget(this.configManager.config().scanBudgetPerTick);
	}

	/**
	 * Remembers the active schematic, its origin, rotation and mirror in the config so the next game session can pick
	 * up exactly where the player left. Writing is debounced: moving the schematic with the arrow keys would
	 * otherwise rewrite the file dozens of times per second.
	 */
	private void flushPersist(Minecraft minecraft) {
		if (!this.persistDirty) {
			return;
		}
		if (++this.persistTicks < 20) {
			return;
		}
		this.persistTicks = 0;
		this.persistDirty = false;
		BuildVisionConfig config = this.configManager.config();
		SchematicPlacement placement = this.placementManager.placement();
		if (placement == null) {
			config.lastSchematic = "";
		} else {
			config.lastSchematic = placement.schematic().sourcePath();
			config.lastOriginX = placement.minX();
			config.lastOriginY = placement.minY();
			config.lastOriginZ = placement.minZ();
			config.lastRotation = placement.rotation();
			config.lastMirror = placement.mirrorOrDefault().id();
		}
		this.configManager.save();
	}

	/** Reloads the schematic stored by the previous session and restores its exact placement. */
	private void restoreLastSchematic(Minecraft minecraft) {
		BuildVisionConfig config = this.configManager.config();
		String stored = config.lastSchematic;
		if (stored == null || stored.isBlank()) {
			return;
		}
		Path path = Path.of(stored);
		if (!Files.isReadable(path)) {
			BuildVision.LOGGER.info("BuildVision: last schematic {} is gone, nothing to restore", path);
			return;
		}
		BuildVision.LOGGER.info("BuildVision: restoring schematic {}", path);
		this.schematicManager.loadAsync(path).thenAccept(result -> {
			if (result == null || !result.isSuccess()) {
				return;
			}
			this.placementManager.setOrigin(new BlockPos(config.lastOriginX, config.lastOriginY, config.lastOriginZ));
			this.placementManager.setRotation(config.lastRotation);
			this.placementManager.setMirror(MirrorAxis.byId(config.lastMirror));
			SchematicManager.message(Text.tr("buildvision.chat.restored", result.schematic().name()));
		});
	}

	private static String version() {
		return FabricLoader.getInstance().getModContainer(BuildVision.MOD_ID)
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("dev");
	}

	public Minecraft minecraft() {
		return Minecraft.getInstance();
	}

	public ConfigManager configManager() {
		return this.configManager;
	}

	public BuildVisionConfig config() {
		return this.configManager.config();
	}

	public BuildProgressTracker progressTracker() {
		return this.progressTracker;
	}

	public PlacementManager placementManager() {
		return this.placementManager;
	}

	public SchematicManager schematicManager() {
		return this.schematicManager;
	}

	public BuildHelper buildHelper() {
		return this.buildHelper;
	}

	public RenderFilter renderFilter() {
		return this.renderFilter;
	}

	public GhostBlockRenderer ghostRenderer() {
		return this.ghostRenderer;
	}

	public Path schematicFolder() {
		return this.schematicFolder;
	}
}
