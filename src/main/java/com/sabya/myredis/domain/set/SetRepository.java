package com.sabya.myredis.domain.set;

import java.util.Set;

public interface SetRepository {

    /** @return count of newly added members (not already present) */
    long sadd(String key, String... members);

    Set<String> smembers(String key);

    boolean sismember(String key, String member);

    long scard(String key);

    long srem(String key, String... members);
}
