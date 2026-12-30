package com.xray.saltcracker;

import net.minecraft.core.BlockPos;
import java.util.*;

/** Berechnet Treasure-Kandidaten (RNG-Treffer; der Biom-Check fehlt). */
public class PredictionEngine {
    private long worldSeed = 0;
    private List<Integer> salts = List.of();

    public void updateWorldSeed(long seed) { worldSeed = seed; }
    public void setCandidates(List<Integer> candidates) { salts = List.copyOf(candidates); }
    public List<Integer> getCandidates() { return salts; }

    public List<BlockPos> nearestTreasures(BlockPos player, int count) {
        List<BlockPos> found = new ArrayList<>();
        if (salts.isEmpty()) return found;
        int cx = player.getX() >> 4, cz = player.getZ() >> 4;
        for (int x = cx - 64; x <= cx + 64; x++) {
            for (int z = cz - 64; z <= cz + 64; z++) {
                long base = BuriedTreasure.base(worldSeed, x, z);
                if (salts.stream().allMatch(s -> BuriedTreasure.roll(base, s))) {
                    found.add(new BlockPos(x * 16 + 9, player.getY(), z * 16 + 9));
                }
            }
        }
        found.sort(Comparator.comparingDouble(p -> p.distSqr(player)));
        return found.subList(0, Math.min(count, found.size()));
    }
}
