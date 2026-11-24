package ph.lechon.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings read from application.yml (which reads environment variables). */
@ConfigurationProperties(prefix = "supabase")
public record SupabaseProperties(String url, String jwtAudience) {

    /** Value of the "iss" claim in every Supabase access token. */
    public String issuer() {
        return trimSlash(url) + "/auth/v1";
    }

    /** Public keys used to verify token signatures. */
    public String jwksUri() {
        return issuer() + "/.well-known/jwks.json";
    }

    private static String trimSlash(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }
}
