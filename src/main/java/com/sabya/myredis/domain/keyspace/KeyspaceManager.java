package com.sabya.myredis.domain.keyspace;

import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Component;

@Component
public class KeyspaceManager {

    private static final int DEFAULT_DATABASE_COUNT = 16;

    private final Database[] databases;

    public KeyspaceManager() {
        this(DEFAULT_DATABASE_COUNT);
    }

    public KeyspaceManager(int databaseCount) {
        this.databases = new Database[databaseCount];
        for (int i = 0; i < databaseCount; i++) {
            databases[i] = new Database();
        }
    }

    public Database getDatabase(int index) {
        if (index < 0 || index >= databases.length) {
            throw new IllegalArgumentException("Database index out of range: " + index + " (valid: 0-" + (databases.length - 1) + ")");
        }
        return databases[index];
    }

    public void selectDatabase(ClientConnection client, int index) {
        client.setCurrentDatabase(getDatabase(index));
    }

    public int getDatabaseCount() {
        return databases.length;
    }
}
