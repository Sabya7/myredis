package com.sabya.myredis.application.query;

import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.application.query.query.Query;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class QueryDispatcher {

    private final Map<String, QueryHandler<?, ?>> handlers;

    public QueryDispatcher(List<QueryHandler<?, ?>> handlerList) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toUnmodifiableMap(QueryHandler::getQueryName, h -> h));
    }


    /**
     * Dispatch a query to the registered handler for its name.
     *
     * @param query the query to execute
     * @param database the client's current database
     * @return the result from the handler
     * @throws IllegalArgumentException if no handler is registered for the query name
     */
    public Object dispatch(Query query, Database database) {
        QueryHandler<?, ?> handler = handlers.get(query.getName());
        if (handler == null) {
            throw new IllegalArgumentException("Unknown query: " + query.getName());
        }
        return handler.handle(query, database);
    }
}
