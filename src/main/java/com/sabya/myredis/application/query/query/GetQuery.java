package com.sabya.myredis.application.query.query;

import java.util.List;

public class GetQuery extends Query {

    public GetQuery(List<String> args) {
        super("GET", args);
    }

    public GetQuery(String key) {
        super("GET", List.of(key));
    }

    public String getKey() {
        return getArgs().isEmpty() ? null : getArgs().get(0);
    }
}
