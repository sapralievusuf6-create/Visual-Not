package com.flexworld.visualnot.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

final class HudConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visualnot.json");
	private static final Map<Widget, Position> POSITIONS = new EnumMap<>(Widget.class);
	private static double scale = 1.0;

	static {
		POSITIONS.put(Widget.INFO, new Position(8, 8));
		POSITIONS.put(Widget.FIGHT, new Position(8, 66));
		POSITIONS.put(Widget.ARMOR, new Position(8, 126));
	}

	private HudConfig() {
	}

	static void load(Map<VisualNotClient.Feature, Boolean> enabled) {
		if (!Files.exists(FILE)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(FILE)) {
			ConfigData data = GSON.fromJson(reader, ConfigData.class);
			if (data == null) {
				return;
			}
			if (data.scale >= 0.5 && data.scale <= 2.0) {
				scale = data.scale;
			}
			if (data.positions != null) {
				for (Widget widget : Widget.values()) {
					Position position = data.positions.get(widget.name());
					if (position != null && Double.isFinite(position.x) && Double.isFinite(position.y)) {
						POSITIONS.put(widget, new Position(Math.max(0, position.x), Math.max(0, position.y)));
					}
				}
			}
			if (data.enabled != null) {
				for (VisualNotClient.Feature feature : VisualNotClient.Feature.values()) {
					Boolean value = data.enabled.get(feature.name());
					if (value != null) {
						enabled.put(feature, value);
					}
				}
			}
		} catch (IOException | JsonParseException exception) {
			VisualNotClient.LOGGER.error("Could not load VisualNot settings from {}", FILE, exception);
		}
	}

	static void save() {
		ConfigData data = new ConfigData();
		data.scale = scale;
		data.positions = new java.util.LinkedHashMap<>();
		for (Widget widget : Widget.values()) {
			data.positions.put(widget.name(), POSITIONS.get(widget));
		}
		data.enabled = new java.util.LinkedHashMap<>();
		for (VisualNotClient.Feature feature : VisualNotClient.Feature.values()) {
			data.enabled.put(feature.name(), VisualNotClient.isFeatureEnabled(feature));
		}
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(data, writer);
			}
		} catch (IOException exception) {
			VisualNotClient.LOGGER.error("Could not save VisualNot settings to {}", FILE, exception);
		}
	}

	static Position getPosition(Widget widget) {
		return POSITIONS.get(widget);
	}

	static void setPosition(Widget widget, double x, double y) {
		POSITIONS.put(widget, new Position(Math.max(0, x), Math.max(0, y)));
	}

	static double getScale() {
		return scale;
	}

	static void setScale(double value) {
		scale = Math.max(0.5, Math.min(2.0, Math.round(value * 10.0) / 10.0));
		save();
	}

	enum Widget {
		INFO(256, 48),
		FIGHT(184, 48),
		ARMOR(190, 48);

		final int width;
		final int height;

		Widget(int width, int height) {
			this.width = width;
			this.height = height;
		}
	}

	static final class Position {
		double x;
		double y;

		Position(double x, double y) {
			this.x = x;
			this.y = y;
		}
	}

	private static final class ConfigData {
		double scale = 1.0;
		Map<String, Position> positions;
		Map<String, Boolean> enabled;
	}
}
