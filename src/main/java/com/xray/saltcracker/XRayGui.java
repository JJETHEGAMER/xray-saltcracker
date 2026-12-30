package com.xray.saltcracker;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class XRayGui extends Screen {
    private final XRaySaltCracker mod = XRaySaltCracker.getInstance();
    private EditBox seedField;
    private EditBox saltField;

    public XRayGui() {
        super(Component.literal("XRay Salt Cracker"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 150;
        seedField = new EditBox(font, x, 40, 300, 20, Component.literal("World Seed"));
        seedField.setMaxLength(20);
        seedField.setValue(String.valueOf(mod.getWorldSeed()));
        addRenderableWidget(seedField);

        saltField = new EditBox(font, x, 80, 300, 20, Component.literal("Structure Salt"));
        saltField.setEditable(false);
        saltField.setValue(mod.getStructureSalt() == null ? "Noch nicht gefunden" : String.valueOf(mod.getStructureSalt()));
        addRenderableWidget(saltField);

        button(x, 110, mod.isEnabled() ? "Sammeln: AN" : "Sammeln: AUS", b -> {
            mod.setEnabled(!mod.isEnabled());
            b.setMessage(Component.literal(mod.isEnabled() ? "Sammeln: AN" : "Sammeln: AUS"));
        });
        button(x + 155, 110, "Seed setzen", b -> setSeed());
        button(x, 135, "Salt cracken", b -> crack());
        button(x + 155, 135, "Kandidaten anzeigen", b -> showCandidates());
        button(x, 160, "Daten löschen", b -> {
            mod.getDataCollector().clear();
            mod.setSalt(null, java.util.List.of());
            saltField.setValue("Noch nicht gefunden");
        });
        button(x + 155, 160, "Schließen", b -> onClose());
    }

    private void button(int x, int y, String label, Button.OnPress action) {
        addRenderableWidget(Button.builder(Component.literal(label), action).bounds(x, y, 145, 20).build());
    }

    private void setSeed() {
        try {
            mod.setWorldSeed(Long.parseLong(seedField.getValue().trim()));
            saltField.setValue(mod.getStructureSalt() == null ? "Noch nicht gefunden" : String.valueOf(mod.getStructureSalt()));
            chat("Seed gesetzt: " + mod.getWorldSeed());
        } catch (NumberFormatException e) {
            chat("Ungültiger Seed (nur Zahlen)");
        }
    }

    private void crack() {
        if (mod.getWorldSeed() == 0) {
            chat("Bitte zuerst den World Seed setzen");
            return;
        }
        long seed = mod.getWorldSeed();
        mod.getSaltSolver().solveStructureSalt(seed, mod.getDataCollector().getTreasures(), (salt, confidence) -> {
            if (seed != mod.getWorldSeed()) return;
            mod.setSalt((int) salt, mod.getSaltSolver().getCandidates());
            mod.getConfigManager().save();
            saltField.setValue(String.valueOf(salt));
            showCandidates();
        });
    }

    private void showCandidates() {
        if (minecraft.player == null) return;
        var list = mod.getPredictionEngine().nearestTreasures(minecraft.player.blockPosition(), 5);
        if (list.isEmpty()) chat("Keine Kandidaten (erst Salt cracken)");
        for (BlockPos p : list) chat("Kandidat: X " + p.getX() + " Z " + p.getZ());
    }

    private void chat(String text) {
        if (minecraft.player != null) minecraft.player.sendSystemMessage(Component.literal("[XRay] " + text));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, width, height, 0xAA000000);
        super.extractRenderState(graphics);
        int x = width / 2 - 150;
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        graphics.text(font, "World Seed:", x, 30, 0xFFAAAAAA);
        graphics.text(font, "Structure Salt:", x, 70, 0xFFAAAAAA);
        graphics.centeredText(font, "Status: " + mod.getSaltSolver().getStatus(), width / 2, 190, 0xFFFFFF00);
        graphics.centeredText(font, "Treasures: " + mod.getDataCollector().getTreasures().size(), width / 2, 205, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
