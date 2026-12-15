package com.example.stock.cli;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.ToIntFunction;

import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.repo.InMemoryRepository;
import com.example.stock.repo.Repository;
import com.example.stock.service.ProductService;
import com.example.stock.service.ReportService;
import com.example.stock.service.StockService;
import com.example.stock.service.SupplierService;
import com.example.stock.storage.AutoSaver;
import com.example.stock.storage.FileStorage;
import com.example.stock.storage.StorageException;
import com.example.stock.util.IdGenerator;

public final class App {

    private App() {}

    /** Runs the program with file storage. Returns the exit code: 0 = fine, 1 = storage problem. */
    public static int run(Path dataDir, InputStream in, PrintStream out, PrintStream err) {
        FileStorage storage = new FileStorage(dataDir);
        try {
            storage.load();
        } catch (StorageException e) {
            err.println("Error: " + e.getMessage());
            err.println("The program did not start, so your data files stay untouched. "
                    + "Fix or remove that file and start again.");
            return 1;
        }

        try (AutoSaver ignored = new AutoSaver(storage::flush, Duration.ofSeconds(60), err)) {
            createShell(storage.suppliers(), storage.products(), storage.movements(), in, out, err).run();
        }

        try {
            storage.flush();
        } catch (StorageException e) {
            err.println("Error: could not save data: " + e.getMessage());
            return 1;
        }
        return 0;
    }

    /** In-memory version, used by tests. */
    public static Shell createShell(InputStream in, PrintStream out, PrintStream err) {
        return createShell(new InMemoryRepository<>(Supplier::id),
                new InMemoryRepository<>(Product::id),
                new InMemoryRepository<>(StockMovement::id), in, out, err);
    }

    public static Shell createShell(Repository<Supplier, Integer> supplierRepo,
                                    Repository<Product, Integer> productRepo,
                                    Repository<StockMovement, Integer> movementRepo,
                                    InputStream in, PrintStream out, PrintStream err) {
        // new ids continue after the highest id that was loaded
        SupplierService suppliers = new SupplierService(supplierRepo, productRepo,
                new IdGenerator(maxId(supplierRepo, Supplier::id)));
        ProductService products = new ProductService(productRepo, supplierRepo, movementRepo,
                new IdGenerator(maxId(productRepo, Product::id)));
        StockService stock = new StockService(productRepo, movementRepo,
                new IdGenerator(maxId(movementRepo, StockMovement::id)));

        CommandRegistry registry = new CommandRegistry();
        registry.register(new StockCommands(suppliers, products, stock, new ReportService()));
        return new Shell(registry, in, out, err);
    }

    private static <T> int maxId(Repository<T, Integer> repo, ToIntFunction<T> idOf) {
        return repo.findAll().stream().mapToInt(idOf).max().orElse(0);
    }
}