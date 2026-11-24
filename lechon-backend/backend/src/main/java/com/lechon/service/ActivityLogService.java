package com.lechon.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public ActivityLogService(JdbcTemplate jdbc, ObjectMapper mapper) { this.jdbc = jdbc; this.mapper = mapper; }

    public void log(UUID actor, String action, String table, Object recordId, Map<String, ?> details) {
        String json;
        try { json = mapper.writeValueAsString(details == null ? Map.of() : details); }
        catch (JsonProcessingException e) { json = "{}"; }
        jdbc.update("insert into activity_logs(actor_id, action, table_name, record_id, details) values (?,?,?,?,?::jsonb)",
                actor, action, table, recordId == null ? null : recordId.toString(), json);
    }

    /** YES-18: admin-only listing with optional date/table/actor filters. */
    public java.util.List<Map<String, Object>> search(java.time.LocalDate from, java.time.LocalDate to, String table, UUID actor, int limit) {
        var sql = new StringBuilder("select l.*, p.first_name || ' ' || p.last_name as actor_name from activity_logs l left join profiles p on p.id = l.actor_id where 1=1");
        var args = new java.util.ArrayList<Object>();
        if (from != null) { sql.append(" and l.created_at >= ?::date"); args.add(from.toString()); }
        if (to != null) { sql.append(" and l.created_at < (?::date + 1)"); args.add(to.toString()); }
        if (table != null && !table.isBlank()) { sql.append(" and l.table_name = ?"); args.add(table); }
        if (actor != null) { sql.append(" and l.actor_id = ?"); args.add(actor); }
        sql.append(" order by l.created_at desc limit ?");
        args.add(Math.min(Math.max(limit, 1), 500));
        return jdbc.queryForList(sql.toString(), args.toArray());
    }
}
