package com.example.stock.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import com.example.stock.model.MovementType;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.repo.Repository;
import com.example.stock.storage.TransactionManager;
import com.example.stock.util.IdGenerator;

public class StockService {

    /** What the shell needs to print: the movement, the new product state, and the warning flag. */
    public record Result(StockMovement movement, Product product, boolean lowStock) {}

    private final Repository<Product, Integer> products;
    private final Repository<StockMovement, Integer> movements;
    private final IdGenerator ids;
    private final TransactionManager tx;

    public StockService(Repository<Product, Integer> products,
                        Repository<StockMovement, Integer> movements,
                        IdGenerator ids) {
        this(products, movements, ids, TransactionManager.noOp());
    }

    public StockService(Repository<Product, Integer> products,
                        Repository<StockMovement, Integer> movements,
                        IdGenerator ids,
                        TransactionManager tx) {
        this.products = products;
        this.movements = movements;
        this.ids = ids;
        this.tx = tx;
    }

    public synchronized Result stockIn(int productId, int quantity, String note) {
        return move(productId, MovementType.IN, quantity, note);
    }

    public synchronized Result stockOut(int productId, int quantity, String note) {
        return move(productId, MovementType.OUT, quantity, note);
    }

    /** All movements, oldest first. Pass a product id to see only that product, or null for all. */
    public List<StockMovement> history(Integer productId) {
        return movements.findAll().stream()
                .filter(m -> productId == null || m.productId() == productId)
                .sorted(Comparator.comparing(StockMovement::timestamp)
                        .thenComparingInt(StockMovement::id))
                .toList();
    }

    private Result move(int productId, MovementType type, int quantity, String note) {
        return tx.inTransaction(() -> {
            // Rule 1: the quantity must be positive
            if (quantity <= 0) {
                throw new BusinessRuleException("Quantity must be greater than 0");
            }
            // Rule 2: the product must exist
            Product product = products.findById(productId)
                    .orElseThrow(() -> new BusinessRuleException("Product " + productId + " does not exist"));
            // Rule 3: stock can never go negative
            if (type == MovementType.OUT && quantity > product.quantity()) {
                throw new BusinessRuleException("Not enough stock for " + product.name()
                        + ": available " + product.quantity() + ", requested " + quantity);
            }

            int newQuantity = (type == MovementType.IN)
                    ? product.quantity() + quantity
                    : product.quantity() - quantity;

            Product updated = products.save(product.withQuantity(newQuantity));
            StockMovement movement = movements.save(
                    new StockMovement(ids.next(), productId, type, quantity, LocalDateTime.now(), note));

            // Rule 4: low-stock warning (the shell prints it when lowStock is true)
            return new Result(movement, updated, updated.isLowStock());
        });
    }
}