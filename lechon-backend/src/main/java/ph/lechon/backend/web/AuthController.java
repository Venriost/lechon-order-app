package ph.lechon.backend.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ph.lechon.backend.auth.LoginRequest;
import ph.lechon.backend.auth.RefreshRequest;
import ph.lechon.backend.auth.RegisterRequest;
import ph.lechon.backend.auth.SupabaseAuthClient;
import ph.lechon.backend.auth.TokenResponse;

/**
 * Register, login, refresh and logout. register/login/token/refresh are public (see SecurityConfig);
 * logout needs a valid access token.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final SupabaseAuthClient auth;

    public AuthController(SupabaseAuthClient auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @SecurityRequirements
    @Operation(summary = "Create a customer account (and log in, unless email confirmation is required)")
    public ResponseEntity<Object> register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request.email(), request.password(), request.firstName(), request.lastName())
                .<ResponseEntity<Object>>map(t -> ResponseEntity.status(HttpStatus.CREATED).body(t))
                .orElseGet(() -> ResponseEntity.accepted().body(Map.of(
                        "message", "Account created. Check your email to confirm it before logging in.")));
    }

    @PostMapping("/login")
    @SecurityRequirements   // no lock icon: this endpoint is public
    @Operation(summary = "Log in with email and password and get an access token")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request.email(), request.password());
    }

    /** Used by Swagger UI's "Authorize" form (OAuth2 password flow). Not shown in the docs. */
    @PostMapping(path = "/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @SecurityRequirements
    @Operation(hidden = true)
    public TokenResponse token(@RequestParam String username, @RequestParam String password) {
        return auth.login(username, password);
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(summary = "Exchange a refresh token for a new access token")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return auth.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @Operation(summary = "Log out (ends this session)")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt) {
        auth.logout(jwt.getTokenValue());
        return ResponseEntity.noContent().build();
    }
}
