package com.sabya.myredis.domain.list;

import java.util.List;
import java.util.Optional;

public interface ListRepository {

    void lpush(String key, String... elements);

    void rpush(String key, String... elements);

    Optional<String> lpop(String key);

    Optional<String> rpop(String key);

    List<String> lrange(String key, int start, int end);

    long llen(String key);
}
