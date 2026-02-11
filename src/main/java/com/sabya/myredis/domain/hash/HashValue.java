package com.sabya.myredis.domain.hash;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.common.ValueType;

import java.util.LinkedHashMap;
import java.util.Map;

public class HashValue implements Value {

    private final Map<String, String> fields = new LinkedHashMap<>();

    @Override
    public ValueType getType() {
        return ValueType.HASH;
    }

    public void put(String field, String value) {
        fields.put(field, value);
    }

    public String get(String field) {
        return fields.get(field);
    }

    public String remove(String field) {
        return fields.remove(field);
    }

    public Map<String, String> getAll() {
        return Map.copyOf(fields);
    }

    public int size() {
        return fields.size();
    }

    public boolean containsField(String field) {
        return fields.containsKey(field);
    }
}
