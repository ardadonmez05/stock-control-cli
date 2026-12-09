package com.example.stock;

import static org.junit.jupiter.api.Assertions.*;

import com.example.stock.cli.App;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ShellTest {

    private final ByteArrayOutputStream outBuffer = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBuffer = new ByteArrayOutputStream();

    private void run(String... lines) {
        String script = String.join("\n", lines) + "\n";
        App.createShell(
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(outBuffer, true, StandardCharsets.UTF_8),
                new PrintStream(errBuffer, true, StandardCharsets.UTF_8)).run();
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
    void supplierCanBeAddedAndListed() {
        run(ADD_SUPPLIER, "supplier list", "exit");
        assertTrue(out().contains("Supplier 1 added."));
        assertTrue(out().contains("Acme"));
        assertEquals("", err());
    }

    @Test
    void unknownCommandIsReportedAndShellContinues() {
        run("bogus", "supplier list", "exit");
        assertTrue(err().contains("Unknown command"));
        assertTrue(out().contains("No suppliers."));
    }

    @Test
    void missingOptionIsAUsageError() {
        run("supplier add --name Acme", "exit");
        assertTrue(err().contains("Missing option --email"));
    }

    @Test
    void badNumberDoesNotCrash() {
        run("stock in --product abc --qty 5", "exit");
        assertTrue(err().contains("whole number"));
    }

    @Test
    void invalidEmailGivesClearMessage() {
        run("supplier add --name A --email nope --city X", "exit");
        assertTrue(err().contains("email is not valid"));
    }

    @Test
    void unclosedQuoteIsReported() {
        run("product add --name \"Blue", "exit");
        assertTrue(err().contains("closing quote"));
    }

    @Test
    void quotedNamesWork() {
        run(ADD_SUPPLIER, ADD_PRODUCT, "product list", "exit");
        assertTrue(out().contains("Blue Pen"));
    }

    @Test
    void stockOutBeyondStockIsRejectedAndLowStockWarns() {
        run(ADD_SUPPLIER, ADD_PRODUCT,
                "stock in --product 1 --qty 8",
                "stock out --product 1 --qty 20",
                "stock out --product 1 --qty 3",
                "exit");
        assertTrue(err().contains("Not enough stock"));
        assertTrue(out().contains("WARNING"));
    }

    @Test
    void supplierWithProductsCannotBeDeleted() {
        run(ADD_SUPPLIER, ADD_PRODUCT, "supplier delete --id 1", "exit");
        assertTrue(err().contains("cannot be deleted"));
    }

    @Test
    void reportsWorkThroughTheShell() {
        run(ADD_SUPPLIER, ADD_PRODUCT,
                "stock in --product 1 --qty 10",
                "stock out --product 1 --qty 6",
                "report low-stock", "report value-by-supplier", "report most-moved", "exit");
        assertTrue(out().contains("Acme"));
        assertTrue(out().contains("6 out"));
        assertEquals("", err());
    }

    @Test
    void blankLinesAndEndOfInputAreFine() {
        run("", "   ");   // no "exit": the input just ends
        assertTrue(out().contains("Stock control."));
        assertEquals("", err());
    }

    @Test
    void helpListsCommands() {
        run("help", "exit");
        assertTrue(out().contains("supplier add"));
        assertTrue(out().contains("stock out"));
    }
}