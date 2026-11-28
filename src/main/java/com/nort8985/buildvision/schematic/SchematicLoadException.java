package com.nort8985.buildvision.schematic;

/**
 * Thrown when a schematic file cannot be read. The message is shown to the player, so it must stay readable
 * and must never leak internal stack details.
 */
public class SchematicLoadException extends Exception {
	public SchematicLoadException(String message) {
		super(message);
	}

	public SchematicLoadException(String message, Throwable cause) {
		super(message + " (" + describe(cause) + ")", cause);
	}

	private static String describe(Throwable cause) {
		if (cause == null) {
			return "unknown error";
		}
		String msg = cause.getMessage();
		return msg == null || msg.isBlank() ? cause.getClass().getSimpleName() : msg;
	}
}
