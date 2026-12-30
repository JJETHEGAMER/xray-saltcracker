package com.xray.saltcracker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class SaltSolver {
    private static final long TOTAL = 1L << 32;
    private static final long BLOCK = 1L << 20;

    private final AtomicBoolean solving = new AtomicBoolean(false);
    private final AtomicLong nextBlock = new AtomicLong();
    private final AtomicLong done = new AtomicLong();
    private volatile String status = "Bereit";

    public void solve(StructureType type, long worldSeed, List<int[]> chunks, Consumer<List<Integer>> callback) {
        if (solving.get()) return;
        long[][] obs = chunks.stream().map(c -> type.observe(worldSeed, c[0], c[1])).toArray(long[][]::new);
        if (obs.length == 0) {
            status = type.label + ": noch keine Funde";
            return;
        }
        if (Arrays.stream(obs).allMatch(o -> type.matches(o, type.defaultSalt))) {
            status = type.label + ": Standard-Salt passt";
            XRaySaltCracker.getInstance().execute(() -> callback.accept(List.of(type.defaultSalt)));
            return;
        }
        if (obs.length < type.needed()) {
            status = "Nicht Standard. Funde: " + obs.length + "/" + type.needed();
            return;
        }
        if (!solving.compareAndSet(false, true)) return;
        status = "Cracke...";

        new Thread(() -> {
            List<Integer> sorted = new ArrayList<>(search(type, obs));
            Collections.sort(sorted);
            solving.set(false);
            if (sorted.isEmpty()) {
                status = "Kein Salt passt (Seed oder ein Fund ist falsch)";
            } else if ((long) sorted.get(sorted.size() - 1) - sorted.get(0) > 2000) {
                status = "Noch nicht eindeutig, sammle mehr Funde";
            } else {
                status = type.label + ": " + sorted.size() + " Kandidat(en)";
                XRaySaltCracker.getInstance().execute(() -> callback.accept(sorted));
            }
        }, "salt-solver").start();
    }

    /** Durchsucht alle 2^32 Salts auf allen Kernen (einer bleibt fürs Spiel frei). */
    private List<Integer> search(StructureType type, long[][] obs) {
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
                        for (long[] o : obs) {
                            if (!type.matches(o, (int) s)) continue next;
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

    public boolean isSolving() { return solving.get(); }
    public String getStatus() { return status; }
    public double getProgress() { return (double) done.get() / TOTAL; }
}
