package com.xray.saltcracker;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Speichert Seed, Salt und gefundene Treasures in einer Datei. */
public class ConfigManager {
    private static final Gson GSON = new Gson();
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("xray_saltcracker.json");
    private final XRaySaltCracker mod;

    private static class State {
        long worldSeed;
        Integer salt;
        List<Integer> candidates = new ArrayList<>();
        List<int[]> treasures = new ArrayList<>();
    }

    public ConfigManager(XRaySaltCracker mod) {
        this.mod = mod;
        load();
        Runtime.getRuntime().addShutdownHook(new Thread(this::save));
    }

    public void save() {
        State s = new State();
        s.worldSeed = mod.getWorldSeed();
        s.salt = mod.getStructureSalt();
        s.candidates = mod.getPredictionEngine().getCandidates();
        for (BlockPos p : mod.getDataCollector().getTreasures()) s.treasures.add(new int[]{p.getX(), p.getY(), p.getZ()});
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
            mod.setSalt(s.salt, s.candidates);
            for (int[] p : s.treasures) mod.getDataCollector().add(new BlockPos(p[0], p[1], p[2]));
        } catch (IOException | RuntimeException e) {
            XRaySaltCracker.LOGGER.error("Laden fehlgeschlagen", e);
        }
    }
}
