package com.lechon.service;

import com.lechon.common.ApiException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** YES-7/19/33: ID upload and review. Verification is SIMULATED; use dummy documents only. */
@Service
public class IdService {
    private static final Map<String, String> EXT = Map.of(
        "image/png", "png", "image/jpeg", "jpg", "image/svg+xml", "svg", "application/pdf", "pdf");
    private static final Set<String> ALLOWED = EXT.keySet();
    private final JdbcTemplate jdbc;
    private final StorageClient storage;
    private final CryptoService crypto;
    private final ActivityLogService logs;

    public IdService(JdbcTemplate jdbc, StorageClient storage, CryptoService crypto, ActivityLogService logs) {
        this.jdbc = jdbc; this.storage = storage; this.crypto = crypto; this.logs = logs;
    }

    public List<Map<String, Object>> types() {
        return jdbc.queryForList("select code, label, is_primary from id_types where is_active order by sort_order");
    }

    @Transactional
    public Map<String, Object> upload(UUID userId, String idType, String idNumber, MultipartFile file) throws IOException {
        Integer ok = jdbc.queryForObject("select count(*) from id_types where code = ? and is_active", Integer.class, idType);
        if (ok == null || ok == 0) throw ApiException.unprocessable("That ID type is not on the approved list");
        if (idNumber == null || idNumber.isBlank()) throw ApiException.badRequest("ID number is required");
        String ct = file.getContentType();
        if (ct == null || !ALLOWED.contains(ct)) throw ApiException.unprocessable("Upload a PNG, JPG, SVG or PDF file");
        String path = userId + "/" + UUID.randomUUID() + "." + EXT.get(ct);
        storage.upload(path, file.getBytes(), ct);
        try {
            UUID id = jdbc.queryForObject("""
                insert into id_verifications(user_id, id_type, id_number_encrypted, file_path) values (?,?,?,?) returning id""",
                UUID.class, userId, idType, crypto.encrypt(idNumber.trim()), path);
            logs.log(userId, "id_submitted", "id_verifications", id, Map.of("id_type", idType));
            return Map.of("id", id, "status", "pending", "simulated", true);
        } catch (RuntimeException e) {
            storage.delete(List.of(path));
            throw e;
        }
    }

    public List<Map<String, Object>> mine(UUID userId) {
        return jdbc.queryForList("""
            select v.id, v.id_type, t.label as id_type_label, v.status, v.rejection_reason, v.created_at
            from id_verifications v join id_types t on t.code = v.id_type where v.user_id = ? order by v.created_at desc""", userId);
    }

    public List<Map<String, Object>> queue(String status) {
        var rows = jdbc.queryForList("""
            select v.id, v.user_id, p.first_name || ' ' || p.last_name as customer_name, t.label as id_type_label,
                   v.id_number_encrypted, v.status, v.rejection_reason, v.is_dummy, v.created_at
            from id_verifications v join profiles p on p.id = v.user_id join id_types t on t.code = v.id_type
            where (?::text is null or v.status = ?) order by v.created_at desc""", status, status);
        for (var r : rows) r.put("id_number_masked", CryptoService.mask(crypto.decrypt((String) r.remove("id_number_encrypted"))));
        return rows;
    }

    /** Short-lived (60 s) signed URL; viewing is written to the activity log. */
    public Map<String, Object> imageUrl(UUID staffId, UUID id) {
        String path = jdbc.query("select file_path from id_verifications where id = ?", (rs, i) -> rs.getString(1), id)
                .stream().findFirst().orElseThrow(() -> ApiException.notFound("ID submission not found"));
        String url = storage.signedUrl(path, 60);
        logs.log(staffId, "view_id_image", "id_verifications", id, Map.of());
        return Map.of("url", url, "expiresInSeconds", 60);
    }

    @Transactional
    public Map<String, Object> review(UUID staffId, UUID id, boolean approved, String reason) {
        if (!approved && (reason == null || reason.isBlank())) throw ApiException.unprocessable("A reason is required when rejecting an ID");
        int n = jdbc.update("""
            update id_verifications set status = ?, rejection_reason = ?, reviewed_by = ?, reviewed_at = now()
            where id = ? and status = 'pending'""", approved ? "approved" : "rejected", approved ? null : reason, staffId, id);
        if (n == 0) throw ApiException.conflict("This ID was already reviewed or does not exist");
        logs.log(staffId, approved ? "id_approved_simulated" : "id_rejected_simulated", "id_verifications", id, Map.of());
        return Map.of("id", id, "status", approved ? "approved" : "rejected");
    }
}
