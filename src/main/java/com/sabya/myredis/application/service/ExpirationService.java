package com.sabya.myredis.application.service;

import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.keyspace.KeyspaceManager;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExpirationService {

    private final List<Database> databases = new ArrayList<>();
    private final KeyspaceManager keyspaceManager;

    public ExpirationService(KeyspaceManager keyspaceManager) {
        this.keyspaceManager = keyspaceManager;
    }

    @PostConstruct
    public void registerDatabases() {
        for (int i = 0; i < keyspaceManager.getDatabaseCount(); i++) {
            databases.add(keyspaceManager.getDatabase(i));
        }
    }

    public void registerDatabase(Database database) {
        this.databases.add(database);
    }

    @Scheduled(fixedDelay = 100)
    public void evictExpired() {
        for (Database db : databases) {
            for (String key : db.getKeysWithExpiration()) {
                if (db.isExpired(key)) {
                    db.delete(key);
                }
            }
        }
    }
}
