package ph.lechon.backend.web;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ph.lechon.backend.db.RlsJdbc;

/**
 * Proves the whole chain works: token verified -> user looked up -> database
 * work done AS that user under row level security.
 */
@RestController
@RequestMapping("/api")
public class MeController {

    private final RlsJdbc db;

    public MeController(RlsJdbc db) {
        this.db = db;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Map<String, Object> out = db.asUser(userId, c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "select id, first_name, last_name, role::text as role, "
                  + "current_user as db_role, (select count(*) from public.profiles) as profiles_visible "
                  + "from public.profiles where id = ?")) {
                ps.setObject(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        m.put("id", rs.getString("id"));
                        m.put("firstName", rs.getString("first_name"));
                        m.put("lastName", rs.getString("last_name"));
                        m.put("role", rs.getString("role"));
                        m.put("dbRole", rs.getString("db_role"));
                        m.put("profilesVisible", rs.getLong("profiles_visible"));
                    }
                }
            }
            return m;
        });
        return out.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(out);
    }
}
