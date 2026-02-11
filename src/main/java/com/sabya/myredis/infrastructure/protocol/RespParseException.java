package com.sabya.myredis.infrastructure.protocol;


public class RespParseException extends RuntimeException {

    public RespParseException(String message) {
        super(message);
    }

    public RespParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
