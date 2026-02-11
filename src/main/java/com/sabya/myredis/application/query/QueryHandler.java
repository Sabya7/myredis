package com.sabya.myredis.application.query;

import com.sabya.myredis.domain.keyspace.Database;
import com.sabya.myredis.application.query.query.Query;

/**
 * Handles a specific query type. Dispatcher routes by query name to the appropriate handler.
 */
public interface QueryHandler<T extends Query, R> {

    /** Query name this handler supports (e.g. "GET"). Used for routing. */
    String getQueryName();

    /** Handle the query. Caller must pass a query of type T (dispatcher passes by name). */
    R handle(Query query, Database database);
}
