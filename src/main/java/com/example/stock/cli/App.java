package com.example.stock.cli;

import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.repo.InMemoryRepository;
import com.example.stock.repo.Repository;
import com.example.stock.service.ProductService;
import com.example.stock.service.ReportService;
import com.example.stock.service.StockService;
import com.example.stock.service.SupplierService;
import com.example.stock.util.IdGenerator;
import java.io.InputStream;
import java.io.PrintStream;

public final class App {

    private App() {}

    public static Shell createShell(InputStream in, PrintStream out, PrintStream err) {
        Repository<Supplier, Integer> supplierRepo = new InMemoryRepository<>(Supplier::id);
        Repository<Product, Integer> productRepo = new InMemoryRepository<>(Product::id);
        Repository<StockMovement, Integer> movementRepo = new InMemoryRepository<>(StockMovement::id);

        SupplierService suppliers = new SupplierService(supplierRepo, productRepo, new IdGenerator());
        ProductService products = new ProductService(productRepo, supplierRepo, movementRepo, new IdGenerator());
        StockService stock = new StockService(productRepo, movementRepo, new IdGenerator());

        CommandRegistry registry = new CommandRegistry();
        registry.register(new StockCommands(suppliers, products, stock, new ReportService()));
        return new Shell(registry, in, out, err);
    }
}