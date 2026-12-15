package com.example.stock;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.example.stock.storage.AutoSaver;

class AutoSaverTest {

    @Test
    void runsPeriodicallyAndStopsOnClose() throws InterruptedException {
        AtomicInteger count = new AtomicInteger(0);
        try (AutoSaver ignored = new AutoSaver(count::incrementAndGet, Duration.ofMillis(30), System.err)) {
            Thread.sleep(100);
        }
        int afterClose = count.get();
        assertTrue(afterClose >= 2);

        Thread.sleep(80);
        assertEquals(afterClose, count.get());
    }

    @Test
    void continuesRunningAfterAnError() throws InterruptedException {
        AtomicInteger count = new AtomicInteger(0);
        ByteArrayOutputStream errBuffer = new ByteArrayOutputStream();
        PrintStream err = new PrintStream(errBuffer, true, StandardCharsets.UTF_8);

        Runnable failingFirstTime = () -> {
            if (count.incrementAndGet() == 1) {
                throw new RuntimeException("disk busy");
            }
        };

        try (AutoSaver ignored = new AutoSaver(failingFirstTime, Duration.ofMillis(30), err)) {
            Thread.sleep(100);
        }

        assertTrue(count.get() >= 2);
        assertTrue(errBuffer.toString(StandardCharsets.UTF_8).contains("disk busy"));
    }
}