package com.sabya.myredis.infrastructure.protocol;

import lombok.Getter;

@Getter
public enum RespType {
    SIMPLE_STRING('+'),
    ERROR('-'),
    INTEGER(':'),
    BULK_STRING('$'),
    ARRAY('*'),
    NULL('$');

    private final char prefix;

    RespType(char prefix) {
        this.prefix = prefix;
    }

}
