package com.example.stock;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.example.stock.cli.App;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.repo.Repository;
import com.example.stock.service.StockService;
import com.example.stock.storage.JdbcStorage;
import com.example.stock.util.IdGenerator;

class JdbcStorageTest {

    @TempDir
    Path dir;

    private final ByteArrayOutputStream outBuffer = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBuffer = new ByteArrayOutputStream();

    private int runDb(String... lines) {
        outBuffer.reset();
        errBuffer.reset();
        String script = String.join("\n", lines) + "\n";
        return App.run(dir, App.StorageMode.DB,
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(outBuffer, true, StandardCharsets.UTF_8),
                new PrintStream(errBuffer, true, StandardCharsets.UTF_8));
    }

    @Test
    void dataSurvivesARestartInDatabase() {
        assertEquals(0, runDb(
                "supplier add --name Acme --email a@acme.com --city Ankara",
                "product add --sku PEN --name \"Blue Pen\" --category Office --supplier 1 --price 2.5 --reorder 5",
                "stock in --product 1 --qty 7",
                "exit"));

        assertEquals(0, runDb("supplier list", "product list", "stock history", "exit"));
        String output = outBuffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Acme"));
        assertTrue(output.contains("qty=7"));
        assertTrue(output.contains("IN"));
        assertEquals("", errBuffer.toString(StandardCharsets.UTF_8));
    }

    @Test
    void transactionRollsBackProductUpdateWhenMovementSaveFails() {
        try (JdbcStorage storage = new JdbcStorage(dir)) {
            storage.suppliers().save(new Supplier(1, "Acme", "a@acme.com", "Ankara"));
            storage.products().save(new Product(1, "PEN", "Blue Pen", "Office", 1, 2.5, 10, 5));

            Repository<StockMovement, Integer> failingMovements = new Repository<>() {
                @Override
                public StockMovement save(StockMovement entity) {
                    throw new RuntimeException("simulated failure");
                }
                @Override
                public Optional<StockMovement> findById(Integer id) { return Optional.empty(); }
                @Override
                public List<StockMovement> findAll() { return List.of(); }
                @Override
                public boolean deleteById(Integer id) { return false; }
            };

            StockService service = new StockService(storage.products(), failingMovements, new IdGenerator(0), storage);

            assertThrows(RuntimeException.class, () -> service.stockIn(1, 5, "restock"));
            assertEquals(10, storage.products().findById(1).orElseThrow().quantity());
        }
    }
}