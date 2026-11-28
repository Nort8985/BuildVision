package com.nort8985.buildvision.placement;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Mirror;

/**
 * The two axes a schematic can be mirrored around.
 */
public enum MirrorAxis {
	NONE("none", Mirror.NONE),
	/** Mirror along the X axis (east/west swap). */
	X("x", Mirror.LEFT_RIGHT),
	/** Mirror along the Z axis (north/south swap). */
	Z("z", Mirror.FRONT_BACK);

	private final String id;
	private final Mirror mirror;

	MirrorAxis(String id, Mirror mirror) {
		this.id = id;
		this.mirror = mirror;
	}

	public String id() {
		return this.id;
	}

	public Mirror minecraftMirror() {
		return this.mirror;
	}

	public Component displayName() {
		return Component.translatable("buildvision.mirror." + this.id);
	}

	/** Resolves a stored id, falling back to {@link #NONE} for unknown values. */
	public static MirrorAxis byId(String id) {
		if (id != null) {
			for (MirrorAxis axis : values()) {
				if (axis.id.equalsIgnoreCase(id) || axis.name().equalsIgnoreCase(id)) {
					return axis;
				}
			}
		}
		return NONE;
	}

	public MirrorAxis next() {
		MirrorAxis[] values = values();
		return values[(ordinal() + 1) % values.length];
	}
}
