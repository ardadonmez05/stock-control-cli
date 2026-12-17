package com.example.stock.repo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.example.stock.model.Supplier;
import com.example.stock.storage.StorageException;

public class JdbcSupplierRepository implements Repository<Supplier, Integer> {

    private final Connection connection;

    public JdbcSupplierRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Supplier save(Supplier supplier) {
        String sql = "MERGE INTO suppliers (id, name, email, city) KEY (id) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, supplier.id());
            ps.setString(2, supplier.name());
            ps.setString(3, supplier.email());
            ps.setString(4, supplier.city());
            ps.executeUpdate();
            return supplier;
        } catch (SQLException e) {
            throw new StorageException("Cannot save supplier " + supplier.id() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Supplier> findById(Integer id) {
        String sql = "SELECT id, name, email, city FROM suppliers WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new StorageException("Cannot read supplier " + id + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<Supplier> findAll() {
        String sql = "SELECT id, name, email, city FROM suppliers";
        List<Supplier> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new StorageException("Cannot list suppliers: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM suppliers WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new StorageException("Cannot delete supplier " + id + ": " + e.getMessage(), e);
        }
    }

    private Supplier map(ResultSet rs) throws SQLException {
        return new Supplier(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("city"));
    }
}