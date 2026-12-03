package com.example.stock;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MainTest {

    @Test
    void helpReturnsZero() {
        assertEquals(0, Main.run(new String[]{"--help"}));
    }

    @Test
    void unknownOptionReturnsTwo() {
        assertEquals(2, Main.run(new String[]{"--nope"}));
    }

    @Test
    void dataDirWithoutValueReturnsTwo() {
        assertEquals(2, Main.run(new String[]{"--data-dir"}));
    }
}