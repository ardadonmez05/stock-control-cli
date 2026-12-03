package com.example.stock.util;

import java.util.concurrent.atomic.AtomicInteger;

public class IdGenerator {

    private final AtomicInteger last;

    public IdGenerator() {
        this(0);
    }

    public IdGenerator(int lastUsedId) {
        this.last = new AtomicInteger(lastUsedId);
    }

    /** Returns 1, 2, 3, ... and is safe to call from several threads. */
    public int next() {
        return last.incrementAndGet();
    }

    /** After loading files, call this with the highest id found, so new ids don't clash. */
    public void ensureAtLeast(int id) {
        last.accumulateAndGet(id, Math::max);
    }
}