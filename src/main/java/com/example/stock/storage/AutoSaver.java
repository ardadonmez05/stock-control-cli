package com.example.stock.storage;

import java.io.PrintStream;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class AutoSaver implements AutoCloseable {

    private final ScheduledExecutorService scheduler;
    private final Runnable saveAction;
    private final PrintStream err;

    public AutoSaver(Runnable saveAction, Duration interval, PrintStream err) {
        this.saveAction = saveAction;
        this.err = err;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "stock-auto-save");
            t.setDaemon(true);
            return t;
        });

        long millis = interval.toMillis();
        scheduler.scheduleWithFixedDelay(this::runSafely, millis, millis, TimeUnit.MILLISECONDS);
    }

    private void runSafely() {
        try {
            saveAction.run();
        } catch (RuntimeException e) {
            err.println("Auto-save failed: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}