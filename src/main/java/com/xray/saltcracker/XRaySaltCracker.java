package com.xray.saltcracker;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class XRaySaltCracker implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("xray_saltcracker");
    private static XRaySaltCracker instance;

    private final DataCollector dataCollector = new DataCollector();
    private final SaltSolver saltSolver = new SaltSolver();
    private final PredictionEngine predictionEngine = new PredictionEngine();
    private ConfigManager configManager;

    private boolean enabled = true;
    private long worldSeed = 0;
    private Integer structureSalt = null;

    @Override
    public void onInitializeClient() {
        instance = this;
        configManager = new ConfigManager(this);

        KeyMapping openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.xray_saltcracker.open", InputConstants.KEY_INSERT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            dataCollector.tick(client);
            while (openKey.consumeClick()) {
                client.gui.setScreen(new XRayGui());
                if (client.player != null) {
                    client.player.sendSystemMessage(Component.literal("[XRay] " + saltSolver.getStatus()
                        + " | Treasures: " + dataCollector.getTreasures().size()));
                }
            }
        });
    }

    public static XRaySaltCracker getInstance() { return instance; }
    public void execute(Runnable task) { Minecraft.getInstance().execute(task); }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean value) { enabled = value; }
    public long getWorldSeed() { return worldSeed; }
    public void setWorldSeed(long seed) {
        if (seed != worldSeed) setSalt(null, java.util.List.of());
        worldSeed = seed;
        predictionEngine.updateWorldSeed(seed);
    }
    public Integer getStructureSalt() { return structureSalt; }
    public void setSalt(Integer salt, java.util.List<Integer> candidates) {
        structureSalt = salt;
        predictionEngine.setCandidates(candidates);
    }

    public DataCollector getDataCollector() { return dataCollector; }
    public SaltSolver getSaltSolver() { return saltSolver; }
    public PredictionEngine getPredictionEngine() { return predictionEngine; }
    public ConfigManager getConfigManager() { return configManager; }
}
