package com.nort8985.buildvision.schematic;

import java.nio.file.Path;
import java.util.List;

import net.minecraft.nbt.CompoundTag;

/**
 * Extension point: one implementation per supported schematic file format.
 *
 * <p>New formats only have to implement this interface and register themselves in {@link SchematicParsers};
 * the loader, the manager, the GUI and the renderer never need to know about them.
 */
public interface SchematicParser {
	/** Stable id, e.g. {@code sponge}. */
	String id();

	/** Human readable name shown in the GUI. */
	String displayName();

	/** Lower case file extensions including the dot, e.g. {@code [".schem"]}. */
	List<String> extensions();

	/**
	 * @param fileName file name without path, used for cheap extension checks
	 * @param root     parsed NBT root, may be inspected for a more reliable detection
	 */
	boolean matches(String fileName, CompoundTag root);

	/**
	 * Parses the schematic.
	 *
	 * @throws SchematicLoadException with a player readable message when the file is malformed
	 */
	Schematic parse(Path file, CompoundTag root) throws SchematicLoadException;
}
