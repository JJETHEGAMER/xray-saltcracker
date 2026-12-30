package com.xray.saltcracker;

import net.minecraft.core.BlockPos;
import java.util.*;

/** Gefundene Salts je Struktur und die daraus berechneten Positionen. */
public class PredictionEngine {
    private final Map<StructureType, List<Integer>> salts = new EnumMap<>(StructureType.class);

    public void set(StructureType type, List<Integer> candidates) { salts.put(type, List.copyOf(candidates)); }
    public void remove(StructureType type) { salts.remove(type); }
    public void clear() { salts.clear(); }
    public Map<StructureType, List<Integer>> all() { return salts; }

    public List<BlockPos> nearest(StructureType type, long seed, BlockPos player, int count) {
        List<BlockPos> found = new ArrayList<>();
        List<Integer> c = salts.get(type);
        if (c == null || c.isEmpty()) return found;
        int cx = player.getX() >> 4, cz = player.getZ() >> 4;
        if (type == StructureType.TREASURE) {
            for (int x = cx - 64; x <= cx + 64; x++) {
                for (int z = cz - 64; z <= cz + 64; z++) {
                    long[] o = type.observe(seed, x, z);
                    if (c.stream().allMatch(s -> type.matches(o, s))) {
                        found.add(new BlockPos(x * 16 + 9, player.getY(), z * 16 + 9));
                    }
                }
            }
        } else {
            int rx = Math.floorDiv(cx, type.spacing), rz = Math.floorDiv(cz, type.spacing);
            for (int x = rx - 4; x <= rx + 4; x++) {
                for (int z = rz - 4; z <= rz + 4; z++) {
                    int[] first = type.start(seed, c.get(0), x, z);
                    int fx = x, fz = z;
                    if (c.stream().allMatch(s -> Arrays.equals(first, type.start(seed, s, fx, fz)))) {
                        found.add(new BlockPos(first[0] * 16 + 8, player.getY(), first[1] * 16 + 8));
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(p -> p.distSqr(player)));
        return found.subList(0, Math.min(count, found.size()));
    }
}
