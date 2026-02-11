package com.sabya.myredis.domain.set;

import com.sabya.myredis.domain.common.Value;
import com.sabya.myredis.domain.common.ValueType;

import java.util.HashSet;
import java.util.Set;

public class SetValue implements Value {

    private final Set<String> members = new HashSet<>();

    @Override
    public ValueType getType() {
        return ValueType.SET;
    }

    public boolean add(String member) {
        return members.add(member);
    }

    public boolean remove(String member) {
        return members.remove(member);
    }

    public boolean contains(String member) {
        return members.contains(member);
    }

    public Set<String> getAll() {
        return Set.copyOf(members);
    }

    public int size() {
        return members.size();
    }
}
