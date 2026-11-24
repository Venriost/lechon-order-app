package com.lechon.repo;

import com.lechon.common.ApiException;
import com.lechon.domain.OrderStatus;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepo {
    private final JdbcTemplate jdbc;

    public OrderRepo(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Row-locks the order for the rest of the transaction (use inside @Transactional). */
    public Map<String, Object> lock(UUID id) {
        return jdbc.queryForList("select * from orders where id = ? for update", id).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("Order not found"));
    }

    public OrderStatus statusOf(Map<String, Object> order) { return OrderStatus.from((String) order.get("status")); }

    public void setStatus(UUID id, OrderStatus s) { jdbc.update("update orders set status = ? where id = ?", s.db(), id); }

    /** YES-14/30: active quotes past their expiry become expired and their quoted orders move to expired. */
    public int expireStale() {
        return jdbc.update("""
            with e as (update quotes set status = 'expired' where status = 'active' and expires_at < now() returning order_id)
            update orders set status = 'expired' where id in (select order_id from e) and status = 'quoted'
            """);
    }
}
