package com.example.stock;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.stock.model.MovementType;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.repo.InMemoryRepository;
import com.example.stock.repo.Repository;
import com.example.stock.service.BusinessRuleException;
import com.example.stock.service.ProductService;
import com.example.stock.service.SupplierService;
import com.example.stock.util.IdGenerator;

class CatalogServiceTest {

    private Repository<Supplier, Integer> suppliers;
    private Repository<Product, Integer> products;
    private Repository<StockMovement, Integer> movements;
    private SupplierService supplierService;
    private ProductService productService;

    @BeforeEach
    void setUp() {
        suppliers = new InMemoryRepository<>(Supplier::id);
        products = new InMemoryRepository<>(Product::id);
        movements = new InMemoryRepository<>(StockMovement::id);
        supplierService = new SupplierService(suppliers, products, new IdGenerator());
        productService = new ProductService(products, suppliers, movements, new IdGenerator());
    }

    private Supplier acme() {
        return supplierService.add("Acme", "a@acme.com", "Ankara");
    }

    private Product product(String sku, String name, String category, int supplierId) {
        return productService.add(sku, name, category, supplierId, 2.0, 5);
    }

    @Test
    void addSupplierAssignsFirstId() {
        assertEquals(1, acme().id());
    }

    @Test
    void addSupplierWithBadEmailRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> supplierService.add("Acme", "nope", "Ankara"));
    }

    @Test
    void updateSupplierChangesFields() {
        Supplier s = acme();
        supplierService.update(s.id(), "Acme Ltd", "x@acme.com", "Izmir");
        assertEquals("Izmir", suppliers.findById(s.id()).orElseThrow().city());
    }

    @Test
    void updateMissingSupplierRejected() {
        assertThrows(BusinessRuleException.class,
                () -> supplierService.update(99, "A", "a@b.com", "X"));
    }

    @Test
    void deleteSupplierWithProductsRejected() {
        Supplier s = acme();
        product("PEN", "Pen", "Office", s.id());
        assertThrows(BusinessRuleException.class, () -> supplierService.delete(s.id()));
        assertTrue(suppliers.findById(s.id()).isPresent());
    }

    @Test
    void deleteSupplierWithoutProductsWorks() {
        Supplier s = acme();
        supplierService.delete(s.id());
        assertTrue(supplierService.find(s.id()).isEmpty());
    }

    @Test
    void addProductWithUnknownSupplierRejected() {
        assertThrows(BusinessRuleException.class, () -> product("PEN", "Pen", "Office", 42));
    }

    @Test
    void addProductWithDuplicateSkuRejected() {
        Supplier s = acme();
        product("PEN", "Pen", "Office", s.id());
        assertThrows(BusinessRuleException.class,
                () -> product("pen", "Other pen", "Office", s.id()));
    }

    @Test
    void newProductStartsWithZeroStock() {
        Supplier s = acme();
        assertEquals(0, product("PEN", "Pen", "Office", s.id()).quantity());
    }

    @Test
    void updateProductKeepsSkuAndQuantity() {
        Supplier s = acme();
        Product p = product("PEN", "Pen", "Office", s.id());
        products.save(p.withQuantity(7));
        Product updated = productService.update(p.id(), "Better pen", "Stationery", s.id(), 3.0, 2);
        assertEquals("PEN", updated.sku());
        assertEquals(7, updated.quantity());
        assertEquals("Better pen", updated.name());
    }

    @Test
    void deleteProductWithMovementsRejected() {
        Supplier s = acme();
        Product p = product("PEN", "Pen", "Office", s.id());
        movements.save(new StockMovement(1, p.id(), MovementType.IN, 5, LocalDateTime.now(), ""));
        assertThrows(BusinessRuleException.class, () -> productService.delete(p.id()));
    }

    @Test
    void deleteProductWithoutMovementsWorks() {
        Supplier s = acme();
        Product p = product("PEN", "Pen", "Office", s.id());
        productService.delete(p.id());
        assertTrue(productService.find(p.id()).isEmpty());
    }

    @Test
    void searchByNameIgnoresCase() {
        Supplier s = acme();
        product("PEN", "Blue Pen", "Office", s.id());
        product("NTB", "Notebook", "Office", s.id());
        List<Product> result = productService.search("PEN", null, null, false);
        assertEquals(1, result.size());
        assertEquals("Blue Pen", result.get(0).name());
    }

    @Test
    void searchCombinesCategoryAndLowStock() {
        Supplier s = acme();
        Product pen = product("PEN", "Pen", "Office", s.id());
        Product pencil = product("PCL", "Pencil", "Office", s.id());
        Product chair = product("CHR", "Chair", "Furniture", s.id());
        products.save(pen.withQuantity(2));      // low, Office
        products.save(pencil.withQuantity(50));  // not low
        products.save(chair.withQuantity(1));    // low, but other category

        List<Product> result = productService.search(null, "office", null, true);
        assertEquals(List.of(pen.id()), result.stream().map(Product::id).toList());
    }
}