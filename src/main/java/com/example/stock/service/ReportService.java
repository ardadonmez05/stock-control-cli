package com.example.stock.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.example.stock.model.MovementType;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;

public class ReportService {

    public record MovedProduct(int productId, int totalOut) {}

    /** Report 1: products at or below their reorder level, lowest stock first. */
    public List<Product> lowStock(List<Product> products) {
        return products.stream()
                .filter(Product::isLowStock)
                .sorted(Comparator.comparingInt(Product::quantity).thenComparing(Product::name))
                .toList();
    }

    /** Report 2: total stock value (quantity x price) per supplier name, sorted by name. */
    public Map<String, Double> stockValueBySupplier(List<Product> products, List<Supplier> suppliers) {
        Map<Integer, String> names = suppliers.stream()
                .collect(Collectors.toMap(Supplier::id, Supplier::name));

        return products.stream()
                .collect(Collectors.groupingBy(
                        p -> names.getOrDefault(p.supplierId(), "Unknown supplier"),
                        TreeMap::new,
                        Collectors.summingDouble(p -> p.quantity() * p.unitPrice())));
    }

    /** Report 3: the products with the largest total OUT quantity, biggest first. */
    public List<MovedProduct> mostMoved(List<StockMovement> movements, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be greater than 0");
        }
        Map<Integer, Integer> outByProduct = movements.stream()
                .filter(m -> m.type() == MovementType.OUT)
                .collect(Collectors.groupingBy(
                        StockMovement::productId,
                        Collectors.summingInt(StockMovement::quantity)));

        return outByProduct.entrySet().stream()
                .map(e -> new MovedProduct(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(MovedProduct::totalOut).reversed()
                        .thenComparingInt(MovedProduct::productId))
                .limit(limit)
                .toList();
    }
}