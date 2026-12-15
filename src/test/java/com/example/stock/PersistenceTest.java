package com.example.stock;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.example.stock.cli.App;

class PersistenceTest {

    @TempDir
    Path dir;

    private final ByteArrayOutputStream outBuffer = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBuffer = new ByteArrayOutputStream();

    private int run(String... lines) {
        outBuffer.reset();
        errBuffer.reset();
        String script = String.join("\n", lines) + "\n";
        return App.run(dir,
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(outBuffer, true, StandardCharsets.UTF_8),
                new PrintStream(errBuffer, true, StandardCharsets.UTF_8));
    }

    private String out() {
        return outBuffer.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return errBuffer.toString(StandardCharsets.UTF_8);
    }

    private static final String ADD_SUPPLIER = "supplier add --name Acme --email a@acme.com --city Ankara";
    private static final String ADD_PRODUCT =
            "product add --sku PEN --name \"Blue Pen\" --category Office --supplier 1 --price 2.5 --reorder 5";

    @Test
    void exitWritesTheDataFiles() {
        assertEquals(0, run(ADD_SUPPLIER, "exit"));
        assertTrue(Files.exists(dir.resolve("suppliers.csv")));
    }

    @Test
    void dataSurvivesARestart() {
        run(ADD_SUPPLIER, ADD_PRODUCT, "stock in --product 1 --qty 7", "exit");
        assertEquals(0, run("supplier list", "product list", "exit"));
        assertTrue(out().contains("Acme"));
        assertTrue(out().contains("qty=7"));
        assertEquals("", err());
    }

    @Test
    void movementHistorySurvivesARestart() {
        run(ADD_SUPPLIER, ADD_PRODUCT, "stock in --product 1 --qty 7", "exit");
        run("stock history", "exit");
        assertTrue(out().contains("IN"));
    }

    @Test
    void idsContinueAfterARestart() {
        run(ADD_SUPPLIER, "exit");
        run(ADD_SUPPLIER, "exit");
        assertTrue(out().contains("Supplier 2 added."));
    }

    @Test
    void ruleStillAppliesAfterARestart() {
        run(ADD_SUPPLIER, ADD_PRODUCT, "stock in --product 1 --qty 3", "exit");
        run("stock out --product 1 --qty 5", "exit");
        assertTrue(err().contains("Not enough stock"));
    }

    @Test
    void corruptedFileStopsStartupAndIsNotOverwritten() throws IOException {
        Path file = dir.resolve("suppliers.csv");
        Files.write(file, List.of("id,name,email,city", "garbage"));
        assertEquals(1, run("exit"));
        assertTrue(err().contains("suppliers.csv"));
        assertEquals("garbage", Files.readAllLines(file).get(1));
    }

    @Test
    void lowStockReportCanBeExportedToCsv() throws IOException {
        Path export = dir.resolve("low.csv");
        run(ADD_SUPPLIER, ADD_PRODUCT, "stock in --product 1 --qty 2",
                "report export-low-stock --file \"" + export + "\"", "exit");
        List<String> lines = Files.readAllLines(export);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).startsWith("id,sku"));
        assertTrue(lines.get(1).contains("PEN"));
    }

    @Test
    void exportToAnImpossiblePathGivesAMessage() throws IOException {
    Files.createFile(dir.resolve("suppliers.csv"));
    run("report export-low-stock --file \"" + dir.resolve("suppliers.csv").resolve("x.csv") + "\"", "exit");
    assertFalse(err().isEmpty());
}
}