package com.sabya.myredis.domain.list;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.common.ValueType;

import java.util.LinkedList;
import java.util.List;

public class ListValue implements Value {

    private final List<String> elements = new LinkedList<>();

    @Override
    public ValueType getType() {
        return ValueType.LIST;
    }

    public void addFirst(String element) {
        elements.add(0, element);
    }

    public void addLast(String element) {
        elements.add(element);
    }

    public String removeFirst() {
        return elements.isEmpty() ? null : elements.remove(0);
    }

    public String removeLast() {
        return elements.isEmpty() ? null : elements.remove(elements.size() - 1);
    }

    public String get(int index) {
        if (index < 0 || index >= elements.size()) {
            return null;
        }
        return elements.get(index);
    }

    public int size() {
        return elements.size();
    }

    /** Returns a copy of the elements in index range [start, end] inclusive. */
    public List<String> range(int start, int end) {
        int size = elements.size();
        if (size == 0) {
            return List.of();
        }
        int s = start < 0 ? Math.max(0, size + start) : Math.min(start, size - 1);
        int e = end < 0 ? size + end : Math.min(end, size - 1);
        if (s > e) {
            return List.of();
        }
        return List.copyOf(elements.subList(s, e + 1));
    }
}
