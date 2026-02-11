package com.sabya.myredis.infrastructure.protocol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("unchecked")
class RespParserBulkAndArrayTest {

    private RespParser parser;

    @BeforeEach
    void setUp() {
        parser = new RespParser();
    }



    @Test
    void parseBulkString_simple() {
        Object result = parser.parse("$5\r\nhello\r\n");
        assertEquals("hello", result);
    }

    @Test
    void parseBulkString_empty() {
        Object result = parser.parse("$0\r\n\r\n");
        assertEquals("", result);
    }

    @Test
    void parseBulkString_withNewline() {

        Object result = parser.parse("$11\r\nhello\nworld\r\n");
        assertEquals("hello\nworld", result);
    }

    @Test
    void parseBulkString_null() {
        Object result = parser.parse("$-1\r\n");
        assertNull(result);
    }

    @Test
    void parseBulkString_large() {
        String data = "x".repeat(1000);
        Object result = parser.parse("$1000\r\n" + data + "\r\n");
        assertEquals(data, result);
    }

    @Test
    void parseBulkString_incomplete_throws() {
        assertThrows(RespParseException.class, () -> parser.parse("$5\r\nhel"));
    }

    @Test
    void parseBulkString_incomplete_tryParseReturnsEmpty() {
        Optional<Object> result = parser.tryParse("$5\r\nhel");
        assertTrue(result.isEmpty());
    }



    @Test
    void parseArray_empty() {
        Object result = parser.parse("*0\r\n");
        assertEquals(List.of(), result);
        assertInstanceOf(List.class, result);
    }

    @Test
    void parseArray_twoBulkStrings() {
        Object result = parser.parse("*2\r\n$5\r\nhello\r\n$5\r\nworld\r\n");
        assertEquals(List.of("hello", "world"), result);
    }

    @Test
    void parseArray_commandFormat() {
        Object result = parser.parse("*2\r\n$3\r\nGET\r\n$5\r\nmykey\r\n");
        assertEquals(List.of("GET", "mykey"), result);
    }

    @Test
    void parseArray_mixedTypes() {
        Object result = parser.parse("*3\r\n$5\r\nhello\r\n:42\r\n$5\r\nworld\r\n");
        List<Object> list = (List<Object>) result;
        assertEquals(3, list.size());
        assertEquals("hello", list.get(0));
        assertEquals(42, list.get(1));
        assertEquals("world", list.get(2));
    }

    @Test
    void parseArray_withNullElement() {
        Object result = parser.parse("*3\r\n$5\r\nhello\r\n$-1\r\n$5\r\nworld\r\n");
        List<Object> list = (List<Object>) result;
        assertEquals(3, list.size());
        assertEquals("hello", list.get(0));
        assertNull(list.get(1));
        assertEquals("world", list.get(2));
    }

    @Test
    void parseArray_nullArray() {
        Object result = parser.parse("*-1\r\n");
        assertNull(result);
    }

    @Test
    void parseArray_nested() {

        String msg = "*2\r\n$5\r\nhello\r\n*2\r\n$1\r\na\r\n$1\r\nb\r\n";
        Object result = parser.parse(msg);
        List<Object> outer = (List<Object>) result;
        assertEquals(2, outer.size());
        assertEquals("hello", outer.get(0));
        List<Object> inner = (List<Object>) outer.get(1);
        assertEquals(List.of("a", "b"), inner);
    }

    @Test
    void parseArray_incomplete_throws() {
        assertThrows(RespParseException.class, () -> parser.parse("*2\r\n$5\r\nhello\r\n"));
    }

    @Test
    void parseArray_incomplete_tryParseReturnsEmpty() {
        Optional<Object> result = parser.tryParse("*2\r\n$5\r\nhello\r\n");
        assertTrue(result.isEmpty());
    }



    @Test
    void roundTrip_array() {
        RespSerializer serializer = new RespSerializer();
        List<String> command = List.of("GET", "mykey");
        String serialized = serializer.serialize(command);
        Object parsed = parser.parse(serialized);
        assertEquals(command, parsed);
    }

    @Test
    void roundTrip_bulkString() {
        RespSerializer serializer = new RespSerializer();
        String value = "hello world";
        String serialized = serializer.serializeBulkString(value);
        Object parsed = parser.parse(serialized);
        assertEquals(value, parsed);
    }

    @Test
    void tryParse_completeMessage() {
        Optional<Object> result = parser.tryParse("+OK\r\n");
        assertTrue(result.isPresent());
        assertEquals("OK", result.get());
    }

    @Test
    void tryParse_partialSimpleString() {
        Optional<Object> result = parser.tryParse("+OK");
        assertTrue(result.isEmpty());
    }

    @Test
    void tryParse_partialBulkString() {
        Optional<Object> result = parser.tryParse("$10\r\nhello");
        assertTrue(result.isEmpty());
    }
}
