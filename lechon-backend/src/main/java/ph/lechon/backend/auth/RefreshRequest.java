package ph.lechon.backend.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(@NotBlank @JsonProperty("refresh_token") String refreshToken) {
}
