package com.xray.saltcracker;

/** Vanilla-Platzierung von Buried Treasures (ohne Minecraft-Abhängigkeiten, daher testbar). */
public final class BuriedTreasure {
    private static final long MULT = 0x5DEECE66DL;
    private static final long MASK = (1L << 48) - 1;
    /** 0.01f als Schwelle auf den oberen 24 Bit von nextFloat(). */
    private static final int LIMIT = (int) Math.ceil(0.01f * (1 << 24));

    private BuriedTreasure() {}

    /** Der Teil des Seeds, der nicht vom Salt abhängt. */
    public static long base(long worldSeed, int chunkX, int chunkZ) {
        return chunkX * 341873128712L + chunkZ * 132897987541L + worldSeed;
    }

    /** Entspricht setLargeFeatureWithSalt(...) gefolgt von nextFloat() < 0.01f. */
    public static boolean roll(long base, int salt) {
        long state = ((base + salt) ^ MULT) & MASK;
        state = (state * MULT + 0xBL) & MASK;
        return (state >>> 24) < LIMIT;
    }

    /** Vanilla setzt die Truhe immer auf Chunk-Position 9/9. */
    public static boolean isTreasurePosition(int blockX, int blockZ) {
        return (blockX & 15) == 9 && (blockZ & 15) == 9;
    }
}
