package com.xray.saltcracker;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import java.util.List;

public class XRayGui extends Screen {
    private static StructureType type = StructureType.TREASURE;
    private final XRaySaltCracker mod = XRaySaltCracker.getInstance();
    private EditBox seedField;

    public XRayGui() {
        super(Component.literal("XRay Salt Cracker"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 150;
        seedField = new EditBox(font, x, 16, 200, 20, Component.literal("World Seed"));
        seedField.setMaxLength(20);
        seedField.setValue(String.valueOf(mod.getWorldSeed()));
        addRenderableWidget(seedField);
        button(x + 205, 16, 95, "Seed setzen", b -> setSeed());

        button(x, 42, 30, "<", b -> cycle(-1));
        button(x + 270, 42, 30, ">", b -> cycle(1));

        button(x, 66, 145, "Fund hier eintragen", b -> addHere());
        button(x + 155, 66, 145, "Letzten Fund entfernen", b -> {
            mod.getDataCollector().removeLast(type);
            mod.getPredictionEngine().remove(type);
        });
        button(x, 90, 145, "Salt cracken", b -> crack());
        button(x + 155, 90, 145, "Positionen anzeigen", b -> show(type));
        button(x, 114, 145, "Alle Salts ausgeben", b -> printAll());
        button(x + 155, 114, 145, mod.isEnabled() ? "Schatz-Scan: AN" : "Schatz-Scan: AUS", b -> {
            mod.setEnabled(!mod.isEnabled());
            b.setMessage(Component.literal(mod.isEnabled() ? "Schatz-Scan: AN" : "Schatz-Scan: AUS"));
        });
        button(x + 75, 138, 150, "Schließen", b -> onClose());
    }

    private void button(int x, int y, int w, String label, Button.OnPress action) {
        addRenderableWidget(Button.builder(Component.literal(label), action).bounds(x, y, w, 20).build());
    }

    private void cycle(int step) {
        StructureType[] all = StructureType.values();
        type = all[(type.ordinal() + step + all.length) % all.length];
    }

    private void setSeed() {
        try {
            mod.setWorldSeed(Long.parseLong(seedField.getValue().trim()));
            chat("Seed gesetzt: " + mod.getWorldSeed());
        } catch (NumberFormatException e) {
            chat("Ungültiger Seed (nur Zahlen)");
        }
    }

    private void addHere() {
        if (minecraft.player == null) return;
        BlockPos p = minecraft.player.blockPosition();
        // Beim Monument liegt der Start-Chunk an der Mitte, daher runden statt abschneiden.
        int shift = type == StructureType.MONUMENT ? 8 : 0;
        boolean added = mod.getDataCollector().add(type, (p.getX() + shift) >> 4, (p.getZ() + shift) >> 4);
        chat(type.label + (added ? " eingetragen" : " war schon eingetragen"));
    }

    private void crack() {
        long seed = mod.getWorldSeed();
        if (seed == 0) {
            chat("Bitte zuerst den World Seed setzen");
            return;
        }
        StructureType target = type;
        mod.getSaltSolver().solve(target, seed, mod.getDataCollector().get(target), salts -> {
            if (seed != mod.getWorldSeed()) return;
            mod.getPredictionEngine().set(target, salts);
            mod.getConfigManager().save();
            chat(target.key + ": " + salts.get(salts.size() / 2));
        });
    }

    private void show(StructureType t) {
        if (minecraft.player == null) return;
        var list = mod.getPredictionEngine().nearest(t, mod.getWorldSeed(), minecraft.player.blockPosition(), 5);
        if (list.isEmpty()) chat("Keine Positionen (erst Salt cracken)");
        for (BlockPos p : list) chat(t.label + ": X " + p.getX() + " Z " + p.getZ());
    }

    private void printAll() {
        var all = mod.getPredictionEngine().all();
        if (all.isEmpty()) chat("Noch keine Salts gefunden");
        all.forEach((t, salts) -> chat(t.key + ": " + salts.get(salts.size() / 2)));
    }

    private void chat(String text) {
        if (minecraft.player != null) minecraft.player.sendSystemMessage(Component.literal("[XRay] " + text));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, width, height, 0xAA000000);
        super.extractRenderState(graphics);
        int mid = width / 2;
        graphics.text(font, "World Seed:", mid - 150, 5, 0xFFAAAAAA);
        graphics.centeredText(font, type.label, mid, 48, 0xFFFFFFFF);
        List<Integer> salts = mod.getPredictionEngine().all().get(type);
        String salt = salts == null ? "?" : String.valueOf(salts.get(salts.size() / 2));
        graphics.centeredText(font, "Funde: " + mod.getDataCollector().get(type).size() + "/" + type.needed() + "  Salt: " + salt, mid, 166, 0xFFAAAAAA);
        graphics.centeredText(font, type.hint, mid, 178, 0xFFAAAAAA);
        graphics.centeredText(font, "Status: " + mod.getSaltSolver().getStatus(), mid, 192, 0xFFFFFF00);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
