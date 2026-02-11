package com.sabya.myredis.domain.hash;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.keyspace.Database;

import java.util.Map;
import java.util.Optional;

public class InMemoryHashRepository implements HashRepository {

    private final Database database;

    public InMemoryHashRepository(Database database) {
        this.database = database;
    }

    private HashValue getOrCreate(String key) {
        return database.get(key)
                .filter(v -> v instanceof HashValue)
                .map(v -> (HashValue) v)
                .orElseGet(() -> {
                    HashValue h = new HashValue();
                    database.put(key, h);
                    return h;
                });
    }

    @Override
    public int hset(String key, String field, String value) {
        HashValue h = getOrCreate(key);
        boolean wasNew = !h.containsField(field);
        h.put(field, value);
        return wasNew ? 1 : 0;
    }

    @Override
    public Optional<String> hget(String key, String field) {
        return database.get(key)
                .filter(v -> v instanceof HashValue)
                .map(v -> (HashValue) v)
                .flatMap(h -> Optional.ofNullable(h.get(field)));
    }

    @Override
    public Map<String, String> hgetall(String key) {
        return database.get(key)
                .filter(v -> v instanceof HashValue)
                .map(v -> ((HashValue) v).getAll())
                .orElse(Map.of());
    }

    @Override
    public boolean hdel(String key, String field) {
        return database.get(key)
                .filter(v -> v instanceof HashValue)
                .map(v -> (HashValue) v)
                .map(h -> h.remove(field) != null)
                .orElse(false);
    }

    @Override
    public long hlen(String key) {
        return database.get(key)
                .filter(v -> v instanceof HashValue)
                .map(v -> (long) ((HashValue) v).size())
                .orElse(0L);
    }
}
