package com.pixysmod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.pixysmod.PixySMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** Saved to config/pixys-mod.json. Add a field here for each new setting. */
public class Config {
	public static final float DEFAULT_HUE = 317f / 360f;
	public static final float DEFAULT_SATURATION = 0.63f;
	public static final float DEFAULT_BRIGHTNESS = 1f;

	public boolean highlighter = false;
	/** Glow strength, 0 (invisible) to 1. */
	public float opacity = 0.6f;
	/** Block ids to highlight. */
	public Set<String> blocks = new HashSet<>();
	/** Entity ids to highlight. */
	public Set<String> targets = new HashSet<>(Set.of("minecraft:player"));
	public float hue = DEFAULT_HUE;
	public float saturation = DEFAULT_SATURATION;
	public float brightness = DEFAULT_BRIGHTNESS;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance = new Config();

	public static Config get() {
		return instance;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("pixys-mod.json");
	}

	public static void load() {
		if (!Files.exists(path())) return;
		try {
			Config loaded = GSON.fromJson(Files.readString(path()), Config.class);
			if (loaded != null) instance = loaded;
		} catch (IOException | RuntimeException e) {
			PixySMod.LOGGER.warn("Could not read config, using defaults", e);
		}
	}

	public static void save() {
		try {
			Files.writeString(path(), GSON.toJson(instance));
		} catch (IOException e) {
			PixySMod.LOGGER.warn("Could not save config", e);
		}
	}
}
