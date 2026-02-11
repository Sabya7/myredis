package com.sabya.myredis.infrastructure.protocol;

import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class RespSerializer {

    private static final String CRLF = "\r\n";

    
    public String serialize(Object value) {
        if (value == null) {
            return serializeNull();
        }
        if (value instanceof RespError error) {
            return serializeError(error.message());
        }
        if (value instanceof String s) {
            return serializeSimpleString(s);
        }
        if (value instanceof Integer i) {
            return serializeInteger(i);
        }
        if (value instanceof Long l) {
            return serializeInteger(l.intValue());
        }
        if (value instanceof Collection<?> collection) {
            return serializeArray(collection);
        }
        if (value.getClass().isArray()) {
            return serializeArray(arrayToList(value));
        }
        throw new IllegalArgumentException("Unsupported type for RESP serialization: " + value.getClass());
    }

    
    public String serializeSimpleString(String s) {
        if (s.contains("\r") || s.contains("\n")) {
            throw new IllegalArgumentException("Simple string must not contain CR or LF");
        }
        return RespType.SIMPLE_STRING.getPrefix() + s + CRLF;
    }

    
    public String serializeBulkString(String s) {
        if (s == null) {
            return serializeNull();
        }
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return String.valueOf(RespType.BULK_STRING.getPrefix()) + bytes.length + CRLF + s + CRLF;
    }

    
    public String serializeError(String message) {
        return RespType.ERROR.getPrefix() + message + CRLF;
    }

    
    public String serializeInteger(int value) {
        return String.valueOf(RespType.INTEGER.getPrefix()) + value + CRLF;
    }

    
    public String serializeNull() {
        return String.valueOf(RespType.BULK_STRING.getPrefix()) + "-1" + CRLF;
    }

    
    public String serializeArray(Collection<?> elements) {
        if (elements == null) {
            return serializeNullArray();
        }
        StringBuilder sb = new StringBuilder();
        sb.append(RespType.ARRAY.getPrefix()).append(elements.size()).append(CRLF);
        for (Object element : elements) {

            if (element instanceof String s) {
                sb.append(serializeBulkString(s));
            } else {
                sb.append(serialize(element));
            }
        }
        return sb.toString();
    }

    
    public String serializeNullArray() {
        return String.valueOf(RespType.ARRAY.getPrefix()) + "-1" + CRLF;
    }

    
    private List<?> arrayToList(Object array) {
        if (array instanceof Object[] objArray) {
            return List.of(objArray);
        }
        if (array instanceof int[] intArray) {
            return java.util.Arrays.stream(intArray).boxed().toList();
        }
        if (array instanceof long[] longArray) {
            return java.util.Arrays.stream(longArray).boxed().toList();
        }
        if (array instanceof String[] stringArray) {
            return List.of(stringArray);
        }

        int length = java.lang.reflect.Array.getLength(array);
        List<Object> list = new java.util.ArrayList<>();
        for (int i = 0; i < length; i++) {
            list.add(java.lang.reflect.Array.get(array, i));
        }
        return list;
    }
}
