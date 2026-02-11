package com.sabya.myredis.domain.hash;

import java.util.Map;
import java.util.Optional;

public interface HashRepository {

    /** @return 1 if field was new, 0 if updated */
    int hset(String key, String field, String value);

    Optional<String> hget(String key, String field);

    Map<String, String> hgetall(String key);

    boolean hdel(String key, String field);

    long hlen(String key);
}
