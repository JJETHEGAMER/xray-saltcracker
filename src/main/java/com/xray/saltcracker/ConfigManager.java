package com.xray.saltcracker;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Speichert Seed, Funde und Salts in einer Datei. */
public class ConfigManager {
    private static final Gson GSON = new Gson();
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("xray_saltcracker.json");
    private final XRaySaltCracker mod;

    private static class State {
        long worldSeed;
        Map<String, List<int[]>> finds = new HashMap<>();
        Map<String, List<Integer>> salts = new HashMap<>();
    }

    public ConfigManager(XRaySaltCracker mod) {
        this.mod = mod;
        load();
        Runtime.getRuntime().addShutdownHook(new Thread(this::save));
    }

    public void save() {
        State s = new State();
        s.worldSeed = mod.getWorldSeed();
        mod.getDataCollector().all().forEach((t, l) -> s.finds.put(t.name(), l));
        mod.getPredictionEngine().all().forEach((t, l) -> s.salts.put(t.name(), l));
        try {
            Files.writeString(file, GSON.toJson(s));
        } catch (IOException e) {
            XRaySaltCracker.LOGGER.error("Speichern fehlgeschlagen", e);
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            State s = GSON.fromJson(Files.readString(file), State.class);
            if (s == null) return;
            mod.setWorldSeed(s.worldSeed);
            s.finds.forEach((name, list) -> {
                for (int[] c : list) mod.getDataCollector().add(StructureType.valueOf(name), c[0], c[1]);
            });
            s.salts.forEach((name, list) -> mod.getPredictionEngine().set(StructureType.valueOf(name), list));
        } catch (IOException | RuntimeException e) {
            XRaySaltCracker.LOGGER.error("Laden fehlgeschlagen", e);
        }
    }
}
