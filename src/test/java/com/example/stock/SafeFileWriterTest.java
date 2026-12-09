package com.example.stock;

import static org.junit.jupiter.api.Assertions.*;

import com.example.stock.storage.SafeFileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SafeFileWriterTest {

    @TempDir
    Path dir;

    @Test
    void writtenLinesCanBeReadBack() throws IOException {
        Path file = dir.resolve("products.csv");
        SafeFileWriter.writeLines(file, List.of("id,name", "1,Pen", "2,Ğüşçö"));
        assertEquals(List.of("id,name", "1,Pen", "2,Ğüşçö"), SafeFileWriter.readLines(file));
    }

    @Test
    void writingAgainReplacesOldContent() throws IOException {
        Path file = dir.resolve("products.csv");
        SafeFileWriter.writeLines(file, List.of("old", "old"));
        SafeFileWriter.writeLines(file, List.of("new"));
        assertEquals(List.of("new"), SafeFileWriter.readLines(file));
    }

    @Test
    void noTempFileIsLeftBehind() throws IOException {
        Path file = dir.resolve("products.csv");
        SafeFileWriter.writeLines(file, List.of("a"));
        try (Stream<Path> files = Files.list(dir)) {
            assertEquals(List.of("products.csv"),
                    files.map(p -> p.getFileName().toString()).toList());
        }
    }

    @Test
    void missingParentFolderIsCreated() throws IOException {
        Path file = dir.resolve("data").resolve("suppliers.csv");
        SafeFileWriter.writeLines(file, List.of("x"));
        assertTrue(Files.exists(file));
    }

    @Test
    void readingMissingFileGivesEmptyList() throws IOException {
        assertTrue(SafeFileWriter.readLines(dir.resolve("nothing.csv")).isEmpty());
    }
}