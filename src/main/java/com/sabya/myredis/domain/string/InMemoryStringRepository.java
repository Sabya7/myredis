package com.sabya.myredis.domain.string;

import com.sabya.myredis.domain.common.Expiration;
import com.sabya.myredis.domain.keyspace.Database;

import java.util.Optional;

public class InMemoryStringRepository implements StringRepository {

    private final Database database;

    public InMemoryStringRepository(Database database) {
        this.database = database;
    }

    @Override
    public void set(String key, String value, Expiration expiration) {
        database.put(key, new StringValue(value));
        if (!expiration.isNone()) {
            database.expire(key, expiration.expireAtMillis());
        }
    }

    @Override
    public Optional<String> get(String key) {
        return database.get(key)
                .filter(v -> v instanceof StringValue)
                .map(v -> ((StringValue) v).data());
    }

    @Override
    public boolean delete(String key) {
        return database.delete(key);
    }

    @Override
    public long increment(String key, long delta) {
        long current = get(key)
                .map(s -> {
                    try {
                        return Long.parseLong(s);
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("value is not an integer or out of range");
                    }
                })
                .orElse(0L);
        long next = current + delta;
        database.put(key, new StringValue(String.valueOf(next)));
        return next;
    }
}
