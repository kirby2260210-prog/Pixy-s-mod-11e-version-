package com.pixysmod.client.module;

import com.pixysmod.client.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.IdentityHashMap;
import java.util.Map;

public final class Highlighter {
	/** Set by the renderer mixin for the entity currently being checked for visibility. */
	public static boolean renderingTarget;

	private Highlighter() {
	}

	public static boolean isTarget(Entity entity) {
		return Config.get().highlighter
				&& isSelected(entity);
	}

	private static final Map<EntityType<?>, String> IDS = new IdentityHashMap<>();

	public static String id(EntityType<?> type) {
		return IDS.computeIfAbsent(type, t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).toString());
	}

	private static boolean isSelected(Entity entity) {
		return entity != Minecraft.getInstance().player
				&& Config.get().targets.contains(id(entity.getType()));
	}

	/** RGB without alpha. */
	public static int color() {
		Config c = Config.get();
		return rgb(c.hue, c.saturation, c.brightness);
	}

	public static int rgb(float hue, float saturation, float brightness) {
		return Mth.hsvToRgb(Mth.clamp(hue, 0f, 0.999f), saturation, brightness) & 0xFFFFFF;
	}

	public static int loadedCount() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) return 0;
		int count = 0;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (isSelected(entity)) count++;
		}
		return count;
	}
}
