package com.example.stock.storage;

import java.nio.file.Path;
import java.util.List;

import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.repo.FileRepository;

public class FileStorage {

    private final FileRepository<Supplier, Integer> suppliers;
    private final FileRepository<Product, Integer> products;
    private final FileRepository<StockMovement, Integer> movements;
    private final List<FileRepository<?, ?>> all;

    public FileStorage(Path dataDir) {
        suppliers = new FileRepository<>(dataDir.resolve("suppliers.csv"), Codecs.SUPPLIER, Supplier::id);
        products = new FileRepository<>(dataDir.resolve("products.csv"), Codecs.PRODUCT, Product::id);
        movements = new FileRepository<>(dataDir.resolve("movements.csv"), Codecs.MOVEMENT, StockMovement::id);
        all = List.of(suppliers, products, movements);
    }

    public FileRepository<Supplier, Integer> suppliers() {
        return suppliers;
    }

    public FileRepository<Product, Integer> products() {
        return products;
    }

    public FileRepository<StockMovement, Integer> movements() {
        return movements;
    }

    public void load() {
        all.forEach(FileRepository::load);
    }

    /** Saves all three files. If one fails the others are still tried; the first error is thrown. */
    public void flush() {
        StorageException first = null;
        for (FileRepository<?, ?> repo : all) {
            try {
                repo.flush();
            } catch (StorageException e) {
                if (first == null) {
                    first = e;
                } else {
                    first.addSuppressed(e);
                }
            }
        }
        if (first != null) {
            throw first;
        }
    }
}