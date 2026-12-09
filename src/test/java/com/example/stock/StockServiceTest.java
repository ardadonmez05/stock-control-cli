package com.example.stock;

import static org.junit.jupiter.api.Assertions.*;

import com.example.stock.model.*;
import com.example.stock.repo.InMemoryRepository;
import com.example.stock.repo.Repository;
import com.example.stock.service.BusinessRuleException;
import com.example.stock.service.StockService;
import com.example.stock.util.IdGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StockServiceTest {

    private Repository<Product, Integer> products;
    private Repository<StockMovement, Integer> movements;
    private StockService stock;

    @BeforeEach
    void setUp() {
        products = new InMemoryRepository<>(Product::id);
        movements = new InMemoryRepository<>(StockMovement::id);
        stock = new StockService(products, movements, new IdGenerator());
        // quantity 10, reorder level 5
        products.save(new Product(1, "PEN", "Pen", "Office", 1, 2.0, 10, 5));
    }

    private int quantity() {
        return products.findById(1).orElseThrow().quantity();
    }

    @Test
    void stockInIncreasesQuantity() {
        stock.stockIn(1, 5, "delivery");
        assertEquals(15, quantity());
    }

    @Test
    void stockOutDecreasesQuantity() {
        stock.stockOut(1, 4, "sale");
        assertEquals(6, quantity());
    }

    @Test
    void stockOutOfEverythingIsAllowed() {
        stock.stockOut(1, 10, "all gone");
        assertEquals(0, quantity());
    }

    @Test
    void stockOutMoreThanAvailableIsRejectedAndChangesNothing() {
        assertThrows(BusinessRuleException.class, () -> stock.stockOut(1, 11, "too much"));
        assertEquals(10, quantity());
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void zeroQuantityRejected() {
        assertThrows(BusinessRuleException.class, () -> stock.stockIn(1, 0, ""));
        assertThrows(BusinessRuleException.class, () -> stock.stockOut(1, 0, ""));
    }

    @Test
    void negativeQuantityRejected() {
        assertThrows(BusinessRuleException.class, () -> stock.stockIn(1, -5, ""));
    }

    @Test
    void unknownProductRejected() {
        assertThrows(BusinessRuleException.class, () -> stock.stockIn(99, 5, ""));
    }

    @Test
    void lowStockWarningTriggersAtReorderLevel() {
        assertTrue(stock.stockOut(1, 5, "").lowStock());   // 10 -> 5, exactly at the level
    }

    @Test
    void noWarningWhenStockIsAboveReorderLevel() {
        assertFalse(stock.stockOut(1, 4, "").lowStock());  // 10 -> 6
    }

    @Test
    void movementIsLoggedWithTypeAndProduct() {
        StockMovement m = stock.stockOut(1, 3, "sale").movement();
        assertEquals(MovementType.OUT, m.type());
        assertEquals(1, m.productId());
        assertEquals(3, m.quantity());
        assertEquals(1, movements.findAll().size());
    }

    @Test
    void historyCanBeFilteredByProduct() {
        products.save(new Product(2, "NTB", "Notebook", "Office", 1, 4.0, 0, 5));
        stock.stockIn(1, 1, "");
        stock.stockIn(2, 7, "");
        assertEquals(1, stock.history(2).size());
        assertEquals(2, stock.history(null).size());
    }

    @Test
    void concurrentStockOutNeverGoesNegative() throws Exception {
        AtomicInteger successes = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            futures.add(pool.submit(() -> {
                for (int i = 0; i < 5; i++) {      // 4 threads x 5 tries = 20 tries, only 10 can succeed
                    try {
                        stock.stockOut(1, 1, "");
                        successes.incrementAndGet();
                    } catch (BusinessRuleException e) {
                        // out of stock, expected for the later tries
                    }
                }
            }));
        }
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();
        assertEquals(10, successes.get());
        assertEquals(0, quantity());
    }
}