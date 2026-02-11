package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.command.DelCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DelCommandHandlerTest {

    private DelCommandHandler handler;
    private Database database;

    @BeforeEach
    void setUp() {
        handler = new DelCommandHandler();
        database = new Database();
    }

    @Test
    void handle_singleKey_deletesAndReturns1() {
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        repo.set("k1", "v1", com.sabya.myredis.domain.common.Expiration.NONE);
        
        DelCommand cmd = new DelCommand("k1");
        Object result = handler.handle(cmd, database, null);
        assertEquals(1, result);
        assertTrue(repo.get("k1").isEmpty());
    }

    @Test
    void handle_multipleKeys_deletesAll() {
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        repo.set("k1", "v1", com.sabya.myredis.domain.common.Expiration.NONE);
        repo.set("k2", "v2", com.sabya.myredis.domain.common.Expiration.NONE);
        repo.set("k3", "v3", com.sabya.myredis.domain.common.Expiration.NONE);
        
        DelCommand cmd = new DelCommand("k1", "k2", "k3");
        Object result = handler.handle(cmd, database, null);
        assertEquals(3, result);
        assertTrue(repo.get("k1").isEmpty());
        assertTrue(repo.get("k2").isEmpty());
        assertTrue(repo.get("k3").isEmpty());
    }

    @Test
    void handle_missingKey_returns0() {
        DelCommand cmd = new DelCommand("missing");
        Object result = handler.handle(cmd, database, null);
        assertEquals(0, result);
    }

    @Test
    void handle_mixedExistingAndMissing_countsOnlyDeleted() {
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        repo.set("k1", "v1", com.sabya.myredis.domain.common.Expiration.NONE);
        
        DelCommand cmd = new DelCommand("k1", "missing");
        Object result = handler.handle(cmd, database, null);
        assertEquals(1, result);
    }
}
