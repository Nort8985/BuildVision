package com.nort8985.buildvision.render;

import net.minecraft.network.chat.Component;

/**
 * How ghost blocks are drawn.
 */
public enum RenderMode {
	/** Textured block model, tinted with the status colour (default). */
	TINTED("tinted"),
	/** Textured block model without status tint - all ghost blocks share one translucent colour. */
	TEXTURED("textured"),
	/** Cheap filled boxes, useful for very large schematics where per block models are too slow. */
	BOX("box"),
	/** Only the outline box of every block, no model and no fill. */
	OUTLINE("outline");

	private final String id;

	RenderMode(String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	public Component displayName() {
		return Component.translatable("buildvision.render_mode." + this.id);
	}

	public RenderMode next() {
		RenderMode[] values = values();
		return values[(ordinal() + 1) % values.length];
	}

	public static RenderMode byId(String id) {
		for (RenderMode mode : values()) {
			if (mode.id.equals(id)) {
				return mode;
			}
		}
		return TINTED;
	}
}
