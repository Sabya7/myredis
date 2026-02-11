package com.sabya.myredis.application.query;

import com.sabya.myredis.application.query.query.GetQuery;
import com.sabya.myredis.application.query.query.Query;
import com.sabya.myredis.application.query.handler.GetQueryHandler;
import com.sabya.myredis.domain.keyspace.Database;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QueryDispatcherTest {

    private QueryDispatcher dispatcher;
    private Database database;

    @BeforeEach
    void setUp() {
        dispatcher = new QueryDispatcher(List.of(new GetQueryHandler()));
        database = new Database();
    }

    @Test
    void dispatch_getQuery_returnsNull() {
        GetQuery query = new GetQuery("mykey");
        Object result = dispatcher.dispatch(query, database);
        assertNull(result);
    }

    @Test
    void dispatch_getQuery_withArgsList_routesToGetHandler() {
        GetQuery query = new GetQuery(List.of("foo"));
        Object result = dispatcher.dispatch(query, database);
        assertNull(result);
    }

    @Test
    void dispatch_unknownQuery_throws() {
        UnknownTestQuery query = new UnknownTestQuery();
        assertThrows(IllegalArgumentException.class, () -> dispatcher.dispatch(query, database));
    }

    /** Minimal query implementation for testing unknown-query behaviour. */
    private static class UnknownTestQuery extends Query {
        UnknownTestQuery() {
            super("UNKNOWN_QUERY", List.of());
        }
    }
}
