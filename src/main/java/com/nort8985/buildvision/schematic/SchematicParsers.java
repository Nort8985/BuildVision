package com.nort8985.buildvision.schematic;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.nort8985.buildvision.BuildVision;
import com.nort8985.buildvision.schematic.parser.LitematicaSchematicParser;
import com.nort8985.buildvision.schematic.parser.MceditSchematicParser;
import com.nort8985.buildvision.schematic.parser.SpongeSchematicParser;
import net.minecraft.nbt.CompoundTag;

/**
 * Registry of all known schematic formats. Registration order defines priority when two formats claim a file.
 */
public final class SchematicParsers {
	private static final List<SchematicParser> FORMATS = new ArrayList<>();

	static {
		register(new SpongeSchematicParser());
		register(new MceditSchematicParser());
		register(new LitematicaSchematicParser());
	}

	private SchematicParsers() {
	}

	public static void register(SchematicParser format) {
		FORMATS.add(format);
		BuildVision.LOGGER.debug("Registered schematic format '{}' ({})", format.id(), format.extensions());
	}

	public static List<SchematicParser> all() {
		return Collections.unmodifiableList(FORMATS);
	}

	/** Every extension the file browser should show. */
	public static List<String> allExtensions() {
		List<String> extensions = new ArrayList<>();
		for (SchematicParser format : FORMATS) {
			extensions.addAll(format.extensions());
		}
		return extensions;
	}

	public static boolean isSupportedFile(String fileName) {
		String lower = fileName.toLowerCase(Locale.ROOT);
		for (SchematicParser format : FORMATS) {
			for (String extension : format.extensions()) {
				if (lower.endsWith(extension)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Finds the format for a file based on its name and NBT root. */
	public static SchematicParser find(String fileName, CompoundTag root) throws SchematicLoadException {
		for (SchematicParser format : FORMATS) {
			if (format.matches(fileName, root)) {
				return format;
			}
		}
		throw new SchematicLoadException("Unknown schematic format for '" + fileName
				+ "'. Supported: " + String.join(", ", allExtensions()));
	}

	/** Parses a file with the matching format. */
	public static Schematic parse(Path file, CompoundTag root) throws SchematicLoadException {
		String name = file.getFileName().toString();
		return find(name, root).parse(file, root);
	}
}
