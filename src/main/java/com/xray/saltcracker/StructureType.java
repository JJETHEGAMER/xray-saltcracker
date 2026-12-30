package com.xray.saltcracker;

/** Vanilla-Werte je Struktur-Set. tol = erlaubte Abweichung des Funds vom Start-Chunk. */
public enum StructureType {
    TREASURE("Vergrabener Schatz", 1, 0, 10387320, false, 0, "seed-buriedtreasure", "Truhen werden automatisch erkannt"),
    VILLAGE("Dorf", 34, 8, 10387312, false, 2, "seed-village", "An die Glocke / den Dorfbrunnen stellen"),
    DESERT("Wüstentempel", 32, 8, 14357617, false, 1, "seed-desert", "An die Ecke mit kleinstem X und Z"),
    JUNGLE("Dschungeltempel", 32, 8, 14357619, false, 1, "seed-jungle", "An die Ecke mit kleinstem X und Z"),
    SWAMP("Hexenhütte", 32, 8, 14357620, false, 1, "seed-swamp", "In die Hütte stellen"),
    IGLOO("Iglu", 32, 8, 14357618, false, 1, "seed-igloo", "Ins Iglu stellen"),
    OUTPOST("Plünderer-Außenposten", 32, 8, 165745296, false, 1, "seed-outpost", "In den Turm stellen"),
    MONUMENT("Ozeanmonument", 32, 5, 10387313, true, 1, "seed-monument", "Genau über die Mitte"),
    MANSION("Waldanwesen", 80, 20, 10387319, true, 4, "seed-mansion", "An den Eingang"),
    SHIPWRECK("Schiffswrack", 24, 4, 165745295, false, 1, "seed-shipwreck", "Auf die Mitte des Wracks"),
    OCEAN_RUIN("Ozeanruine", 20, 8, 14357621, false, 1, "seed-ocean", "Auf die größte Ruine der Gruppe"),
    PORTAL("Portalruine", 40, 15, 34222645, false, 1, "seed-portal", "In den Portalrahmen"),
    ANCIENT_CITY("Antike Stätte", 24, 8, 20083232, false, 1, "seed-ancientcity", "An das große Portal in der Mitte"),
    TRAIL_RUINS("Pfadruinen", 34, 8, 83469867, false, 2, "seed-trailruins", "Auf die Mitte (Turm)"),
    TRIAL("Prüfungskammern", 34, 12, 94251327, false, 3, "seed-trialchambers", "In den Eingangsraum (unsicher)"),
    NETHER("Festung / Bastion", 27, 4, 30084232, false, 2, "seed-nether", "In die Mitte (bei Festungen unsicher)"),
    END_CITY("Endstadt", 20, 11, 10387313, true, 1, "seed-endcity", "An den Fuß des ersten Turms"),
    CAMP("Verlassenes Lager", 37, 8, 91231127, false, 1, "(kein bekannter Spigot-Eintrag)", "Ans Lagerfeuer");

    public final String label, key, hint;
    public final int spacing, range, defaultSalt, tol;
    public final boolean triangular;

    StructureType(String label, int spacing, int separation, int salt, boolean triangular, int tol, String key, String hint) {
        this.label = label; this.spacing = spacing; this.range = spacing - separation;
        this.defaultSalt = salt; this.triangular = triangular; this.tol = tol; this.key = key; this.hint = hint;
    }

    /** So viele Funde braucht die Suche, damit zufällige Treffer unwahrscheinlich sind. */
    public int needed() {
        if (this == TREASURE) return 6;
        double bits = -2 * Math.log((2.0 * tol + 1) / range) / Math.log(2);
        return (int) Math.ceil((triangular ? 40 : 35) / bits);
    }

    /** Vorberechnung je Fund: {Seed-Anteil ohne Salt, gesuchter Offset X, gesuchter Offset Z}. */
    public long[] observe(long worldSeed, int chunkX, int chunkZ) {
        if (this == TREASURE) return new long[]{BuriedTreasure.base(worldSeed, chunkX, chunkZ), 0, 0};
        int rx = Math.floorDiv(chunkX + tol, spacing), rz = Math.floorDiv(chunkZ + tol, spacing);
        return new long[]{BuriedTreasure.base(worldSeed, rx, rz), chunkX - rx * spacing, chunkZ - rz * spacing};
    }

    public boolean matches(long[] o, int salt) {
        if (this == TREASURE) return BuriedTreasure.roll(o[0], salt);
        Rng r = new Rng(o[0] + salt);
        if (Math.abs(offset(r) - o[1]) > tol) return false;
        return Math.abs(offset(r) - o[2]) <= tol;
    }

    /** Start-Chunk der Struktur in einer Region. */
    public int[] start(long worldSeed, int salt, int rx, int rz) {
        Rng r = new Rng(BuriedTreasure.base(worldSeed, rx, rz) + salt);
        int x = offset(r);
        return new int[]{rx * spacing + x, rz * spacing + offset(r)};
    }

    private int offset(Rng r) {
        return triangular ? (r.nextInt(range) + r.nextInt(range)) / 2 : r.nextInt(range);
    }

    /** java.util.Random ohne Synchronisierung. */
    private static final class Rng {
        private long state;
        Rng(long seed) { state = (seed ^ 0x5DEECE66DL) & ((1L << 48) - 1); }
        private int next31() {
            state = (state * 0x5DEECE66DL + 0xBL) & ((1L << 48) - 1);
            return (int) (state >>> 17);
        }
        int nextInt(int bound) {
            int bits = next31();
            if ((bound & -bound) == bound) return (int) ((bound * (long) bits) >> 31);
            int val = bits % bound;
            while (bits - val + (bound - 1) < 0) { bits = next31(); val = bits % bound; }
            return val;
        }
    }
}
