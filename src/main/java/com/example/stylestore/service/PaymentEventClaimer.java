package com.example.stylestore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Timestamp;
import java.time.LocalDateTime;

@Component
public class PaymentEventClaimer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventClaimer.class);
    private static final int MYSQL_DUPLICATE_KEY_ERROR = 1062;
    private static final String INSERT_SQL =
            "INSERT INTO payment_events (event_id, event_type, payload, processed_at) VALUES (?, ?, ?, ?)";

    private final DataSource dataSource;

    public PaymentEventClaimer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Atomically inserts a webhook event using a JDBC savepoint inside the active transaction.
     * Returns true if newly inserted, false ONLY on MySQL duplicate-key error (1062).
     * All other SQL errors are rethrown so the enclosing transaction rolls back.
     */
    public boolean tryClaimEvent(String eventId, String eventType, String payload) {
        Connection conn = DataSourceUtils.getConnection(dataSource);
        Savepoint savepoint = null;
        try {
            savepoint = conn.setSavepoint("sp_payment_event_claim");
            try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
                ps.setString(1, eventId);
                ps.setString(2, eventType);
                ps.setString(3, payload);
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
            }
            conn.releaseSavepoint(savepoint);
            return true;
        } catch (SQLException ex) {
            if (isDuplicateKeyError(ex)) {
                rollbackToSavepointSafely(conn, savepoint);
                log.info("Duplicate webhook event ignored (1062): {}", eventId);
                return false;
            }
            rollbackToSavepointSafely(conn, savepoint);
            throw new DataAccessResourceFailureException(
                    "Failed to persist webhook event due to database error (code=" + ex.getErrorCode() + ")", ex);
        } finally {
            DataSourceUtils.releaseConnection(conn, dataSource);
        }
    }

    private boolean isDuplicateKeyError(SQLException ex) {
        return ex.getErrorCode() == MYSQL_DUPLICATE_KEY_ERROR;
    }

    private void rollbackToSavepointSafely(Connection conn, Savepoint savepoint) {
        if (savepoint == null) {
            return;
        }
        try {
            conn.rollback(savepoint);
            conn.releaseSavepoint(savepoint);
        } catch (SQLException rollbackEx) {
            log.warn("Failed to rollback/release savepoint: {}", rollbackEx.getMessage());
        }
    }
}
