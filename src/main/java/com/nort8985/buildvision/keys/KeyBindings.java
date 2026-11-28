package com.nort8985.buildvision.keys;

import com.mojang.blaze3d.platform.InputConstants;
import com.nort8985.buildvision.BuildVisionClient;
import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.ui.BuildVisionScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * All BuildVision hotkeys. Every binding is registered through Fabric's key binding API, which means the player
 * can rebind them in the vanilla "Options > Controls > Key Binds" screen like any other key.
 */
public final class KeyBindings {
	private static KeyMapping openGui;
	private static KeyMapping toggleRender;
	private static KeyMapping rotateClockwise;
	private static KeyMapping rotateCounterClockwise;
	private static KeyMapping mirror;
	private static KeyMapping moveXPlus;
	private static KeyMapping moveXMinus;
	private static KeyMapping moveZPlus;
	private static KeyMapping moveZMinus;
	private static KeyMapping moveYPlus;
	private static KeyMapping moveYMinus;
	private static KeyMapping cycleMode;
	private static KeyMapping toggleHighlight;
	private static KeyMapping reset;
	private static KeyMapping toggleOverlay;

	private final BuildVisionClient client;

	public KeyBindings(BuildVisionClient client) {
		this.client = client;
	}

	public static void register() {
		openGui = bind("open_gui", GLFW.GLFW_KEY_B);
		toggleRender = bind("toggle_render", GLFW.GLFW_KEY_H);
		rotateClockwise = bind("rotate_clockwise", GLFW.GLFW_KEY_R);
		rotateCounterClockwise = bind("rotate_counter_clockwise", GLFW.GLFW_KEY_T);
		mirror = bind("mirror", GLFW.GLFW_KEY_M);
		moveXPlus = bind("move_x_plus", GLFW.GLFW_KEY_RIGHT);
		moveXMinus = bind("move_x_minus", GLFW.GLFW_KEY_LEFT);
		moveZPlus = bind("move_z_plus", GLFW.GLFW_KEY_DOWN);
		moveZMinus = bind("move_z_minus", GLFW.GLFW_KEY_UP);
		moveYPlus = bind("move_y_plus", GLFW.GLFW_KEY_PAGE_UP);
		moveYMinus = bind("move_y_minus", GLFW.GLFW_KEY_PAGE_DOWN);
		cycleMode = bind("cycle_mode", GLFW.GLFW_KEY_O);
		toggleHighlight = bind("toggle_highlight", GLFW.GLFW_KEY_L);
		reset = bind("reset", GLFW.GLFW_KEY_KP_0);
		toggleOverlay = bind("toggle_overlay", GLFW.GLFW_KEY_U);
	}

	private static KeyMapping bind(String id, int keyCode) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.buildvision." + id, InputConstants.Type.KEYSYM,
				keyCode, KeyMapping.Category.MISC));
	}

	/** Called once per client tick; consumes queued key presses. */
	public void tick() {
		BuildVisionConfig config = this.client.configManager().config();
		while (openGui.consumeClick()) {
			if (this.client.minecraft().screen == null) {
				this.client.minecraft().setScreen(new BuildVisionScreen(null));
			}
		}
		while (toggleRender.consumeClick()) {
			config.renderEnabled = !config.renderEnabled;
			this.client.configManager().save();
			this.client.notifyConfigChanged();
		}
		while (rotateClockwise.consumeClick()) {
			this.client.placementManager().rotate(true);
		}
		while (rotateCounterClockwise.consumeClick()) {
			this.client.placementManager().rotate(false);
		}
		while (mirror.consumeClick()) {
			this.client.placementManager().cycleMirror();
		}
		while (moveXPlus.consumeClick()) {
			this.client.placementManager().moveBy(1, 0, 0);
		}
		while (moveXMinus.consumeClick()) {
			this.client.placementManager().moveBy(-1, 0, 0);
		}
		while (moveZPlus.consumeClick()) {
			this.client.placementManager().moveBy(0, 0, 1);
		}
		while (moveZMinus.consumeClick()) {
			this.client.placementManager().moveBy(0, 0, -1);
		}
		while (moveYPlus.consumeClick()) {
			this.client.placementManager().moveBy(0, 1, 0);
		}
		while (moveYMinus.consumeClick()) {
			this.client.placementManager().moveBy(0, -1, 0);
		}
		while (cycleMode.consumeClick()) {
			config.renderMode = config.renderMode.next();
			this.client.configManager().save();
			this.client.notifyConfigChanged();
		}
		while (toggleHighlight.consumeClick()) {
			config.highlightEnabled = !config.highlightEnabled;
			this.client.configManager().save();
		}
		while (reset.consumeClick()) {
			if (this.client.minecraft().player != null) {
				this.client.placementManager().reset(this.client.minecraft().player.blockPosition().above(1));
			}
		}
		while (toggleOverlay.consumeClick()) {
			config.overlayEnabled = !config.overlayEnabled;
			this.client.configManager().save();
		}
	}
}
