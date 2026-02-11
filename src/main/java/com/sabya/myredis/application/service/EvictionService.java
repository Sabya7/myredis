package com.sabya.myredis.application.service;

import com.sabya.myredis.config.RedisConfig;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.keyspace.KeyspaceManager;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class EvictionService {

    private final KeyspaceManager keyspaceManager;
    private final RedisConfig config;

    public EvictionService(KeyspaceManager keyspaceManager, RedisConfig config) {
        this.keyspaceManager = keyspaceManager;
        this.config = config;
    }

    /** Call after writes; evicts one LRU key when total keys exceed maxMemory (used as key limit when set). */
    public void evictIfNeeded() {
        long maxKeys = config.getMemory().getMaxMemory();
        if (maxKeys <= 0) return;
        int sampleSize = Math.max(1, config.getMemory().getMaxMemorySamples());

        int totalKeys = 0;
        for (int i = 0; i < keyspaceManager.getDatabaseCount(); i++) {
            totalKeys += keyspaceManager.getDatabase(i).keyCount();
        }
        if (totalKeys <= maxKeys) return;

        for (int i = 0; i < keyspaceManager.getDatabaseCount(); i++) {
            Database db = keyspaceManager.getDatabase(i);
            Optional<String> key = db.getLRUEvictionCandidate(sampleSize);
            if (key.isPresent()) {
                db.delete(key.get());
                return;
            }
        }
    }
}
