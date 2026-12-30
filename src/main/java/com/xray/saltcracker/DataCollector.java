package com.xray.saltcracker;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.*;

/** Funde je Struktur als Chunk-Koordinaten. */
public class DataCollector {
    private final Map<StructureType, List<int[]>> finds = new EnumMap<>(StructureType.class);

    /** Erkennt Schatztruhen automatisch (nur Oberwelt). */
    public void tick(Minecraft client) {
        if (client.level == null || client.player == null || !XRaySaltCracker.getInstance().isEnabled()) return;
        if (client.level.dimension() != Level.OVERWORLD) return;
        int cx = client.player.blockPosition().getX() >> 4;
        int cz = client.player.blockPosition().getZ() >> 4;
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                LevelChunk chunk = client.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    if (be instanceof ChestBlockEntity && BuriedTreasure.isTreasurePosition(p.getX(), p.getZ())) {
                        add(StructureType.TREASURE, p.getX() >> 4, p.getZ() >> 4);
                    }
                }
            }
        }
    }

    public boolean add(StructureType type, int chunkX, int chunkZ) {
        List<int[]> list = finds.computeIfAbsent(type, k -> new ArrayList<>());
        for (int[] c : list) {
            if (c[0] == chunkX && c[1] == chunkZ) return false;
        }
        list.add(new int[]{chunkX, chunkZ});
        return true;
    }

    public List<int[]> get(StructureType type) { return List.copyOf(finds.getOrDefault(type, List.of())); }
    public void removeLast(StructureType type) {
        List<int[]> list = finds.get(type);
        if (list != null && !list.isEmpty()) list.remove(list.size() - 1);
    }
    public Map<StructureType, List<int[]>> all() { return finds; }
}
