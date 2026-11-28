package com.nort8985.buildvision;

import java.nio.file.Path;

import com.nort8985.buildvision.command.BuildVisionCommand;
import com.nort8985.buildvision.compare.BuildProgressTracker;
import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.config.ConfigManager;
import com.nort8985.buildvision.helper.BuildHelper;
import com.nort8985.buildvision.keys.KeyBindings;
import com.nort8985.buildvision.placement.PlacementManager;
import com.nort8985.buildvision.render.GhostBlockRenderer;
import com.nort8985.buildvision.render.HighlightRenderer;
import com.nort8985.buildvision.render.RenderFilter;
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
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(this.ghostRenderer::render);
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(this.highlightRenderer::render);
		HudElementRegistry.addLast(OVERLAY_ID, this.overlay);
		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
		ClientCommandRegistrationCallback.EVENT.register(BuildVisionCommand::register);
	}

	private void onEndTick(Minecraft minecraft) {
		BuildVisionConfig config = this.configManager.config();
		this.progressTracker.setScanBudget(config.scanBudgetPerTick);
		if (minecraft.level != null && minecraft.player != null) {
			this.progressTracker.tick(minecraft.level, minecraft.player.blockPosition());
			this.buildHelper.tick(minecraft.player, config.helperRadius, 5);
		}
		this.keyBindings.tick();
	}

	/** Called whenever the placement geometry changed. */
	public void onPlacementChanged() {
		this.buildHelper.invalidate();
		this.ghostRenderer.invalidateIndex();
	}

	/** Called after the config was changed from a GUI so dependent caches refresh. */
	public void notifyConfigChanged() {
		this.progressTracker.setScanBudget(this.configManager.config().scanBudgetPerTick);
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
