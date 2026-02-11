package com.sabya.myredis.domain.common;


public record Expiration(long expireAtMillis) {

    public static final Expiration NONE = new Expiration(0);

    public static Expiration at(long expireAtMillis) {
        return expireAtMillis <= 0 ? NONE : new Expiration(expireAtMillis);
    }

    public boolean isNone() {
        return expireAtMillis <= 0;
    }
}
