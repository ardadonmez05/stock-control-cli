package com.example.stock.storage;

import java.util.List;
import java.util.function.Function;

public record CsvCodec<T>(List<String> header,
                          Function<T, List<String>> encoder,
                          Function<List<String>, T> decoder) {

    public List<String> encode(T value) {
        return encoder.apply(value);
    }

    public T decode(List<String> fields) {
        if (fields.size() != header.size()) {
            throw new IllegalArgumentException(
                    "expected " + header.size() + " fields but found " + fields.size());
        }
        return decoder.apply(fields);
    }
}