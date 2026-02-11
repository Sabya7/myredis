package com.sabya.myredis.domain.string;

import com.sabya.myredis.domain.common.ValueType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StringValueTest {

    @Test
    void getType_returnsString() {
        assertEquals(ValueType.STRING, new StringValue("hello").getType());
    }

    @Test
    void data_returnsConstructorValue() {
        assertEquals("hello", new StringValue("hello").data());
        assertEquals("", new StringValue("").data());
    }
}
