package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.command.Command;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncrCommandHandlerTest {

    private IncrCommandHandler handler;
    private Database database;

    @BeforeEach
    void setUp() {
        handler = new IncrCommandHandler();
        database = new Database();
    }

    @Test
    void handle_missingKey_createsWith1() {
        Command cmd = new Command("INCR", List.of("counter")) {};
        Object result = handler.handle(cmd, database, null);
        assertEquals(1L, result);
        
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        assertEquals("1", repo.get("counter").orElse(null));
    }

    @Test
    void handle_existingInteger_increments() {
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        repo.set("counter", "10", com.sabya.myredis.domain.common.Expiration.NONE);
        
        Command cmd = new Command("INCR", List.of("counter")) {};
        Object result = handler.handle(cmd, database, null);
        assertEquals(11L, result);
        assertEquals("11", repo.get("counter").orElse(null));
    }

    @Test
    void handle_nonIntegerValue_throws() {
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        repo.set("k", "not-a-number", com.sabya.myredis.domain.common.Expiration.NONE);
        
        Command cmd = new Command("INCR", List.of("k")) {};
        assertThrows(IllegalArgumentException.class, () -> handler.handle(cmd, database, null));
    }

    @Test
    void handle_missingKeyArg_throws() {
        Command cmd = new Command("INCR", List.of()) {};
        assertThrows(IllegalArgumentException.class, () -> handler.handle(cmd, database, null));
    }
}
