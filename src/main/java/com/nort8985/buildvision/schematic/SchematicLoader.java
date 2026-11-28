package com.nort8985.buildvision.schematic;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.nort8985.buildvision.BuildVision;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

/**
 * Reads schematic files from disk: compression detection, safe NBT decoding, format dispatch and error reporting.
 *
 * <p>Every failure is turned into a {@link SchematicLoadException} with a message that can be shown to the
 * player - a corrupt or half downloaded file can never crash the game or leave a half built schematic behind.
 */
public final class SchematicLoader {
	/** Refuse absurdly large files early instead of letting the NBT reader allocate gigabytes. */
	private static final long MAX_FILE_SIZE = 512L * 1024L * 1024L;

	private SchematicLoader() {
	}

	/** Blocking load; call from a worker thread (see {@code Async}). */
	public static Schematic load(Path path) throws SchematicLoadException {
		if (path == null) {
			throw new SchematicLoadException("No file given");
		}
		if (!Files.exists(path)) {
			throw new SchematicLoadException("File not found: " + path);
		}
		if (!Files.isRegularFile(path)) {
			throw new SchematicLoadException("Not a file: " + path);
		}
		long size;
		try {
			size = Files.size(path);
		} catch (IOException exception) {
			throw new SchematicLoadException("Cannot read file size", exception);
		}
		if (size == 0L) {
			throw new SchematicLoadException("File is empty: " + path.getFileName());
		}
		if (size > MAX_FILE_SIZE) {
			throw new SchematicLoadException("File is too large (" + (size / (1024 * 1024)) + " MiB)");
		}

		CompoundTag root = readRoot(path);
		if (root.isEmpty()) {
			throw new SchematicLoadException("File contains no data: " + path.getFileName());
		}
		SchematicParser format = SchematicParsers.find(path.getFileName().toString(), root);
		BuildVision.LOGGER.info("Loading {} as {} ({})", path.getFileName(), format.displayName(), format.id());
		Schematic schematic = format.parse(path, root);
		BuildVision.LOGGER.info("Loaded '{}' - {}x{}x{}, {} blocks, {} palette entries",
				schematic.name(), schematic.sizeX(), schematic.sizeY(), schematic.sizeZ(),
				schematic.blockCount(), schematic.paletteSize());
		return schematic;
	}

	private static CompoundTag readRoot(Path path) throws SchematicLoadException {
		boolean gzip = isGzip(path);
		try {
			if (gzip) {
				return NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
			}
			CompoundTag tag = NbtIo.read(path);
			return tag == null ? new CompoundTag() : tag;
		} catch (Exception exception) {
			// a damaged gzip header is the most common cause, retry as raw data before giving up
			if (gzip) {
				try {
					CompoundTag tag = NbtIo.read(path);
					if (tag != null && !tag.isEmpty()) {
						return tag;
					}
				} catch (Exception ignored) {
					// fall through to the readable error below
				}
			}
			throw new SchematicLoadException("Could not read NBT data from " + path.getFileName(), exception);
		}
	}

	private static boolean isGzip(Path path) {
		try (InputStream input = Files.newInputStream(path)) {
			int first = input.read();
			int second = input.read();
			return first == 0x1F && second == 0x8B;
		} catch (IOException exception) {
			return false;
		}
	}

	/** Resolves the folder schematics are dropped into, creating it on demand. */
	public static Path resolveSchematicFolder(String configured, Path gameDirectory) {
		Path folder = Path.of(configured);
		if (!folder.isAbsolute()) {
			folder = gameDirectory.resolve(configured);
		}
		try {
			Files.createDirectories(folder);
		} catch (IOException exception) {
			BuildVision.LOGGER.warn("Could not create schematic folder {}", folder, exception);
		}
		return folder.toAbsolutePath().normalize();
	}
}
