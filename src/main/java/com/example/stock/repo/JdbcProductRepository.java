package com.example.stock.repo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.example.stock.model.Product;
import com.example.stock.storage.StorageException;

public class JdbcProductRepository implements Repository<Product, Integer> {

    private final Connection connection;

    public JdbcProductRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Product save(Product product) {
        String sql = """
                MERGE INTO products (id, sku, name, category, supplier_id, unit_price, quantity, reorder_level)
                KEY (id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, product.id());
            ps.setString(2, product.sku());
            ps.setString(3, product.name());
            ps.setString(4, product.category());
            ps.setInt(5, product.supplierId());
            ps.setDouble(6, product.unitPrice());
            ps.setInt(7, product.quantity());
            ps.setInt(8, product.reorderLevel());
            ps.executeUpdate();
            return product;
        } catch (SQLException e) {
            throw new StorageException("Cannot save product " + product.id() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Product> findById(Integer id) {
        String sql = """
                SELECT id, sku, name, category, supplier_id, unit_price, quantity, reorder_level
                FROM products WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new StorageException("Cannot read product " + id + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<Product> findAll() {
        String sql = """
                SELECT id, sku, name, category, supplier_id, unit_price, quantity, reorder_level
                FROM products
                """;
        List<Product> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new StorageException("Cannot list products: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new StorageException("Cannot delete product " + id + ": " + e.getMessage(), e);
        }
    }

    private Product map(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("id"),
                rs.getString("sku"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getInt("supplier_id"),
                rs.getDouble("unit_price"),
                rs.getInt("quantity"),
                rs.getInt("reorder_level"));
    }
}