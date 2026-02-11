package com.sabya.myredis.domain.sortedset;

import java.util.List;
import java.util.Optional;

public interface SortedSetRepository {

    long zadd(String key, double score, String member);

    Optional<Double> zscore(String key, String member);

    List<String> zrange(String key, int start, int end);

    long zcard(String key);

    long zrem(String key, String... members);
}
