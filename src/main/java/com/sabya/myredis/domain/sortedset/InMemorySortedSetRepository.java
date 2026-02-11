package com.sabya.myredis.domain.sortedset;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.keyspace.Database;

import java.util.List;
import java.util.Optional;

public class InMemorySortedSetRepository implements SortedSetRepository {

    private final Database database;

    public InMemorySortedSetRepository(Database database) {
        this.database = database;
    }

    private SortedSetValue getOrCreate(String key) {
        return database.get(key)
                .filter(v -> v instanceof SortedSetValue)
                .map(v -> (SortedSetValue) v)
                .orElseGet(() -> {
                    SortedSetValue z = new SortedSetValue();
                    database.put(key, z);
                    return z;
                });
    }

    @Override
    public long zadd(String key, double score, String member) {
        SortedSetValue z = getOrCreate(key);
        return z.add(member, score);
    }

    @Override
    public Optional<Double> zscore(String key, String member) {
        return database.get(key)
                .filter(v -> v instanceof SortedSetValue)
                .map(v -> (SortedSetValue) v)
                .map(z -> z.getScore(member))
                .filter(s -> s != null);
    }

    @Override
    public List<String> zrange(String key, int start, int end) {
        return database.get(key)
                .filter(v -> v instanceof SortedSetValue)
                .map(v -> ((SortedSetValue) v).getRange(start, end))
                .orElse(List.of());
    }

    @Override
    public long zcard(String key) {
        return database.get(key)
                .filter(v -> v instanceof SortedSetValue)
                .map(v -> (long) ((SortedSetValue) v).size())
                .orElse(0L);
    }

    @Override
    public long zrem(String key, String... members) {
        return database.get(key)
                .filter(v -> v instanceof SortedSetValue)
                .map(v -> (SortedSetValue) v)
                .map(z -> {
                    long n = 0;
                    for (String m : members) {
                        if (z.remove(m)) n++;
                    }
                    return n;
                })
                .orElse(0L);
    }
}
