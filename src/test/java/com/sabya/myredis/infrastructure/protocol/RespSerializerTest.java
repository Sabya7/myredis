package com.sabya.myredis.infrastructure.protocol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RespSerializerTest {

    private RespSerializer serializer;

    @BeforeEach
    void setUp() {
        serializer = new RespSerializer();
    }

    @Test
    void serializeSimpleString_ok() {
        assertEquals("+OK\r\n", serializer.serialize("OK"));
    }

    @Test
    void serializeSimpleString_arbitrary() {
        assertEquals("+PONG\r\n", serializer.serialize("PONG"));
    }

    @Test
    void serializeInteger_positive() {
        assertEquals(":100\r\n", serializer.serialize(100));
    }

    @Test
    void serializeInteger_zero() {
        assertEquals(":0\r\n", serializer.serialize(0));
    }

    @Test
    void serializeInteger_negative() {
        assertEquals(":-1\r\n", serializer.serialize(-1));
    }

    @Test
    void serializeLong_asInteger() {
        assertEquals(":42\r\n", serializer.serialize(42L));
    }

    @Test
    void serializeNull() {
        assertEquals("$-1\r\n", serializer.serialize(null));
    }

    @Test
    void serializeError() {
        assertEquals("-ERR unknown command\r\n", serializer.serialize(RespError.of("ERR unknown command")));
    }

    @Test
    void serializeError_wrongType() {
        assertEquals("-WRONGTYPE Operation against a key holding the wrong kind of value\r\n",
                serializer.serialize(RespError.of("WRONGTYPE Operation against a key holding the wrong kind of value")));
    }

    @Test
    void serializeSimpleString_throwsIfContainsCrOrLf() {
        assertThrows(IllegalArgumentException.class, () -> serializer.serialize("bad\r\n"));
        assertThrows(IllegalArgumentException.class, () -> serializer.serialize("bad\n"));
    }

    @Test
    void serializeUnsupportedType_throws() {
        assertThrows(IllegalArgumentException.class, () -> serializer.serialize(3.14));
    }
}
