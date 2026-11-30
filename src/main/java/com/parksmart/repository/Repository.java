package com.parksmart.repository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Generic read operations shared by all repositories.
 * <p>
 * Every method receives the {@link Connection} to use instead of opening its own, so a
 * service can run several repository calls inside ONE transaction
 * (see {@link com.parksmart.config.TransactionManager}).
 *
 * @param <T>  entity type, e.g. {@code Vehicle}
 * @param <ID> primary-key type, e.g. {@code Long}
 */
public interface Repository<T, ID> {

    Optional<T> findById(Connection conn, ID id) throws SQLException;

    List<T> findAll(Connection conn) throws SQLException;
}
