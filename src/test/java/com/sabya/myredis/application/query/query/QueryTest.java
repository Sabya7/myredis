package com.sabya.myredis.application.query.query;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QueryTest {

    @Test
    void getQuery_withKey() {
        GetQuery query = new GetQuery("mykey");
        assertEquals("GET", query.getName());
        assertEquals(List.of("mykey"), query.getArgs());
        assertEquals("mykey", query.getKey());
    }

    @Test
    void getQuery_withArgsList() {
        GetQuery query = new GetQuery(List.of("key"));
        assertEquals("GET", query.getName());
        assertEquals("key", query.getKey());
    }

    @Test
    void getQuery_argsAreImmutable() {
        List<String> args = new java.util.ArrayList<>(List.of("k"));
        GetQuery query = new GetQuery(args);
        args.add("x");
        assertEquals(1, query.getArgs().size());
    }

    @Test
    void query_argsCopyIsImmutable() {
        GetQuery query = new GetQuery(List.of("x"));
        assertThrows(UnsupportedOperationException.class, () -> query.getArgs().add("y"));
    }
}
