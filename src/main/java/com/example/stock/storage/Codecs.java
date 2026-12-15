package com.example.stock.storage;

import java.time.LocalDateTime;
import java.util.List;

import com.example.stock.model.MovementType;
import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;

public final class Codecs {

    private Codecs() {}

    public static final CsvCodec<Supplier> SUPPLIER = new CsvCodec<>(
            List.of("id", "name", "email", "city"),
            s -> List.of(String.valueOf(s.id()), s.name(), s.email(), s.city()),
            f -> new Supplier(Integer.parseInt(f.get(0)), f.get(1), f.get(2), f.get(3)));

    public static final CsvCodec<Product> PRODUCT = new CsvCodec<>(
            List.of("id", "sku", "name", "category", "supplierId", "unitPrice", "quantity", "reorderLevel"),
            p -> List.of(String.valueOf(p.id()), p.sku(), p.name(), p.category(),
                    String.valueOf(p.supplierId()), String.valueOf(p.unitPrice()),
                    String.valueOf(p.quantity()), String.valueOf(p.reorderLevel())),
            f -> new Product(Integer.parseInt(f.get(0)), f.get(1), f.get(2), f.get(3),
                    Integer.parseInt(f.get(4)), Double.parseDouble(f.get(5)),
                    Integer.parseInt(f.get(6)), Integer.parseInt(f.get(7))));

    public static final CsvCodec<StockMovement> MOVEMENT = new CsvCodec<>(
            List.of("id", "productId", "type", "quantity", "timestamp", "note"),
            m -> List.of(String.valueOf(m.id()), String.valueOf(m.productId()), m.type().name(),
                    String.valueOf(m.quantity()), m.timestamp().toString(), m.note()),
            f -> new StockMovement(Integer.parseInt(f.get(0)), Integer.parseInt(f.get(1)),
                    MovementType.valueOf(f.get(2)), Integer.parseInt(f.get(3)),
                    LocalDateTime.parse(f.get(4)), f.get(5)));
}