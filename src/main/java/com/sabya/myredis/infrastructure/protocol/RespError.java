package com.sabya.myredis.infrastructure.protocol;


public record RespError(String message) {
    public static RespError of(String message) {
        return new RespError(message);
    }
}
