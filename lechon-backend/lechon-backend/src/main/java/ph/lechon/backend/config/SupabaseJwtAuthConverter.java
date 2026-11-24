package ph.lechon.backend.config;

import java.util.List;
import java.util.Map;

import org.springframework.core.convert.converter.Converter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Supabase tokens do not contain our customer/staff/admin role, so after the
 * token is verified we look the role up in public.profiles. A deactivated
 * account is rejected here (401) even if its token is still valid.
 */
@Component
public class SupabaseJwtAuthConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final JdbcTemplate jdbc;

    public SupabaseJwtAuthConverter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String userId = jwt.getSubject();
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select role::text as role, is_active from public.profiles where id = ?::uuid", userId);

        if (rows.isEmpty()) {
            throw new BadCredentialsException("No profile for this account");
        }
        Map<String, Object> profile = rows.get(0);
        if (!Boolean.TRUE.equals(profile.get("is_active"))) {
            throw new BadCredentialsException("Account is deactivated");
        }
        String role = ((String) profile.get("role")).toUpperCase();   // CUSTOMER / STAFF / ADMIN
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
        return new JwtAuthenticationToken(jwt, authorities, userId);
    }
}
