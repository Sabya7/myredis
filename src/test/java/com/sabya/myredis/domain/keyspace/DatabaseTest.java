package com.sabya.myredis.domain.keyspace;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.common.ValueType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {

    private Database db;

    @BeforeEach
    void setUp() {
        db = new Database();
    }

    @Test
    void putAndGet_returnsValue() {
        Value v = new TestValue("hello");
        db.put("k1", v);
        Optional<Value> got = db.get("k1");
        assertTrue(got.isPresent());
        assertEquals(ValueType.STRING, got.get().getType());
    }

    @Test
    void get_missingKey_returnsEmpty() {
        assertTrue(db.get("missing").isEmpty());
    }

    @Test
    void delete_removesKey() {
        db.put("k1", new TestValue("x"));
        assertTrue(db.delete("k1"));
        assertTrue(db.get("k1").isEmpty());
    }

    @Test
    void delete_missingKey_returnsFalse() {
        assertFalse(db.delete("missing"));
    }

    @Test
    void put_overwritesAndClearsExpiration() {
        db.put("k1", new TestValue("first"));
        db.expire("k1", System.currentTimeMillis() + 10_000);
        db.put("k1", new TestValue("second"));
        assertFalse(db.isExpired("k1"));
        assertEquals("second", ((TestValue) db.get("k1").orElseThrow()).data());
    }

    @Test
    void expire_setsExpiration() {
        db.put("k1", new TestValue("v"));
        long future = System.currentTimeMillis() + 5_000;
        db.expire("k1", future);
        assertFalse(db.isExpired("k1"));
    }

    @Test
    void isExpired_trueWhenPastTimestamp() {
        db.put("k1", new TestValue("v"));
        db.expire("k1", System.currentTimeMillis() - 1);
        assertTrue(db.isExpired("k1"));
    }

    @Test
    void isExpired_falseWhenNoExpiration() {
        db.put("k1", new TestValue("v"));
        assertFalse(db.isExpired("k1"));
    }

    @Test
    void get_expiredKey_returnsEmptyAndRemovesKey() {
        db.put("k1", new TestValue("v"));
        db.expire("k1", System.currentTimeMillis() - 1);
        assertTrue(db.get("k1").isEmpty());
        assertTrue(db.get("k1").isEmpty()); // still empty after cleanup
    }

    @Test
    void expire_nonexistentKey_doesNothing() {
        db.expire("missing", System.currentTimeMillis() + 1000);
        assertFalse(db.get("missing").isPresent());
        assertFalse(db.isExpired("missing"));
    }

    private record TestValue(String data) implements Value {
        @Override
        public ValueType getType() {
            return ValueType.STRING;
        }
    }
}
