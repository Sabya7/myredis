package com.sabya.myredis.domain.sortedset;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.common.ValueType;

import java.util.*;

public class SortedSetValue implements Value {

    private final Map<String, Double> memberToScore = new HashMap<>();
    private final NavigableMap<Double, Set<String>> scoreToMembers = new TreeMap<>();

    @Override
    public ValueType getType() {
        return ValueType.SORTED_SET;
    }

    public int add(String member, double score) {
        Double old = memberToScore.put(member, score);
        if (old != null) {
            Set<String> set = scoreToMembers.get(old);
            if (set != null) {
                set.remove(member);
                if (set.isEmpty()) scoreToMembers.remove(old);
            }
        }
        scoreToMembers.computeIfAbsent(score, k -> new LinkedHashSet<>()).add(member);
        return old == null ? 1 : 0;
    }

    public boolean remove(String member) {
        Double score = memberToScore.remove(member);
        if (score == null) return false;
        Set<String> set = scoreToMembers.get(score);
        if (set != null) {
            set.remove(member);
            if (set.isEmpty()) scoreToMembers.remove(score);
        }
        return true;
    }

    public Double getScore(String member) {
        return memberToScore.get(member);
    }

    public List<String> getRange(int start, int end) {
        List<String> ordered = new ArrayList<>();
        for (Set<String> members : scoreToMembers.values()) {
            ordered.addAll(members);
        }
        int size = ordered.size();
        if (size == 0) return List.of();
        int s = start < 0 ? Math.max(0, size + start) : Math.min(start, size - 1);
        int e = end < 0 ? size + end : Math.min(end, size - 1);
        if (s > e) return List.of();
        return List.copyOf(ordered.subList(s, e + 1));
    }

    public int size() {
        return memberToScore.size();
    }
}
