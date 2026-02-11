package com.sabya.myredis.application.query.handler;

import com.sabya.myredis.application.query.query.GetQuery;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GetQueryHandlerTest {

    private GetQueryHandler handler;
    private Database database;

    @BeforeEach
    void setUp() {
        handler = new GetQueryHandler();
        database = new Database();
    }

    @Test
    void handle_existingKey_returnsValue() {
        InMemoryStringRepository repo = new InMemoryStringRepository(database);
        repo.set("k1", "v1", com.sabya.myredis.domain.common.Expiration.NONE);
        
        GetQuery query = new GetQuery("k1");
        Object result = handler.handle(query, database);
        assertEquals("v1", result);
    }

    @Test
    void handle_missingKey_returnsNull() {
        GetQuery query = new GetQuery("missing");
        Object result = handler.handle(query, database);
        assertNull(result);
    }
}
