package com.parksmart.config;

import com.parksmart.exception.DatabaseOperationException;
import com.parksmart.exception.ParkingException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Runs a piece of work inside one JDBC transaction: <b>all or nothing</b>.
 * <p>
 * It borrows a connection from the pool, disables auto-commit, runs the callback,
 * commits on success and rolls back on ANY exception, and always returns the
 * connection to the pool. Services therefore never repeat commit/rollback code, and
 * repositories simply receive the {@link Connection} to use.
 * <p>
 * Exception translation: {@link ParkingException} (business error) is re-thrown as is;
 * {@link SQLException} becomes {@link DatabaseOperationException}; other runtime
 * exceptions are re-thrown unchanged.
 */
public class TransactionManager {

    private static final Logger LOG = Logger.getLogger(TransactionManager.class.getName());

    private final DataSource dataSource;

    public TransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Runs {@code work} in a read-write transaction. */
    public <R> R inTransaction(TransactionCallback<R> work) throws ParkingException {
        Connection conn = null;
        try {
            conn = dataSource.getConnection();
            conn.setAutoCommit(false);
            R result = work.execute(conn);
            conn.commit();
            return result;
        } catch (Exception e) {
            rollbackQuietly(conn);
            throw translate(e);
        } finally {
            closeQuietly(conn);
        }
    }

    /** Runs read-only {@code work} with an auto-commit connection (no explicit transaction). */
    public <R> R withConnection(TransactionCallback<R> work) throws ParkingException {
        try (Connection conn = dataSource.getConnection()) {
            return work.execute(conn);
        } catch (Exception e) {
            throw translate(e);
        }
    }

    /**
     * Same as {@link #withConnection} for work that cannot raise business errors
     * (reports, layout), so callers need no checked-exception handling.
     */
    public <R> R read(TransactionCallback<R> work) {
        try {
            return withConnection(work);
        } catch (ParkingException e) {
            throw new IllegalStateException("Unexpected business exception in read-only work", e);
        }
    }

    private static ParkingException translate(Exception e) {
        if (e instanceof ParkingException pe) {
            return pe;
        }
        if (e instanceof SQLException se) {
            throw new DatabaseOperationException("Database operation failed: " + se.getMessage(), se);
        }
        if (e instanceof RuntimeException re) {
            throw re;
        }
        throw new DatabaseOperationException("Unexpected error in transaction: " + e.getMessage(), e);
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException ex) {
            LOG.log(Level.WARNING, "Rollback failed", ex);
        }
    }

    private static void closeQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.setAutoCommit(true);
            conn.close(); // returns the connection to the HikariCP pool
        } catch (SQLException ex) {
            LOG.log(Level.WARNING, "Closing connection failed", ex);
        }
    }
}
