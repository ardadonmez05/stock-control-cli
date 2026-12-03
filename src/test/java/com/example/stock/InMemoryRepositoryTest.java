package com.example.stock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.example.stock.model.Supplier;
import com.example.stock.repo.InMemoryRepository;
import com.example.stock.repo.Repository;

class InMemoryRepositoryTest {

    private final Repository<Supplier, Integer> repo = new InMemoryRepository<>(Supplier::id);

    private Supplier supplier(int id, String name) {
        return new Supplier(id, name, "a@b.com", "Ankara");
    }

    @Test
    void savedEntityCanBeFound() {
        repo.save(supplier(1, "Acme"));
        assertEquals("Acme", repo.findById(1).orElseThrow().name());
    }

    @Test
    void missingIdGivesEmptyOptional() {
        assertTrue(repo.findById(99).isEmpty());
    }

    @Test
    void savingSameIdReplacesEntity() {
        repo.save(supplier(1, "Acme"));
        repo.save(supplier(1, "New Name"));
        assertEquals(1, repo.findAll().size());
        assertEquals("New Name", repo.findById(1).orElseThrow().name());
    }

    @Test
    void deleteRemovesEntity() {
        repo.save(supplier(1, "Acme"));
        assertTrue(repo.deleteById(1));
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void deletingMissingIdReturnsFalse() {
        assertFalse(repo.deleteById(42));
    }
}