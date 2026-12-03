package com.example.stock.model;

import java.time.LocalDateTime;

import com.example.stock.util.Check;

public record StockMovement(int id, int productId, MovementType type,
                            int quantity, LocalDateTime timestamp, String note) {

    public StockMovement {
        id = Check.positive(id, "id");
        productId = Check.positive(productId, "productId");
        type = Check.notNull(type, "type");
        quantity = Check.positive(quantity, "quantity");
        timestamp = Check.notNull(timestamp, "timestamp");
        note = (note == null) ? "" : note.trim();
    }
}