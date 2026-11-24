package ph.lechon.backend.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import javax.sql.DataSource;

import org.springframework.stereotype.Component;

/**
 * Runs database work AS A SPECIFIC USER so the schema's rules (row level
 * security, order lifecycle, ID guards) see the real person.
 *
 *   asUser(...)    for every customer or staff request. The database then knows
 *                  who is acting: a customer cannot move an order's status, staff
 *                  can only make allowed transitions, and logs record the actor.
 *   asBackend(...) for trusted server jobs only (quote-expiry job, account
 *                  creation/removal, simulated payment). RLS is bypassed.
 *
 * Everything inside one call is ONE transaction: if any statement fails
 * (for example an invalid delivery time), nothing is saved.
 */
@Component
public class RlsJdbc {

    @FunctionalInterface
    public interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private final DataSource dataSource;

    public RlsJdbc(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public <T> T asUser(UUID userId, SqlWork<T> work) {
        return execute(userId, work);
    }

    public <T> T asBackend(SqlWork<T> work) {
        return execute(null, work);
    }

    private <T> T execute(UUID userId, SqlWork<T> work) {
        try (Connection c = dataSource.getConnection()) {
            boolean previous = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                if (userId != null) {
                    try (Statement st = c.createStatement()) {
                        st.execute("set local role authenticated");
                    }
                    // "local" = forgotten automatically at commit/rollback, so
                    // a pooled connection never leaks one user's identity to the next
                    try (PreparedStatement ps = c.prepareStatement(
                            "select set_config('request.jwt.claim.sub', ?, true),"
                          + "       set_config('request.jwt.claims', ?, true)")) {
                        ps.setString(1, userId.toString());
                        ps.setString(2, "{\"sub\":\"" + userId + "\",\"role\":\"authenticated\"}");
                        ps.execute();
                    }
                }
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException e) {
                c.rollback();
                throw new DbException(e);
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(previous);
            }
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }
}
