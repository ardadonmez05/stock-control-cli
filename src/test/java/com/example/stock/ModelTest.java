package com.example.stock;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.example.stock.model.MovementType;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;

class ModelTest {

    private Product product(int quantity) {
        return new Product(1, "abc-1", "Pen", "Office", 1, 2.5, quantity, 5);
    }

    @Test
    void skuIsTrimmedAndUppercased() {
        assertEquals("ABC-1", product(10).sku());
    }

    @Test
    void negativeQuantityRejected() {
        assertThrows(IllegalArgumentException.class, () -> product(-1));
    }

    @Test
    void blankNameRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "A", "  ", "Office", 1, 2.5, 1, 5));
    }

    @Test
    void negativePriceRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "A", "Pen", "Office", 1, -1.0, 1, 5));
    }

    @Test
    void lowStockAtThreshold() {
        assertTrue(product(5).isLowStock());
        assertFalse(product(6).isLowStock());
    }

    @Test
    void supplierWithInvalidEmailRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Supplier(1, "Acme", "not-an-email", "Ankara"));
    }

    @Test
    void supplierWithBlankNameRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Supplier(1, " ", "a@b.com", "Ankara"));
    }

    @Test
    void movementWithZeroQuantityRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new StockMovement(1, 1, MovementType.IN, 0, LocalDateTime.now(), ""));
    }

    @Test
    void movementWithoutTypeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new StockMovement(1, 1, null, 5, LocalDateTime.now(), ""));
    }
}