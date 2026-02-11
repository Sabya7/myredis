package com.sabya.myredis.application.service;

import com.sabya.myredis.infrastructure.network.ClientConnection;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WatchService {

    private final ConcurrentHashMap<String, Set<ClientConnection>> keyToWatchers = new ConcurrentHashMap<>();

    public void watch(ClientConnection client, Set<String> keys) {
        client.getWatchedKeys().addAll(keys);
        for (String key : keys) {
            keyToWatchers.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet()).add(client);
        }
    }

    public void notifyKeyModified(String key) {
        Set<ClientConnection> watchers = keyToWatchers.get(key);
        if (watchers != null) {
            watchers.forEach(c -> c.setDirty(true));
        }
    }

    public void unwatch(ClientConnection client) {
        for (String key : client.getWatchedKeys()) {
            Set<ClientConnection> set = keyToWatchers.get(key);
            if (set != null) {
                set.remove(client);
            }
        }
        client.getWatchedKeys().clear();
    }
}
