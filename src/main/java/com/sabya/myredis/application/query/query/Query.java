package com.sabya.myredis.application.query.query;

import lombok.Getter;

import java.util.List;

@Getter
public abstract class Query {

    private final String name;
    private final List<String> args;

    protected Query(String name, List<String> args) {
        this.name = name;
        this.args = args == null ? List.of() : List.copyOf(args);
    }

}
