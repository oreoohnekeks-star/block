package de.blockesp;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Durchsucht die geladenen Chunks Stueck fuer Stueck, damit das Spiel nicht ruckelt. */
public final class Scanner {
	private static final int CHUNKS_PER_TICK = 12;
	private static final int MAX_PER_CHUNK = 1024;

	private static final Map<Long, List<BlockPos>> found = new HashMap<>();
	private static List<BlockPos> visible = List.of();
	private static Set<Block> targets = Set.of();
	private static ClientWorld lastWorld;
	private static boolean dirty = true;
	private static int cursor;
	private static int ticks;

	private Scanner() {
	}

	public static List<BlockPos> visible() {
		return visible;
	}

	/** Nach jeder Aenderung der Auswahl oder des Radius aufrufen. */
	public static void reset() {
		dirty = true;
	}

	public static void tick(MinecraftClient client) {
		ClientWorld world = client.world;
		if (world != lastWorld || dirty) {
			lastWorld = world;
			dirty = false;
			found.clear();
			visible = List.of();
			cursor = 0;
			targets = Config.get().selectedBlocks();
		}
		if (world == null || client.player == null || !Config.get().enabled || targets.isEmpty()) return;

		int radius = Config.get().radius;
		int side = radius * 2 + 1;
		int centerX = client.player.getBlockX() >> 4;
		int centerZ = client.player.getBlockZ() >> 4;

		for (int i = 0; i < CHUNKS_PER_TICK; i++) {
			int index = cursor++ % (side * side);
			int chunkX = centerX + index % side - radius;
			int chunkZ = centerZ + index / side - radius;
			scan(world, chunkX, chunkZ);
		}
		cursor %= side * side;

		if (++ticks % 5 == 0) {
			rebuild(client.player.getBlockPos(), centerX, centerZ, radius);
		}
	}

	private static void scan(ClientWorld world, int chunkX, int chunkZ) {
		long key = ChunkPos.toLong(chunkX, chunkZ);
		WorldChunk chunk = world.getChunkManager().getWorldChunk(chunkX, chunkZ, false);
		if (chunk == null) {
			found.remove(key);
			return;
		}

		List<BlockPos> hits = new ArrayList<>();
		ChunkSection[] sections = chunk.getSectionArray();
		for (int s = 0; s < sections.length && hits.size() < MAX_PER_CHUNK; s++) {
			ChunkSection section = sections[s];
			// hasAny prueft nur die Palette und ueberspringt so fast alle Abschnitte sofort
			if (section.isEmpty() || !section.hasAny(state -> targets.contains(state.getBlock()))) continue;

			int baseY = chunk.sectionIndexToCoord(s) << 4;
			for (int y = 0; y < 16 && hits.size() < MAX_PER_CHUNK; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						if (targets.contains(section.getBlockState(x, y, z).getBlock())) {
							hits.add(new BlockPos((chunkX << 4) + x, baseY + y, (chunkZ << 4) + z));
						}
					}
				}
			}
		}

		if (hits.isEmpty()) found.remove(key);
		else found.put(key, hits);
	}

	private static void rebuild(BlockPos player, int centerX, int centerZ, int radius) {
		found.keySet().removeIf(key -> Math.abs(ChunkPos.getPackedX(key) - centerX) > radius
				|| Math.abs(ChunkPos.getPackedZ(key) - centerZ) > radius);

		List<BlockPos> all = new ArrayList<>();
		found.values().forEach(all::addAll);
		all.sort(Comparator.comparingDouble(pos -> pos.getSquaredDistance(player)));
		int max = Math.max(1, Config.get().maxBoxes);
		visible = all.size() > max ? new ArrayList<>(all.subList(0, max)) : all;
	}
}
