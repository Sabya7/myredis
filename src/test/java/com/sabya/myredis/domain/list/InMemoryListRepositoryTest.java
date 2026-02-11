package com.sabya.myredis.domain.list;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryListRepositoryTest {

    private com.sabya.myredis.domain.keyspace.Database database;
    private InMemoryListRepository repo;

    @BeforeEach
    void setUp() {
        database = new com.sabya.myredis.domain.keyspace.Database();
        repo = new InMemoryListRepository(database);
    }

    @Test
    void lpush_createsListAndReturnsViaLlen() {
        repo.lpush("mylist", "a", "b", "c");
        assertEquals(3, repo.llen("mylist"));
        assertEquals(Optional.of("c"), repo.lpop("mylist"));
        assertEquals(Optional.of("b"), repo.lpop("mylist"));
        assertEquals(Optional.of("a"), repo.lpop("mylist"));
        assertTrue(repo.lpop("mylist").isEmpty());
    }

    @Test
    void rpush_createsList() {
        repo.rpush("mylist", "a", "b", "c");
        assertEquals(3, repo.llen("mylist"));
        assertEquals(Optional.of("a"), repo.lpop("mylist"));
        assertEquals(Optional.of("c"), repo.rpop("mylist"));
    }

    @Test
    void lrange_returnsRange() {
        repo.rpush("mylist", "a", "b", "c", "d");
        assertEquals(List.of("a", "b", "c", "d"), repo.lrange("mylist", 0, -1));
        assertEquals(List.of("b", "c"), repo.lrange("mylist", 1, 2));
        assertEquals(List.of("d"), repo.lrange("mylist", -1, -1));
    }

    @Test
    void llen_missingKey_returnsZero() {
        assertEquals(0, repo.llen("missing"));
    }

    @Test
    void lpop_missingKey_returnsEmpty() {
        assertTrue(repo.lpop("missing").isEmpty());
    }
}
