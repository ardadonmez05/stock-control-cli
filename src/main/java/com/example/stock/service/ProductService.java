package com.example.stock.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.repo.Repository;
import com.example.stock.util.IdGenerator;

public class ProductService {

    private final Repository<Product, Integer> products;
    private final Repository<Supplier, Integer> suppliers;
    private final Repository<StockMovement, Integer> movements;
    private final IdGenerator ids;

    public ProductService(Repository<Product, Integer> products,
                          Repository<Supplier, Integer> suppliers,
                          Repository<StockMovement, Integer> movements,
                          IdGenerator ids) {
        this.products = products;
        this.suppliers = suppliers;
        this.movements = movements;
        this.ids = ids;
    }

    /** New products start with quantity 0; stock arrives through StockService.stockIn. */
    public synchronized Product add(String sku, String name, String category,
                                    int supplierId, double unitPrice, int reorderLevel) {
        requireSupplier(supplierId);
        Product product = new Product(ids.next(), sku, name, category,
                supplierId, unitPrice, 0, reorderLevel);
        boolean duplicate = products.findAll().stream()
                .anyMatch(p -> p.sku().equals(product.sku()));
        if (duplicate) {
            throw new BusinessRuleException("SKU already exists: " + product.sku());
        }
        return products.save(product);
    }

    public Optional<Product> find(int id) {
        return products.findById(id);
    }

    public List<Product> list() {
        return search(null, null, null, false);
    }

    /** Every filter is optional: null (or false) means "do not filter on this". */
    public List<Product> search(String nameContains, String category,
                                Integer supplierId, boolean lowStockOnly) {
        return products.findAll().stream()
                .filter(p -> nameContains == null
                        || p.name().toLowerCase().contains(nameContains.toLowerCase()))
                .filter(p -> category == null || p.category().equalsIgnoreCase(category))
                .filter(p -> supplierId == null || p.supplierId() == supplierId)
                .filter(p -> !lowStockOnly || p.isLowStock())
                .sorted(Comparator.comparing(Product::name))
                .toList();
    }

    /** SKU and quantity stay as they are: quantity only changes through stock movements. */
    public synchronized Product update(int id, String name, String category,
                                       int supplierId, double unitPrice, int reorderLevel) {
        Product old = require(id);
        requireSupplier(supplierId);
        return products.save(new Product(id, old.sku(), name, category,
                supplierId, unitPrice, old.quantity(), reorderLevel));
    }

    public synchronized void delete(int id) {
        require(id);
        boolean hasMovements = movements.findAll().stream()
                .anyMatch(m -> m.productId() == id);
        if (hasMovements) {
            throw new BusinessRuleException(
                    "Product " + id + " has stock movements and cannot be deleted");
        }
        products.deleteById(id);
    }

    private Product require(int id) {
        return products.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Product " + id + " not found"));
    }

    private void requireSupplier(int supplierId) {
        if (suppliers.findById(supplierId).isEmpty()) {
            throw new BusinessRuleException("Supplier " + supplierId + " does not exist");
        }
    }
}