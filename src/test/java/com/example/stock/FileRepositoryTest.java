package com.example.stock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.example.stock.model.MovementType;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.repo.FileRepository;
import com.example.stock.storage.Codecs;
import com.example.stock.storage.StorageException;

class FileRepositoryTest {

    @TempDir
    Path dir;

    private FileRepository<Supplier, Integer> suppliers() {
        return new FileRepository<>(dir.resolve("suppliers.csv"), Codecs.SUPPLIER, Supplier::id);
    }

    private FileRepository<Product, Integer> products() {
        return new FileRepository<>(dir.resolve("products.csv"), Codecs.PRODUCT, Product::id);
    }

    private FileRepository<StockMovement, Integer> movements() {
        return new FileRepository<>(dir.resolve("movements.csv"), Codecs.MOVEMENT, StockMovement::id);
    }

    @Test
    void savedDataSurvivesReload() {
        FileRepository<Supplier, Integer> repo = suppliers();
        repo.save(new Supplier(1, "Acme, Inc.", "a@b.com", "Ankara"));
        repo.save(new Supplier(2, "Ali \"The Boss\"", "c@d.com", "Izmir"));
        repo.flush();

        FileRepository<Supplier, Integer> reloaded = suppliers();
        reloaded.load();
        assertEquals(2, reloaded.findAll().size());
        assertEquals("Acme, Inc.", reloaded.findById(1).orElseThrow().name());
        assertEquals("Ali \"The Boss\"", reloaded.findById(2).orElseThrow().name());
    }

    @Test
    void loadingMissingFileGivesEmptyRepository() {
        FileRepository<Supplier, Integer> repo = suppliers();
        repo.load();
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void flushWithoutChangesWritesNothing() {
        suppliers().flush();
        assertFalse(Files.exists(dir.resolve("suppliers.csv")));
    }

    @Test
    void deletedRecordIsGoneAfterReload() {
        FileRepository<Supplier, Integer> repo = suppliers();
        repo.save(new Supplier(1, "Acme", "a@b.com", "Ankara"));
        repo.flush();
        repo.deleteById(1);
        repo.flush();

        FileRepository<Supplier, Integer> reloaded = suppliers();
        reloaded.load();
        assertTrue(reloaded.findAll().isEmpty());
    }

    @Test
    void productKeepsAllFieldsIncludingCommaInName() {
        FileRepository<Product, Integer> repo = products();
        repo.save(new Product(3, "pen-1", "Pen, blue", "Office", 1, 2.5, 7, 5));
        repo.flush();

        FileRepository<Product, Integer> reloaded = products();
        reloaded.load();
        assertEquals(new Product(3, "PEN-1", "Pen, blue", "Office", 1, 2.5, 7, 5),
                reloaded.findById(3).orElseThrow());
    }

    @Test
    void movementKeepsTimestampAndNote() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 1, 10, 30, 15);
        FileRepository<StockMovement, Integer> repo = movements();
        repo.save(new StockMovement(1, 3, MovementType.OUT, 4, time, "sale, rush order"));
        repo.flush();

        FileRepository<StockMovement, Integer> reloaded = movements();
        reloaded.load();
        StockMovement m = reloaded.findById(1).orElseThrow();
        assertEquals(time, m.timestamp());
        assertEquals(MovementType.OUT, m.type());
        assertEquals("sale, rush order", m.note());
    }

    @Test
    void corruptedLineReportsFileAndLineNumber() throws IOException {
        Files.write(dir.resolve("suppliers.csv"),
                List.of("id,name,email,city", "1,Acme,a@b.com,Ankara", "oops"));
        StorageException e = assertThrows(StorageException.class, () -> suppliers().load());
        assertTrue(e.getMessage().contains("suppliers.csv"));
        assertTrue(e.getMessage().contains("line 3"));
    }

    @Test
    void wrongHeaderRejected() throws IOException {
        Files.write(dir.resolve("suppliers.csv"), List.of("a,b,c,d", "1,Acme,a@b.com,Ankara"));
        StorageException e = assertThrows(StorageException.class, () -> suppliers().load());
        assertTrue(e.getMessage().contains("header"));
    }

    @Test
    void notANumberInFileRejected() throws IOException {
        Files.write(dir.resolve("suppliers.csv"),
                List.of("id,name,email,city", "x,Acme,a@b.com,Ankara"));
        assertThrows(StorageException.class, () -> suppliers().load());
    }

    @Test
    void invalidValueInFileRejectedByModelRules() throws IOException {
        Files.write(dir.resolve("products.csv"),
                List.of("id,sku,name,category,supplierId,unitPrice,quantity,reorderLevel",
                        "1,PEN,Pen,Office,1,2.5,-4,5"));
        assertThrows(StorageException.class, () -> products().load());
    }

    @Test
    void nanPriceInFileRejected() throws IOException {
        Files.write(dir.resolve("products.csv"),
                List.of("id,sku,name,category,supplierId,unitPrice,quantity,reorderLevel",
                        "1,PEN,Pen,Office,1,NaN,4,5"));
        assertThrows(StorageException.class, () -> products().load());
    }

    @Test
    void duplicateIdInFileRejected() throws IOException {
        Files.write(dir.resolve("suppliers.csv"),
                List.of("id,name,email,city", "1,Acme,a@b.com,Ankara", "1,Other,c@d.com,Izmir"));
        StorageException e = assertThrows(StorageException.class, () -> suppliers().load());
        assertTrue(e.getMessage().contains("duplicate id"));
    }
}