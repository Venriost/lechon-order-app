package ph.lechon.backend.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What the client gets back after login/refresh. Field names follow the OAuth2
 * standard so Swagger UI's "Authorize" form understands them.
 */
public record TokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("expires_in") long expiresIn,
        @JsonProperty("refresh_token") String refreshToken) {
}
