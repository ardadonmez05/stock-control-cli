package com.example.stock.repo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import com.example.stock.storage.Csv;
import com.example.stock.storage.CsvCodec;
import com.example.stock.storage.SafeFileWriter;
import com.example.stock.storage.StorageException;

/** A repository kept in memory and stored in one CSV file. Call load() at startup, flush() to save. */
public class FileRepository<T, ID extends Comparable<ID>> implements Repository<T, ID> {

    private final Path file;
    private final CsvCodec<T> codec;
    private final Function<T, ID> idOf;
    private final Map<ID, T> store = new ConcurrentHashMap<>();
    private final AtomicBoolean dirty = new AtomicBoolean(false);

    public FileRepository(Path file, CsvCodec<T> codec, Function<T, ID> idOf) {
        this.file = file;
        this.codec = codec;
        this.idOf = idOf;
    }

    @Override
    public T save(T entity) {
        store.put(idOf.apply(entity), entity);
        dirty.set(true);
        return entity;
    }

    @Override
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public boolean deleteById(ID id) {
        boolean removed = store.remove(id) != null;
        if (removed) {
            dirty.set(true);
        }
        return removed;
    }

    /** Reads the file. A missing file means "no data yet". A damaged file throws StorageException. */
    public void load() {
        String name = file.getFileName().toString();
        List<String> lines;
        try {
            lines = SafeFileWriter.readLines(file);
        } catch (IOException e) {
            throw new StorageException("Cannot read " + name + ": " + e.getMessage(), e);
        }

        store.clear();
        if (!lines.isEmpty()) {
            String expected = Csv.format(codec.header());
            if (!lines.get(0).equals(expected)) {
                throw new StorageException(name + " line 1: unexpected header (expected: " + expected + ")");
            }
        }
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            try {
                T entity = codec.decode(Csv.parse(lines.get(i)));
                if (store.putIfAbsent(idOf.apply(entity), entity) != null) {
                    throw new IllegalArgumentException("duplicate id " + idOf.apply(entity));
                }
            } catch (RuntimeException e) {
                throw new StorageException(name + " line " + (i + 1) + ": " + e.getMessage(), e);
            }
        }
        dirty.set(false);
    }

    /** Writes the file if anything changed since the last load or flush. */
    public synchronized void flush() {
        if (!dirty.getAndSet(false)) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add(Csv.format(codec.header()));
        store.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> Csv.format(codec.encode(entry.getValue())))
                .forEach(lines::add);
        try {
            SafeFileWriter.writeLines(file, lines);
        } catch (IOException e) {
            dirty.set(true);   // nothing was saved: try again at the next flush
            throw new StorageException("Cannot write " + file.getFileName() + ": " + e.getMessage(), e);
        }
    }
}