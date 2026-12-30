package com.xray.saltcracker;

import net.minecraft.core.BlockPos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class SaltSolver {
    public static final int MIN_TREASURES = 5;
    private static final long TOTAL = 1L << 32;
    private static final long BLOCK = 1L << 20;

    private final AtomicBoolean solving = new AtomicBoolean(false);
    private final AtomicLong nextBlock = new AtomicLong();
    private final AtomicLong done = new AtomicLong();
    private volatile String status = "Bereit";
    private volatile List<Integer> candidates = List.of();

    public interface SaltFoundCallback {
        void onSaltFound(long salt, double confidence);
    }

    public void solveStructureSalt(long worldSeed, List<BlockPos> data, SaltFoundCallback callback) {
        long[] bases = data.stream()
            .filter(p -> BuriedTreasure.isTreasurePosition(p.getX(), p.getZ()))
            .mapToLong(p -> BuriedTreasure.base(worldSeed, p.getX() >> 4, p.getZ() >> 4))
            .distinct().toArray();
        if (bases.length < MIN_TREASURES) {
            status = "Zu wenig Treasures: " + bases.length + "/" + MIN_TREASURES;
            return;
        }
        if (!solving.compareAndSet(false, true)) return;

        new Thread(() -> {
            List<Integer> hits = search(bases);
            solving.set(false);
            if (hits.isEmpty()) {
                status = "Kein Salt passt (Seed falsch oder fremde Truhe dabei)";
                return;
            }
            List<Integer> sorted = new ArrayList<>(hits);
            Collections.sort(sorted);
            // Nachbar-Salts verhalten sich fast gleich: eine enge Gruppe ist eine Lösung.
            if ((long) sorted.get(sorted.size() - 1) - sorted.get(0) > 2000) {
                status = "Mehrere Bereiche passen, sammle mehr Treasures";
                return;
            }
            candidates = sorted;
            status = "Gefunden! " + sorted.size() + " Kandidat(en)";
            int median = sorted.get(sorted.size() / 2);
            XRaySaltCracker.getInstance().execute(() -> callback.onSaltFound(median, 1.0 / sorted.size()));
        }, "salt-solver").start();
    }

    /** Durchsucht alle 2^32 Salts auf allen Kernen (einer bleibt fürs Spiel frei). */
    private List<Integer> search(long[] bases) {
        nextBlock.set(0);
        done.set(0);
        ConcurrentLinkedQueue<Integer> hits = new ConcurrentLinkedQueue<>();
        Thread[] workers = new Thread[Math.max(1, Runtime.getRuntime().availableProcessors() - 1)];
        for (int i = 0; i < workers.length; i++) {
            workers[i] = new Thread(() -> {
                long block;
                while ((block = nextBlock.getAndIncrement()) < TOTAL / BLOCK) {
                    long start = Integer.MIN_VALUE + block * BLOCK;
                    next:
                    for (long s = start; s < start + BLOCK; s++) {
                        for (long base : bases) {
                            if (!BuriedTreasure.roll(base, (int) s)) continue next;
                        }
                        hits.add((int) s);
                    }
                    status = String.format("Cracke... %.0f%%", 100.0 * done.addAndGet(BLOCK) / TOTAL);
                }
            });
            workers[i].setDaemon(true);
            workers[i].start();
        }
        for (Thread w : workers) {
            try { w.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        return List.copyOf(hits);
    }

    public List<Integer> getCandidates() { return candidates; }
    public boolean isSolving() { return solving.get(); }
    public String getStatus() { return status; }
    public double getProgress() { return (double) done.get() / TOTAL; }
}
