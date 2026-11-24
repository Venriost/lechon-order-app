package ph.lechon.backend.auth;

import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import ph.lechon.backend.common.AuthFailedException;
import ph.lechon.backend.common.BadRequestException;
import ph.lechon.backend.config.SupabaseProperties;

/**
 * Talks to Supabase Auth on behalf of the user. Supabase checks the password;
 * this backend never stores or sees it beyond passing it along.
 */
@Component
public class SupabaseAuthClient {

    private static final Logger log = LoggerFactory.getLogger(SupabaseAuthClient.class);

    private final RestClient http;

    public SupabaseAuthClient(SupabaseProperties props, @Value("${supabase.anon-key}") String anonKey) {
        this.http = RestClient.builder()
                .baseUrl(props.issuer())                 // https://<project>.supabase.co/auth/v1
                .defaultHeader("apikey", anonKey)
                .build();
    }

    public TokenResponse login(String email, String password) {
        return requestToken("password",
                Map.of("email", email, "password", password),
                "Invalid email or password");
    }

    public TokenResponse refresh(String refreshToken) {
        return requestToken("refresh_token",
                Map.of("refresh_token", refreshToken),
                "Invalid or expired refresh token");
    }

    /**
     * Creates the account in Supabase. The database trigger on_auth_user_created then
     * creates the matching public.profiles row from the first/last name sent here.
     * Returns the tokens when Supabase logs the user in straight away; empty when the
     * project requires email confirmation first.
     */
    public Optional<TokenResponse> register(String email, String password, String firstName, String lastName) {
        try {
            Map<String, Object> res = http.post()
                    .uri("/signup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "email", email,
                            "password", password,
                            "data", Map.of("first_name", firstName, "last_name", lastName)))
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            if (res == null || res.get("access_token") == null) {
                return Optional.empty();
            }
            return Optional.of(toTokenResponse(res));
        } catch (HttpClientErrorException e) {
            // e.g. "User already registered", "Password should be at least 6 characters" (safe to show)
            log.warn("Supabase signup refused: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new BadRequestException(supabaseMessage(e, "Could not register this account"));
        } catch (HttpServerErrorException e) {
            log.error("Supabase signup failed (if it says 'Database error saving new user', "
                    + "check the on_auth_user_created trigger): {} {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw e;
        }
    }

    /** Ends this session only; the user's other devices stay logged in. */
    public void logout(String accessToken) {
        try {
            http.post()
                    .uri("/logout?scope=local")
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            log.warn("Supabase logout refused: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new AuthFailedException("Could not log out");
        }
    }

    private TokenResponse requestToken(String grantType, Map<String, String> body, String failMessage) {
        try {
            Map<String, Object> res = http.post()
                    .uri("/token?grant_type={grantType}", grantType)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            if (res == null || res.get("access_token") == null) {
                throw new AuthFailedException(failMessage);
            }
            return toTokenResponse(res);
        } catch (HttpClientErrorException e) {
            // 400/401/422 from Supabase = wrong credentials or bad token. Details stay in the log only.
            log.warn("Supabase {} refused: {} {}", grantType, e.getStatusCode(), e.getResponseBodyAsString());
            throw new AuthFailedException(failMessage);
        }
    }

    private static TokenResponse toTokenResponse(Map<String, Object> res) {
        long expiresIn = res.get("expires_in") instanceof Number n ? n.longValue() : 0L;
        return new TokenResponse(
                (String) res.get("access_token"),
                "Bearer",
                expiresIn,
                (String) res.get("refresh_token"));
    }

    private static String supabaseMessage(HttpClientErrorException e, String fallback) {
        try {
            Map<?, ?> b = e.getResponseBodyAs(Map.class);
            if (b != null) {
                for (String key : new String[] {"msg", "message", "error_description"}) {
                    if (b.get(key) instanceof String s && !s.isBlank()) {
                        return s;
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through to the generic message
        }
        return fallback;
    }
}
