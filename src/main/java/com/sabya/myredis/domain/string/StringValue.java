package com.sabya.myredis.domain.string;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.common.ValueType;

public record StringValue(String data) implements Value {

    @Override
    public ValueType getType() {
        return ValueType.STRING;
    }
}
