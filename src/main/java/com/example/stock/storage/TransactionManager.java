package com.example.stock.storage;

import java.util.function.Supplier;

@FunctionalInterface
public interface TransactionManager {

    <T> T inTransaction(Supplier<T> action);

    static TransactionManager noOp() {
        return Supplier::get;
    }
}