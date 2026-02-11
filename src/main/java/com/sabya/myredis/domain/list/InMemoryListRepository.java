package com.sabya.myredis.domain.list;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.keyspace.Database;

import java.util.List;
import java.util.Optional;

public class InMemoryListRepository implements ListRepository {

    private final Database database;

    public InMemoryListRepository(Database database) {
        this.database = database;
    }

    private ListValue getOrCreate(String key) {
        return database.get(key)
                .filter(v -> v instanceof ListValue)
                .map(v -> (ListValue) v)
                .orElseGet(() -> {
                    ListValue newList = new ListValue();
                    database.put(key, newList);
                    return newList;
                });
    }

    @Override
    public void lpush(String key, String... elements) {
        ListValue list = getOrCreate(key);
        for (String e : elements) {
            list.addFirst(e);
        }
    }

    @Override
    public void rpush(String key, String... elements) {
        ListValue list = getOrCreate(key);
        for (String e : elements) {
            list.addLast(e);
        }
    }

    @Override
    public Optional<String> lpop(String key) {
        Optional<Value> opt = database.get(key);
        if (opt.isEmpty() || !(opt.get() instanceof ListValue list)) {
            return Optional.empty();
        }
        String removed = list.removeFirst();
        if (list.size() == 0) {
            database.delete(key);
        }
        return removed == null ? Optional.empty() : Optional.of(removed);
    }

    @Override
    public Optional<String> rpop(String key) {
        Optional<Value> opt = database.get(key);
        if (opt.isEmpty() || !(opt.get() instanceof ListValue list)) {
            return Optional.empty();
        }
        String removed = list.removeLast();
        if (list.size() == 0) {
            database.delete(key);
        }
        return removed == null ? Optional.empty() : Optional.of(removed);
    }

    @Override
    public List<String> lrange(String key, int start, int end) {
        return database.get(key)
                .filter(v -> v instanceof ListValue)
                .map(v -> ((ListValue) v).range(start, end))
                .orElse(List.of());
    }

    @Override
    public long llen(String key) {
        return database.get(key)
                .filter(v -> v instanceof ListValue)
                .map(v -> (long) ((ListValue) v).size())
                .orElse(0L);
    }
}
