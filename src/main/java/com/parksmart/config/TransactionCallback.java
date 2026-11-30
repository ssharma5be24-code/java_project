package com.parksmart.config;

import java.sql.Connection;

/**
 * A unit of database work run by {@link TransactionManager}. It is a functional interface,
 * so callers pass a lambda: {@code tx.inTransaction(conn -> repo.insert(conn, ...))}.
 *
 * @param <R> the result type of the work
 */
@FunctionalInterface
public interface TransactionCallback<R> {
    R execute(Connection connection) throws Exception;
}
