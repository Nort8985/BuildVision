package com.nort8985.buildvision.schematic;

/**
 * Outcome of an asynchronous load attempt. Either {@link #schematic()} or {@link #error()} is set.
 */
public record SchematicLoadResult(Schematic schematic, String error) {
	public static SchematicLoadResult success(Schematic schematic) {
		return new SchematicLoadResult(schematic, null);
	}

	public static SchematicLoadResult failure(String error) {
		return new SchematicLoadResult(null, error);
	}

	public boolean isSuccess() {
		return this.schematic != null;
	}
}
