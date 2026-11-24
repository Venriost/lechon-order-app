package ph.lechon.backend.web;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public check that the app is running and can reach Supabase. */
@RestController
@RequestMapping("/api")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("app", "ok");
        try {
            Map<String, Object> row = jdbc.queryForMap(
                    "select current_user as db_user, now() as db_time, "
                            + "(select count(*) from public.products) as products");
            out.put("database", "ok");
            out.putAll(row);
        } catch (Exception e) {
            out.put("database", "FAILED");
            out.put("reason", e.getClass().getSimpleName());   // full details go to the server log (IntelliJ Run window)
            log.warn("Database check failed: {}", rootMessage(e), e);
        }
        return out;
    }

    private static String rootMessage(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) t = t.getCause();
        return t.getMessage();
    }
}