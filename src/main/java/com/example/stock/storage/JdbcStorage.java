package com.example.stock.storage;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.function.Supplier;

import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.repo.JdbcMovementRepository;
import com.example.stock.repo.JdbcProductRepository;
import com.example.stock.repo.JdbcSupplierRepository;
import com.example.stock.repo.Repository;

public class JdbcStorage implements TransactionManager, AutoCloseable {

    private final Connection connection;
    private final Repository<com.example.stock.model.Supplier, Integer> suppliers;
    private final Repository<Product, Integer> products;
    private final Repository<StockMovement, Integer> movements;

    public JdbcStorage(Path dataDir) {
        this("jdbc:h2:" + dataDir.toAbsolutePath().normalize().resolve("stock"));
    }

    public JdbcStorage(String jdbcUrl) {
        try {
            this.connection = DriverManager.getConnection(jdbcUrl, "sa", "");
            initSchema();
        } catch (SQLException e) {
            throw new StorageException("Cannot open database: " + e.getMessage(), e);
        }
        this.suppliers = new JdbcSupplierRepository(connection);
        this.products = new JdbcProductRepository(connection);
        this.movements = new JdbcMovementRepository(connection);
    }

    private void initSchema() throws SQLException {
        String createSuppliers = """
                CREATE TABLE IF NOT EXISTS suppliers (
                    id INT PRIMARY KEY,
                    name VARCHAR(255) NOT NULL,
                    email VARCHAR(255) NOT NULL,
                    city VARCHAR(255) NOT NULL
                )
                """;
        String createProducts = """
                CREATE TABLE IF NOT EXISTS products (
                    id INT PRIMARY KEY,
                    sku VARCHAR(100) NOT NULL,
                    name VARCHAR(255) NOT NULL,
                    category VARCHAR(255) NOT NULL,
                    supplier_id INT NOT NULL,
                    unit_price DOUBLE NOT NULL,
                    quantity INT NOT NULL,
                    reorder_level INT NOT NULL,
                    FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
                )
                """;
        String createMovements = """
                CREATE TABLE IF NOT EXISTS movements (
                    id INT PRIMARY KEY,
                    product_id INT NOT NULL,
                    type VARCHAR(10) NOT NULL,
                    quantity INT NOT NULL,
                    timestamp TIMESTAMP NOT NULL,
                    note VARCHAR(500) NOT NULL,
                    FOREIGN KEY (product_id) REFERENCES products(id)
                )
                """;

        for (String ddl : new String[]{createSuppliers, createProducts, createMovements}) {
            try (PreparedStatement ps = connection.prepareStatement(ddl)) {
                ps.execute();
            }
        }
    }

    public Repository<com.example.stock.model.Supplier, Integer> suppliers() {
        return suppliers;
    }

    public Repository<Product, Integer> products() {
        return products;
    }

    public Repository<StockMovement, Integer> movements() {
        return movements;
    }

    @Override
    public synchronized <T> T inTransaction(Supplier<T> action) {
        try {
            connection.setAutoCommit(false);
            T result = action.get();
            connection.commit();
            return result;
        } catch (RuntimeException e) {
            rollbackQuietly(e);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(e);
            throw new StorageException("Transaction failed: " + e.getMessage(), e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ignored) {
                // ignore restore error
            }
        }
    }

    private void rollbackQuietly(Throwable cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new StorageException("Cannot close database: " + e.getMessage(), e);
        }
    }
}