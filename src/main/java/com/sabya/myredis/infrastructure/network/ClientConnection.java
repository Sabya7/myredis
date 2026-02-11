package com.sabya.myredis.infrastructure.network;

import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Setter
@Getter
public class ClientConnection {

    private Database currentDatabase;
    private boolean authenticated;
    private boolean transactionMode;
    private final List<Command> queuedCommands = new ArrayList<>();
    private final Set<String> watchedKeys = new HashSet<>();
    private boolean dirty;

    public ClientConnection(Database initialDatabase) {
        this.currentDatabase = initialDatabase;
        this.authenticated = false;
        this.transactionMode = false;
    }

    public void clearTransaction() {
        transactionMode = false;
        queuedCommands.clear();
        watchedKeys.clear();
        dirty = false;
    }
}
