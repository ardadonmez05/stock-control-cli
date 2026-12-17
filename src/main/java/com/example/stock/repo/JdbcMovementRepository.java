package com.example.stock.repo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.example.stock.model.MovementType;
import com.example.stock.model.StockMovement;
import com.example.stock.storage.StorageException;

public class JdbcMovementRepository implements Repository<StockMovement, Integer> {

    private final Connection connection;

    public JdbcMovementRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
    public StockMovement save(StockMovement movement) {
        String sql = """
                MERGE INTO movements (id, product_id, type, quantity, timestamp, note)
                KEY (id) VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, movement.id());
            ps.setInt(2, movement.productId());
            ps.setString(3, movement.type().name());
            ps.setInt(4, movement.quantity());
            ps.setTimestamp(5, Timestamp.valueOf(movement.timestamp()));
            ps.setString(6, movement.note());
            ps.executeUpdate();
            return movement;
        } catch (SQLException e) {
            throw new StorageException("Cannot save movement " + movement.id() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<StockMovement> findById(Integer id) {
        String sql = "SELECT id, product_id, type, quantity, timestamp, note FROM movements WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new StorageException("Cannot read movement " + id + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<StockMovement> findAll() {
        String sql = "SELECT id, product_id, type, quantity, timestamp, note FROM movements";
        List<StockMovement> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new StorageException("Cannot list movements: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM movements WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new StorageException("Cannot delete movement " + id + ": " + e.getMessage(), e);
        }
    }

    private StockMovement map(ResultSet rs) throws SQLException {
        return new StockMovement(
                rs.getInt("id"),
                rs.getInt("product_id"),
                MovementType.valueOf(rs.getString("type")),
                rs.getInt("quantity"),
                rs.getTimestamp("timestamp").toLocalDateTime(),
                rs.getString("note"));
    }
}