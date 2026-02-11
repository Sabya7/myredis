package com.sabya.myredis.application.service;

import com.sabya.myredis.config.RedisConfig;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.keyspace.KeyspaceManager;
import com.sabya.myredis.infrastructure.persistence.RdbReader;
import com.sabya.myredis.infrastructure.persistence.RdbWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class SnapshotService {

    private static final Logger log = LoggerFactory.getLogger(SnapshotService.class);

    private final KeyspaceManager keyspaceManager;
    private final RedisConfig config;
    private final RdbWriter writer = new RdbWriter();
    private final RdbReader reader = new RdbReader();
    private final AtomicBoolean saveInProgress = new AtomicBoolean(false);
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "rdb-bgsave");
        t.setDaemon(true);
        return t;
    });

    public SnapshotService(KeyspaceManager keyspaceManager, RedisConfig config) {
        this.keyspaceManager = keyspaceManager;
        this.config = config;
    }

    public void save() throws IOException {
        if (!saveInProgress.compareAndSet(false, true)) {
            throw new IllegalStateException("Background save already in progress");
        }
        try {
            doSave();
        } finally {
            saveInProgress.set(false);
        }
    }

    public String bgsave() {
        if (!saveInProgress.compareAndSet(false, true)) {
            return "Background save already in progress";
        }
        executor.submit(() -> {
            try {
                doSave();
                log.info("Background save completed");
            } catch (Exception e) {
                log.error("Background save failed", e);
            } finally {
                saveInProgress.set(false);
            }
        });
        return "Background saving started";
    }

    private void doSave() throws IOException {
        String dir = config.getPersistence().getRdb().getDir();
        String filename = config.getPersistence().getRdb().getFilename();
        Path path = Paths.get(dir, filename);
        Database[] dbs = new Database[keyspaceManager.getDatabaseCount()];
        for (int i = 0; i < dbs.length; i++) {
            dbs[i] = keyspaceManager.getDatabase(i);
        }
        writer.writeSnapshot(dbs, path.toString());
    }

    public void loadSnapshotIfExists() {
        String dir = config.getPersistence().getRdb().getDir();
        String filename = config.getPersistence().getRdb().getFilename();
        Path path = Paths.get(dir, filename);
        try {
            Database[] dbs = reader.readSnapshot(path.toString());
            for (int i = 0; i < dbs.length && i < keyspaceManager.getDatabaseCount(); i++) {
                Database loaded = dbs[i];
                Database target = keyspaceManager.getDatabase(i);
                target.clear();
                loaded.getStoreSnapshot().forEach(target::put);
                loaded.getExpiresSnapshot().forEach(target::expire);
            }
        } catch (IOException e) {
            log.debug("No snapshot to load: {}", e.getMessage());
        }
    }

    public boolean isSaveInProgress() {
        return saveInProgress.get();
    }
}
