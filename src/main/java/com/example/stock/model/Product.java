package com.example.stock.model;

import com.example.stock.util.Check;

public record Product(int id, String sku, String name, String category,
                      int supplierId, double unitPrice, int quantity, int reorderLevel) {

    public Product {
        id = Check.positive(id, "id");
        sku = Check.notBlank(sku, "sku").toUpperCase();
        name = Check.notBlank(name, "name");
        category = Check.notBlank(category, "category");
        supplierId = Check.positive(supplierId, "supplierId");
        unitPrice = Check.nonNegative(unitPrice, "unitPrice");
        quantity = Check.nonNegative(quantity, "quantity");
        reorderLevel = Check.nonNegative(reorderLevel, "reorderLevel");
    }

    /** Records are immutable, so "changing" the quantity creates a new Product. */
    public Product withQuantity(int newQuantity) {
        return new Product(id, sku, name, category, supplierId, unitPrice, newQuantity, reorderLevel);
    }

    public boolean isLowStock() {
        return quantity <= reorderLevel;
    }
}