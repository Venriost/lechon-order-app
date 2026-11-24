package com.lechon.service;

import com.lechon.common.ApiException;
import com.lechon.web.Dtos.AccountIn;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private static final Set<String> ROLES = Set.of("customer", "staff", "admin");
    private final JdbcTemplate jdbc;
    private final SupabaseAdminClient supabase;
    private final StorageClient storage;
    private final ActivityLogService logs;

    public AccountService(JdbcTemplate jdbc, SupabaseAdminClient supabase, StorageClient storage, ActivityLogService logs) {
        this.jdbc = jdbc; this.supabase = supabase; this.storage = storage; this.logs = logs;
    }

    public List<Map<String, Object>> list() {
        return jdbc.queryForList("""
            select p.id, u.email, p.first_name, p.last_name, p.phone, p.role, p.is_active, p.created_at
            from profiles p join auth.users u on u.id = p.id order by p.created_at desc""");
    }

    public Map<String, Object> create(UUID admin, AccountIn in) {
        checkRole(in.role());
        UUID id = supabase.createUser(in.email(), in.password(), Map.of(
            "first_name", in.firstName(), "last_name", in.lastName(), "phone", in.phone() == null ? "" : in.phone(),
            "privacy_consent", "true"));
        jdbc.update("update profiles set role = ? where id = ?", in.role(), id);   // the sign-up trigger always starts at customer
        logs.log(admin, "account_created", "profiles", id, Map.of("role", in.role()));
        return Map.of("id", id, "role", in.role());
    }

    public void setRole(UUID admin, UUID id, String role) {
        checkRole(role);
        if (admin.equals(id)) throw ApiException.conflict("You cannot change your own role");
        if (jdbc.update("update profiles set role = ? where id = ?", role, id) == 0) throw ApiException.notFound("Account not found");
        logs.log(admin, "account_role_changed", "profiles", id, Map.of("role", role));
    }

    public void setActive(UUID admin, UUID id, boolean active) {
        if (admin.equals(id) && !active) throw ApiException.conflict("You cannot deactivate your own account");
        if (jdbc.update("update profiles set is_active = ? where id = ?", active, id) == 0) throw ApiException.notFound("Account not found");
        logs.log(admin, active ? "account_reactivated" : "account_deactivated", "profiles", id, Map.of());
    }

    /** YES-17: removes the account AND its ID images from private storage. Accounts with orders must be deactivated instead. */
    @Transactional
    public void remove(UUID admin, UUID id) {
        if (admin.equals(id)) throw ApiException.conflict("You cannot remove your own account");
        Integer orders = jdbc.queryForObject("select count(*) from orders where customer_id = ?", Integer.class, id);
        if (orders != null && orders > 0) throw ApiException.conflict("This account has orders. Deactivate it instead of removing it.");
        List<String> paths = jdbc.query("select file_path from id_verifications where user_id = ?", (rs, i) -> rs.getString(1), id);
        storage.delete(paths);
        supabase.deleteUser(id);
        logs.log(admin, "account_removed", "profiles", id, Map.of("id_files_deleted", paths.size()));
    }

    private void checkRole(String r) { if (!ROLES.contains(r)) throw ApiException.badRequest("role must be customer, staff or admin"); }
}
