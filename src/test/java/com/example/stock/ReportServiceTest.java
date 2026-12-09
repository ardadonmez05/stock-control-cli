package com.example.stock;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.example.stock.model.MovementType;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.service.ReportService;
import com.example.stock.service.ReportService.MovedProduct;

class ReportServiceTest {

    private final ReportService reports = new ReportService();

    private Product p(int id, String name, int supplierId, double price, int qty, int reorder) {
        return new Product(id, "SKU" + id, name, "Cat", supplierId, price, qty, reorder);
    }

    private Supplier s(int id, String name) {
        return new Supplier(id, name, "a@b.com", "Ankara");
    }

    private StockMovement m(int id, int productId, MovementType type, int qty) {
        return new StockMovement(id, productId, type, qty, LocalDateTime.of(2026, 12, 1, 10, 0), "");
    }

    @Test
    void lowStockIncludesThresholdAndSortsByQuantity() {
        List<Product> result = reports.lowStock(List.of(
                p(1, "C", 1, 1.0, 6, 5),   // above the level: not included
                p(2, "B", 1, 1.0, 5, 5),   // exactly at the level: included
                p(3, "A", 1, 1.0, 2, 5))); // below the level: included, first
        assertEquals(List.of(3, 2), result.stream().map(Product::id).toList());
    }

    @Test
    void lowStockIsEmptyWhenEverythingIsFine() {
        assertTrue(reports.lowStock(List.of(p(1, "A", 1, 1.0, 50, 5))).isEmpty());
    }

    @Test
    void stockValueIsSummedPerSupplier() {
        Map<String, Double> result = reports.stockValueBySupplier(
                List.of(p(1, "A", 1, 2.0, 10, 1),    // 20
                        p(2, "B", 1, 5.0, 4, 1),     // 20
                        p(3, "C", 2, 10.0, 3, 1)),   // 30
                List.of(s(1, "Acme"), s(2, "Beta")));
        assertEquals(40.0, result.get("Acme"), 0.001);
        assertEquals(30.0, result.get("Beta"), 0.001);
        assertEquals(List.of("Acme", "Beta"), List.copyOf(result.keySet()));
    }

    @Test
    void stockValueOfUnknownSupplierIsLabelled() {
        Map<String, Double> result = reports.stockValueBySupplier(
                List.of(p(1, "A", 9, 2.0, 5, 1)), List.of(s(1, "Acme")));
        assertEquals(10.0, result.get("Unknown supplier"), 0.001);
    }

    @Test
    void mostMovedCountsOnlyOutAndSortsDescending() {
        List<MovedProduct> result = reports.mostMoved(List.of(
                m(1, 1, MovementType.OUT, 3),
                m(2, 1, MovementType.OUT, 4),     // product 1: 7
                m(3, 2, MovementType.OUT, 10),    // product 2: 10
                m(4, 3, MovementType.IN, 100),    // IN is ignored
                m(5, 3, MovementType.OUT, 2)), 10); // product 3: 2
        assertEquals(List.of(
                new MovedProduct(2, 10),
                new MovedProduct(1, 7),
                new MovedProduct(3, 2)), result);
    }

    @Test
    void mostMovedRespectsLimit() {
        List<MovedProduct> result = reports.mostMoved(List.of(
                m(1, 1, MovementType.OUT, 3),
                m(2, 2, MovementType.OUT, 10),
                m(3, 3, MovementType.OUT, 5)), 2);
        assertEquals(List.of(2, 3), result.stream().map(MovedProduct::productId).toList());
    }

    @Test
    void mostMovedRejectsInvalidLimit() {
        assertThrows(IllegalArgumentException.class, () -> reports.mostMoved(List.of(), 0));
    }

    @Test
    void reportsHandleEmptyInput() {
        assertTrue(reports.lowStock(List.of()).isEmpty());
        assertTrue(reports.stockValueBySupplier(List.of(), List.of()).isEmpty());
        assertTrue(reports.mostMoved(List.of(), 5).isEmpty());
    }
}