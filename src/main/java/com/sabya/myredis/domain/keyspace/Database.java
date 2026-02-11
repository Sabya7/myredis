package com.sabya.myredis.domain.keyspace;

import com.sabya.myredis.domain.common.Value;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Database {

    private final Map<String, Value> store = new ConcurrentHashMap<>();
    private final Map<String, Long> expires = new ConcurrentHashMap<>();
    private final Map<String, Long> lastAccessTime = new ConcurrentHashMap<>();

    public void put(String key, Value value) {
        store.put(key, value);
        expires.remove(key);
        lastAccessTime.put(key, System.currentTimeMillis());
    }

    public Optional<Value> get(String key) {
        if (isExpired(key)) {
            delete(key);
            return Optional.empty();
        }
        Optional<Value> v = Optional.ofNullable(store.get(key));
        v.ifPresent(__ -> lastAccessTime.put(key, System.currentTimeMillis()));
        return v;
    }

    public boolean delete(String key) {
        boolean had = store.remove(key) != null;
        expires.remove(key);
        lastAccessTime.remove(key);
        return had;
    }

    /** Clears all keys (for loading snapshot). */
    public void clear() {
        store.clear();
        expires.clear();
        lastAccessTime.clear();
    }

    /** Returns true if key exists and is not expired. Removes key if expired. */
    public boolean exists(String key) {
        if (isExpired(key)) {
            delete(key);
            return false;
        }
        return store.containsKey(key);
    }

    public void expire(String key, long timestampMillis) {
        if (store.containsKey(key)) {
            expires.put(key, timestampMillis);
        }
    }


    public boolean isExpired(String key) {
        Long expiry = expires.get(key);
        if (expiry == null) {
            return false;
        }
        return System.currentTimeMillis() >= expiry;
    }

    /** Returns remaining TTL in milliseconds, or -1 if no expiration, or 0 if expired. */
    public long ttlMillis(String key) {
        Long expiry = expires.get(key);
        if (expiry == null) return -1;
        long now = System.currentTimeMillis();
        if (now >= expiry) return 0;
        return expiry - now;
    }

    /** Keys that have an expiration set (for active eviction). */
    public Set<String> getKeysWithExpiration() {
        return Set.copyOf(expires.keySet());
    }

    /** Approximate LRU: from a random sample of keys, return the one with oldest access time. */
    public Optional<String> getLRUEvictionCandidate(int sampleSize) {
        Set<String> keys = store.keySet();
        if (keys.isEmpty()) return Optional.empty();
        List<String> keyList = new java.util.ArrayList<>(keys);
        java.util.Collections.shuffle(keyList);
        int toSample = Math.min(sampleSize, keyList.size());
        String candidate = null;
        long oldest = Long.MAX_VALUE;
        for (int i = 0; i < toSample; i++) {
            String k = keyList.get(i);
            long t = lastAccessTime.getOrDefault(k, 0L);
            if (t < oldest) {
                oldest = t;
                candidate = k;
            }
        }
        return Optional.ofNullable(candidate);
    }

    public int keyCount() {
        return store.size();
    }

    /** Snapshot of key->value for persistence (excludes expired keys at call time). */
    public Map<String, Value> getStoreSnapshot() {
        long now = System.currentTimeMillis();
        Map<String, Value> out = new HashMap<>();
        for (Map.Entry<String, Value> e : store.entrySet()) {
            Long exp = expires.get(e.getKey());
            if (exp != null && now >= exp) continue;
            out.put(e.getKey(), e.getValue());
        }
        return out;
    }

    /** Snapshot of key->expiryMillis for keys that have TTL (excludes expired at call time). */
    public Map<String, Long> getExpiresSnapshot() {
        long now = System.currentTimeMillis();
        Map<String, Long> out = new HashMap<>();
        for (Map.Entry<String, Long> e : expires.entrySet()) {
            if (now >= e.getValue() || !store.containsKey(e.getKey())) continue;
            out.put(e.getKey(), e.getValue());
        }
        return out;
    }
}
