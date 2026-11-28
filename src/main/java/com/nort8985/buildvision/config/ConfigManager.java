package com.nort8985.buildvision.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.nort8985.buildvision.BuildVision;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Loads and saves {@link BuildVisionConfig} as {@code config/buildvision.json}.
 *
 * <p>IO never throws: a broken config file is logged, backed up and replaced by defaults so the game
 * always starts.
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String FILE_NAME = "buildvision.json";

	private final Path configFile;
	private BuildVisionConfig config = new BuildVisionConfig();

	public ConfigManager() {
		this.configFile = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public BuildVisionConfig config() {
		return this.config;
	}

	public Path configFile() {
		return this.configFile;
	}

	public void load() {
		if (!Files.exists(this.configFile)) {
			save();
			return;
		}
		try (Reader reader = Files.newBufferedReader(this.configFile, StandardCharsets.UTF_8)) {
			BuildVisionConfig loaded = GSON.fromJson(reader, BuildVisionConfig.class);
			if (loaded != null) {
				this.config = loaded;
			}
			this.config.sanitise();
		} catch (Exception exception) {
			BuildVision.LOGGER.warn("Could not read {} - falling back to defaults", this.configFile, exception);
			backupBrokenFile();
			this.config = new BuildVisionConfig();
			save();
		}
	}

	private void backupBrokenFile() {
		try {
			Path backup = this.configFile.resolveSibling(FILE_NAME + ".broken");
			Files.copy(this.configFile, backup, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException exception) {
			BuildVision.LOGGER.warn("Could not back up broken config", exception);
		}
	}

	public void save() {
		this.config.sanitise();
		try {
			Files.createDirectories(this.configFile.getParent());
			Path temp = this.configFile.resolveSibling(FILE_NAME + ".tmp");
			try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
				GSON.toJson(this.config, writer);
			}
			Files.move(temp, this.configFile, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException exception) {
			BuildVision.LOGGER.warn("Could not save {}", this.configFile, exception);
		}
	}
}
