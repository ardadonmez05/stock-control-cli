package com.example.stock.storage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public final class SafeFileWriter {

    private SafeFileWriter() {}

    /**
     * Writes the lines to a temporary file next to the target, then moves it over the
     * target in one step. If the program dies halfway, the old file is still intact.
     */
    public static void writeLines(Path target, List<String> lines) throws IOException {
        Path absolute = target.toAbsolutePath();
        Path parent = absolute.getParent();
        Files.createDirectories(parent);

        Path temp = parent.resolve(absolute.getFileName() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }

        try {
            Files.move(temp, absolute, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            // some file systems can't do it atomically: fall back to a normal replace
            Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Reads all lines. A file that does not exist yet means "no data", not an error. */
    public static List<String> readLines(Path source) throws IOException {
        if (!Files.exists(source)) {
            return List.of();
        }
        try (BufferedReader reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
            return reader.lines().toList();
        }
    }
}