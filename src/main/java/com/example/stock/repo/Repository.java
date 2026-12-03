package com.example.stock.repo;

import java.util.List;
import java.util.Optional;

public interface Repository<T, ID> {

    T save(T entity);                 // insert or replace (same id replaces)

    Optional<T> findById(ID id);      // empty if not found, never null

    List<T> findAll();                // no guaranteed order: callers sort

    boolean deleteById(ID id);        // true if something was deleted
}