package com.sabya.myredis.domain.list;

import com.sabya.myredis.domain.common.ValueType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ListValueTest {

    @Test
    void getType_returnsList() {
        assertEquals(ValueType.LIST, new ListValue().getType());
    }

    @Test
    void addFirst_addLast_and_removeFirst_removeLast() {
        ListValue list = new ListValue();
        list.addFirst("a");
        list.addLast("b");
        list.addFirst("c");
        assertEquals(3, list.size());
        assertEquals("c", list.removeFirst());
        assertEquals("b", list.removeLast());
        assertEquals("a", list.removeFirst());
        assertNull(list.removeFirst());
    }

    @Test
    void get_and_range() {
        ListValue list = new ListValue();
        list.addLast("a");
        list.addLast("b");
        list.addLast("c");
        assertEquals("a", list.get(0));
        assertEquals("c", list.get(2));
        assertNull(list.get(3));
        assertEquals(List.of("a", "b", "c"), list.range(0, -1));
        assertEquals(List.of("b", "c"), list.range(1, 2));
        assertEquals(List.of("c"), list.range(-1, -1));
        assertEquals(List.of("b"), list.range(-2, -2));
    }
}
