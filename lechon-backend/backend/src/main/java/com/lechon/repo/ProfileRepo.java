package com.lechon.repo;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProfileRepo {
    private final JdbcTemplate jdbc;

    public ProfileRepo(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Role of an ACTIVE account; empty for unknown or deactivated accounts. */
    public Optional<String> activeRole(UUID id) {
        return jdbc.query("select role from profiles where id = ? and is_active", (rs, i) -> rs.getString(1), id)
                .stream().findFirst();
    }

    public Map<String, Object> get(UUID id) {
        return jdbc.queryForList("select id, first_name, last_name, phone, birthdate, address, role, is_active from profiles where id = ?", id)
                .stream().findFirst().orElse(Map.of());
    }
}
