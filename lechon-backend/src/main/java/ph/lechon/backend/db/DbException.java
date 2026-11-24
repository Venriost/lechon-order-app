package ph.lechon.backend.db;

import java.sql.SQLException;

/** Unchecked wrapper that keeps the SQL state so the API can answer with the right HTTP status. */
public class DbException extends RuntimeException {
    private final String sqlState;

    public DbException(SQLException cause) {
        super(cause.getMessage(), cause);
        this.sqlState = cause.getSQLState();
    }

    public String getSqlState() {
        return sqlState;
    }
}
