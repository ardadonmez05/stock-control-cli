package com.example.stock.model;

import com.example.stock.util.Check;

public record Supplier(int id, String name, String email, String city) {

    public Supplier {
        id = Check.positive(id, "id");
        name = Check.notBlank(name, "name");
        email = Check.email(email);
        city = Check.notBlank(city, "city");
    }
}