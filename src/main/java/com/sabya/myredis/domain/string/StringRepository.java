package com.sabya.myredis.domain.string;

import com.sabya.myredis.domain.common.Expiration;

import java.util.Optional;

public interface StringRepository {

    void set(String key, String value, Expiration expiration);

    Optional<String> get(String key);

    boolean delete(String key);

    long increment(String key, long delta);
}
