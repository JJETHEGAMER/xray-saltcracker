package com.xray.saltcracker;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.*;

public class DataCollector {
    private final Set<BlockPos> treasures = new LinkedHashSet<>();

    public void tick(Minecraft client) {
        if (client.level == null || client.player == null || !XRaySaltCracker.getInstance().isEnabled()) return;
        int cx = client.player.blockPosition().getX() >> 4;
        int cz = client.player.blockPosition().getZ() >> 4;
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                LevelChunk chunk = client.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ChestBlockEntity) add(be.getBlockPos());
                }
            }
        }
    }

    public void add(BlockPos pos) {
        if (!BuriedTreasure.isTreasurePosition(pos.getX(), pos.getZ())) return;
        if (treasures.add(pos.immutable())) {
            XRaySaltCracker.LOGGER.info("Treasure bei {}", pos.toShortString());
        }
    }

    public List<BlockPos> getTreasures() { return List.copyOf(treasures); }
    public void clear() { treasures.clear(); }
}
