package com.example.stock;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import com.example.stock.util.IdGenerator;

class IdGeneratorTest {

    @Test
    void startsAtOne() {
        assertEquals(1, new IdGenerator().next());
    }

    @Test
    void continuesAfterLoadedMaximum() {
        IdGenerator ids = new IdGenerator();
        ids.ensureAtLeast(41);
        assertEquals(42, ids.next());
    }

    @Test
    void idsAreUniqueAcrossThreads() throws Exception {
        IdGenerator ids = new IdGenerator();
        Set<Integer> seen = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            futures.add(pool.submit(() -> {
                for (int i = 0; i < 1000; i++) {
                    seen.add(ids.next());
                }
            }));
        }
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();
        assertEquals(4000, seen.size());
    }
}