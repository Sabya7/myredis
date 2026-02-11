package com.sabya.myredis.application.query.handler;

import com.sabya.myredis.application.query.QueryHandler;
import com.sabya.myredis.application.query.query.GetQuery;
import com.sabya.myredis.application.query.query.Query;
import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.domain.string.InMemoryStringRepository;
import com.sabya.myredis.domain.string.StringRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class GetQueryHandler implements QueryHandler<GetQuery, String> {

    @Override
    public String getQueryName() {
        return "GET";
    }

    @Override
    public String handle(Query query, Database database) {
        GetQuery getQuery = (GetQuery) query;
        return handleGet(getQuery, database);
    }

    private String handleGet(GetQuery query, Database database) {
        String key = query.getKey();
        if (key == null) {
            throw new IllegalArgumentException("GET requires key");
        }
        StringRepository repo = new InMemoryStringRepository(database);
        Optional<String> value = repo.get(key);
        return value.orElse(null);
    }
}
