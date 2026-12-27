package de.blockesp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class Config {
	public static final int[] PALETTE = {
			0x33E6FF, 0x33FF66, 0xFFD933, 0xFF8C1A, 0xFF3344, 0xFF33CC, 0xA64DFF, 0x3366FF, 0xFFFFFF, 0x999999
	};

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("blockesp.json");
	private static Config instance = new Config();

	public boolean enabled = true;
	public boolean tracers = false;
	public boolean fill = true;
	public int radius = 8;
	public int maxBoxes = 2000;
	/** Block-ID -> Farbe (RGB). */
	public Map<String, Integer> blocks = new LinkedHashMap<>();

	public static Config get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
			if (loaded != null && loaded.blocks != null) instance = loaded;
		} catch (IOException | RuntimeException e) {
			System.err.println("[BlockESP] Config konnte nicht geladen werden: " + e);
		}
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (IOException e) {
			System.err.println("[BlockESP] Config konnte nicht gespeichert werden: " + e);
		}
	}

	public Set<Block> selectedBlocks() {
		Set<Block> result = new HashSet<>();
		for (String id : blocks.keySet()) {
			Identifier identifier = Identifier.tryParse(id);
			if (identifier != null && Registries.BLOCK.containsId(identifier)) {
				result.add(Registries.BLOCK.get(identifier));
			}
		}
		return result;
	}

	public static int defaultColor(Block block) {
		String id = Registries.BLOCK.getId(block).getPath();
		if (id.contains("diamond")) return 0x33E6FF;
		if (id.contains("emerald")) return 0x33FF66;
		if (id.contains("gold")) return 0xFFD933;
		if (id.contains("iron")) return 0xE8B89A;
		if (id.contains("redstone")) return 0xFF3344;
		if (id.contains("lapis")) return 0x3366FF;
		if (id.contains("copper")) return 0xFF8C1A;
		if (id.contains("coal")) return 0x777777;
		if (id.contains("debris")) return 0xB06A4F;
		if (id.contains("portal")) return 0xA64DFF;
		if (id.contains("spawner")) return 0xFF33CC;
		int color = block.getDefaultMapColor().color;
		return color == 0 ? 0xFFFFFF : color;
	}
}
