package com.sabya.myredis.domain.set;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.keyspace.Database;

import java.util.Set;

public class InMemorySetRepository implements SetRepository {

    private final Database database;

    public InMemorySetRepository(Database database) {
        this.database = database;
    }

    private SetValue getOrCreate(String key) {
        return database.get(key)
                .filter(v -> v instanceof SetValue)
                .map(v -> (SetValue) v)
                .orElseGet(() -> {
                    SetValue s = new SetValue();
                    database.put(key, s);
                    return s;
                });
    }

    @Override
    public long sadd(String key, String... members) {
        SetValue set = getOrCreate(key);
        long added = 0;
        for (String m : members) {
            if (set.add(m)) added++;
        }
        return added;
    }

    @Override
    public Set<String> smembers(String key) {
        return database.get(key)
                .filter(v -> v instanceof SetValue)
                .map(v -> ((SetValue) v).getAll())
                .orElse(Set.of());
    }

    @Override
    public boolean sismember(String key, String member) {
        return database.get(key)
                .filter(v -> v instanceof SetValue)
                .map(v -> ((SetValue) v).contains(member))
                .orElse(false);
    }

    @Override
    public long scard(String key) {
        return database.get(key)
                .filter(v -> v instanceof SetValue)
                .map(v -> (long) ((SetValue) v).size())
                .orElse(0L);
    }

    @Override
    public long srem(String key, String... members) {
        return database.get(key)
                .filter(v -> v instanceof SetValue)
                .map(v -> (SetValue) v)
                .map(set -> {
                    long removed = 0;
                    for (String m : members) {
                        if (set.remove(m)) removed++;
                    }
                    return removed;
                })
                .orElse(0L);
    }
}
