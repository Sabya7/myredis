package com.sabya.myredis.domain.string;

import com.sabya.myredis.domain.common.Expiration;
import com.sabya.myredis.domain.keyspace.Database;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryStringRepositoryTest {

    private Database database;
    private InMemoryStringRepository repo;

    @BeforeEach
    void setUp() {
        database = new Database();
        repo = new InMemoryStringRepository(database);
    }

    @Test
    void setAndGet_returnsValue() {
        repo.set("k1", "v1", Expiration.NONE);
        assertEquals(Optional.of("v1"), repo.get("k1"));
    }

    @Test
    void get_missingKey_returnsEmpty() {
        assertTrue(repo.get("missing").isEmpty());
    }

    @Test
    void set_overwrites() {
        repo.set("k1", "first", Expiration.NONE);
        repo.set("k1", "second", Expiration.NONE);
        assertEquals(Optional.of("second"), repo.get("k1"));
    }

    @Test
    void delete_removesKey() {
        repo.set("k1", "v1", Expiration.NONE);
        assertTrue(repo.delete("k1"));
        assertTrue(repo.get("k1").isEmpty());
    }

    @Test
    void delete_missingKey_returnsFalse() {
        assertFalse(repo.delete("missing"));
    }

    @Test
    void increment_fromMissing_startsAtZero() {
        long result = repo.increment("cnt", 1);
        assertEquals(1, result);
        assertEquals(Optional.of("1"), repo.get("cnt"));
    }

    @Test
    void increment_addsDelta() {
        repo.set("cnt", "10", Expiration.NONE);
        assertEquals(11, repo.increment("cnt", 1));
        assertEquals(Optional.of("11"), repo.get("cnt"));
        assertEquals(15, repo.increment("cnt", 4));
        assertEquals(Optional.of("15"), repo.get("cnt"));
    }

    @Test
    void increment_negativeDelta() {
        repo.set("cnt", "5", Expiration.NONE);
        assertEquals(2, repo.increment("cnt", -3));
        assertEquals(Optional.of("2"), repo.get("cnt"));
    }

    @Test
    void increment_nonIntegerValue_throws() {
        repo.set("k", "not-a-number", Expiration.NONE);
        assertThrows(IllegalArgumentException.class, () -> repo.increment("k", 1));
    }

    @Test
    void setWithExpiration_storesAndExpires() {
        long expireAt = System.currentTimeMillis() + 5000;
        repo.set("k1", "v1", Expiration.at(expireAt));
        assertEquals(Optional.of("v1"), repo.get("k1"));
        assertFalse(database.isExpired("k1"));
    }
}
