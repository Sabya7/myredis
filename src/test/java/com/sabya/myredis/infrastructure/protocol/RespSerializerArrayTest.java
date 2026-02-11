package com.sabya.myredis.infrastructure.protocol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RespSerializerArrayTest {

    private RespSerializer serializer;

    @BeforeEach
    void setUp() {
        serializer = new RespSerializer();
    }

    @Test
    void serializeBulkString_simple() {
        assertEquals("$5\r\nhello\r\n", serializer.serializeBulkString("hello"));
    }

    @Test
    void serializeBulkString_empty() {
        assertEquals("$0\r\n\r\n", serializer.serializeBulkString(""));
    }

    @Test
    void serializeBulkString_withNewlines() {
        String text = "line1\nline2\rline3";
        String result = serializer.serializeBulkString(text);
        assertTrue(result.startsWith("$"));
        assertTrue(result.contains(text));
    }

    @Test
    void serializeBulkString_null() {
        assertEquals("$-1\r\n", serializer.serializeBulkString(null));
    }

    @Test
    void serializeArray_empty() {
        List<String> empty = List.of();
        assertEquals("*0\r\n", serializer.serializeArray(empty));
    }

    @Test
    void serializeArray_twoStrings() {
        List<String> list = List.of("hello", "world");
        String result = serializer.serializeArray(list);
        assertEquals("*2\r\n$5\r\nhello\r\n$5\r\nworld\r\n", result);
    }

    @Test
    void serializeArray_mixedTypes() {
        List<Object> list = new ArrayList<>();
        list.add("hello");
        list.add(42);
        list.add("world");
        String result = serializer.serializeArray(list);
        assertTrue(result.startsWith("*3\r\n"));
        assertTrue(result.contains("hello"));
        assertTrue(result.contains(":42\r\n"));
        assertTrue(result.contains("world"));
    }

    @Test
    void serializeArray_nested() {
        List<Object> inner = List.of("a", "b");
        List<Object> outer = new ArrayList<>();
        outer.add("hello");
        outer.add(inner);
        outer.add("world");
        
        String result = serializer.serializeArray(outer);
        assertTrue(result.startsWith("*3\r\n"));
        assertTrue(result.contains("hello"));
        assertTrue(result.contains("world"));

        assertTrue(result.contains("*2\r\n"));
    }

    @Test
    void serializeArray_nullElement() {
        List<Object> list = new ArrayList<>();
        list.add("hello");
        list.add(null);
        list.add("world");
        String result = serializer.serializeArray(list);
        assertTrue(result.startsWith("*3\r\n"));
        assertTrue(result.contains("hello"));
        assertTrue(result.contains("$-1\r\n"));
        assertTrue(result.contains("world"));
    }

    @Test
    void serializeArray_nullArray() {
        assertEquals("*-1\r\n", serializer.serializeNullArray());
    }

    @Test
    void serializeArray_viaSerializeMethod() {
        List<String> list = List.of("GET", "mykey");
        String result = serializer.serialize(list);
        assertEquals("*2\r\n$3\r\nGET\r\n$5\r\nmykey\r\n", result);
    }

    @Test
    void serializeArray_stringArray() {
        String[] array = {"hello", "world"};
        String result = serializer.serialize(array);
        assertTrue(result.startsWith("*2\r\n"));
        assertTrue(result.contains("hello"));
        assertTrue(result.contains("world"));
    }

    @Test
    void serializeArray_intArray() {
        int[] array = {1, 2, 3};
        String result = serializer.serialize(array);
        assertTrue(result.startsWith("*3\r\n"));
        assertTrue(result.contains(":1\r\n"));
        assertTrue(result.contains(":2\r\n"));
        assertTrue(result.contains(":3\r\n"));
    }

    @Test
    void serializeArray_commandFormat() {

        List<String> command = List.of("GET", "mykey");
        String result = serializer.serializeArray(command);
        assertEquals("*2\r\n$3\r\nGET\r\n$5\r\nmykey\r\n", result);
    }

    @Test
    void serializeArray_deeplyNested() {
        List<Object> level3 = List.of("x");
        List<Object> level2 = new ArrayList<>();
        level2.add("y");
        level2.add(level3);
        List<Object> level1 = new ArrayList<>();
        level1.add("z");
        level1.add(level2);
        
        String result = serializer.serializeArray(level1);
        assertTrue(result.startsWith("*2\r\n"));
        assertTrue(result.contains("z"));
        assertTrue(result.contains("*2\r\n"));
        assertTrue(result.contains("*1\r\n"));
    }
}
