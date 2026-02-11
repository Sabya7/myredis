package com.sabya.myredis.application.command.handler;

import com.sabya.myredis.application.command.command.SetCommand;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SetCommandHandlerTest {

    private SetCommandHandler handler;
    private Database database;

    @BeforeEach
    void setUp() {
        handler = new SetCommandHandler();
        database = new Database();
    }

    @Test
    void handle_setKeyValue_storesValue() {
        SetCommand cmd = new SetCommand("k1", "v1");
        Object result = handler.handle(cmd, database, null);
        assertEquals("OK", result);
        
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        assertEquals("v1", repo.get("k1").orElse(null));
    }

    @Test
    void handle_overwritesExisting() {
        SetCommand cmd1 = new SetCommand("k1", "first");
        handler.handle(cmd1, database, null);
        SetCommand cmd2 = new SetCommand("k1", "second");
        handler.handle(cmd2, database, null);
        
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        assertEquals("second", repo.get("k1").orElse(null));
    }

    @Test
    void handle_missingKeyOrValue_throws() {
        SetCommand cmd1 = new SetCommand(java.util.List.of("k1")); // missing value (only key)
        assertThrows(IllegalArgumentException.class, () -> handler.handle(cmd1, database, null));
        
        SetCommand cmd2 = new SetCommand(java.util.List.of()); // missing key and value
        assertThrows(IllegalArgumentException.class, () -> handler.handle(cmd2, database, null));
    }
}
