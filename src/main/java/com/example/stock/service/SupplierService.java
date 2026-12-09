package com.example.stock.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.example.stock.model.Product;
import com.example.stock.model.Supplier;
import com.example.stock.repo.Repository;
import com.example.stock.util.IdGenerator;

public class SupplierService {

    private final Repository<Supplier, Integer> suppliers;
    private final Repository<Product, Integer> products;
    private final IdGenerator ids;

    public SupplierService(Repository<Supplier, Integer> suppliers,
                           Repository<Product, Integer> products,
                           IdGenerator ids) {
        this.suppliers = suppliers;
        this.products = products;
        this.ids = ids;
    }

    public synchronized Supplier add(String name, String email, String city) {
        return suppliers.save(new Supplier(ids.next(), name, email, city));
    }

    public Optional<Supplier> find(int id) {
        return suppliers.findById(id);
    }

    public List<Supplier> list() {
        return suppliers.findAll().stream()
                .sorted(Comparator.comparing(Supplier::name))
                .toList();
    }

    public synchronized Supplier update(int id, String name, String email, String city) {
        require(id);
        return suppliers.save(new Supplier(id, name, email, city));
    }

    public synchronized void delete(int id) {
        Supplier supplier = require(id);
        boolean hasProducts = products.findAll().stream()
                .anyMatch(p -> p.supplierId() == id);
        if (hasProducts) {
            throw new BusinessRuleException(
                    "Supplier " + supplier.name() + " still has products and cannot be deleted");
        }
        suppliers.deleteById(id);
    }

    private Supplier require(int id) {
        return suppliers.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Supplier " + id + " not found"));
    }
}