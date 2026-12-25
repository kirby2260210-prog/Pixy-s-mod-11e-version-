package com.pixysmod.client.module;

import com.pixysmod.client.Config;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Searches loaded chunks a little each tick and outlines the chosen blocks through walls. */
public final class BlockFinder {
	private static final int MAX_BOXES = 1500;
	private static final long BUDGET_NANOS = 3_000_000L;

	private static final Map<Long, Hits> found = new HashMap<>();
	private static final ArrayDeque<int[]> queue = new ArrayDeque<>();
	private static List<AABB> nearest = List.of();

	/** One chunk's matches, with touching blocks merged into bigger boxes. */
	private record Hits(int blocks, List<AABB> boxes) {
	}
	private static ClientLevel lastLevel;
	private static int ticks;

	private BlockFinder() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(BlockFinder::tick);
		LevelRenderEvents.END_EXTRACTION.register(context -> draw());
	}

	/** Call when the selection changes. */
	public static void reset() {
		found.clear();
		queue.clear();
		nearest = List.of();
	}

	public static int count() {
		return found.values().stream().mapToInt(Hits::blocks).sum();
	}

	private static boolean wanted(Block block) {
		return Config.get().blocks.contains(BuiltInRegistries.BLOCK.getKey(block).toString());
	}

	private static void tick(Minecraft client) {
		if (client.level != lastLevel) {
			lastLevel = client.level;
			reset();
		}
		boolean refresh = ticks++ % 10 == 0;
		if (client.level == null || client.player == null
				|| !Config.get().highlighter || Config.get().blocks.isEmpty()) {
			nearest = List.of();
			return;
		}
		int px = client.player.blockPosition().getX() >> 4;
		int pz = client.player.blockPosition().getZ() >> 4;
		int radius = client.options.getEffectiveRenderDistance();

		if (queue.isEmpty()) {
			// Start another pass, closest chunks first, and forget far ones
			found.keySet().removeIf(key -> Math.abs((int) (key >> 32) - px) > radius
					|| Math.abs(key.intValue() - pz) > radius);
			List<int[]> chunks = new ArrayList<>();
			for (int x = -radius; x <= radius; x++) {
				for (int z = -radius; z <= radius; z++) chunks.add(new int[] {px + x, pz + z});
			}
			chunks.sort(Comparator.comparingInt(c -> (c[0] - px) * (c[0] - px) + (c[1] - pz) * (c[1] - pz)));
			queue.addAll(chunks);
		}

		// Nearby chunks are rescanned every second so mined blocks vanish quickly
		if (ticks % 20 == 0) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) queue.addFirst(new int[] {px + x, pz + z});
			}
		}

		long end = System.nanoTime() + BUDGET_NANOS;
		while (!queue.isEmpty() && System.nanoTime() < end) {
			int[] next = queue.poll();
			scan(client.level, next[0], next[1]);
		}

		if (refresh) {
			Vec3 here = client.player.position();
			nearest = found.values().stream()
					.flatMap(hits -> hits.boxes().stream())
					.sorted(Comparator.comparingDouble((AABB box) -> box.distanceToSqr(here)))
					.limit(MAX_BOXES)
					.toList();
		}
	}

	private static void scan(ClientLevel level, int cx, int cz) {
		long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
		LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
		if (chunk == null) {
			found.remove(key);
			return;
		}
		List<AABB> boxes = new ArrayList<>();
		int blocks = 0;
		LevelChunkSection[] sections = chunk.getSections();
		for (int i = 0; i < sections.length; i++) {
			LevelChunkSection section = sections[i];
			if (section.hasOnlyAir() || !section.maybeHas(state -> wanted(state.getBlock()))) continue;
			boolean[] hit = new boolean[4096];
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						if (wanted(section.getBlockState(x, y, z).getBlock())) {
							hit[index(x, y, z)] = true;
							blocks++;
						}
					}
				}
			}
			merge(hit, cx << 4, level.getSectionYFromSectionIndex(i) << 4, cz << 4, boxes);
		}
		if (boxes.isEmpty()) found.remove(key);
		else found.put(key, new Hits(blocks, boxes));
	}

	private static int index(int x, int y, int z) {
		return y << 8 | z << 4 | x;
	}

	/** Grows each box along x, then z, then y, using up the blocks it covers. */
	private static void merge(boolean[] hit, int ox, int oy, int oz, List<AABB> out) {
		for (int y = 0; y < 16; y++) {
			for (int z = 0; z < 16; z++) {
				for (int x = 0; x < 16; x++) {
					if (!hit[index(x, y, z)]) continue;
					int x2 = x + 1, z2 = z + 1, y2 = y + 1;
					while (x2 < 16 && hit[index(x2, y, z)]) x2++;
					while (z2 < 16 && full(hit, x, x2, y, z2)) z2++;
					grow:
					while (y2 < 16) {
						for (int zz = z; zz < z2; zz++) {
							if (!full(hit, x, x2, y2, zz)) break grow;
						}
						y2++;
					}
					for (int yy = y; yy < y2; yy++) {
						for (int zz = z; zz < z2; zz++) {
							for (int xx = x; xx < x2; xx++) hit[index(xx, yy, zz)] = false;
						}
					}
					out.add(new AABB(ox + x, oy + y, oz + z, ox + x2, oy + y2, oz + z2));
				}
			}
		}
	}

	private static boolean full(boolean[] hit, int x1, int x2, int y, int z) {
		for (int x = x1; x < x2; x++) {
			if (!hit[index(x, y, z)]) return false;
		}
		return true;
	}

	private static int alpha(int full) {
		return Math.round(full * Config.get().opacity) << 24;
	}

	private static void draw() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || !Config.get().highlighter
				|| Config.get().opacity <= 0f) return;
		int rgb = Highlighter.color();
		GizmoStyle style = GizmoStyle.strokeAndFill(
				alpha(255) | rgb, 3f, alpha(64) | rgb);
		for (AABB box : nearest) {
			Gizmos.cuboid(box.inflate(0.01), style).setAlwaysOnTop();
		}
	}
}
