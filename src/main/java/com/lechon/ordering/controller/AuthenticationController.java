package com.lechon.ordering.controller;

import com.lechon.ordering.request.AuthenticationRequest;
import com.lechon.ordering.request.RegisterRequest;
import com.lechon.ordering.response.AuthenticationResponse;
import com.lechon.ordering.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@SecurityRequirements
@RestController
@RequestMapping("/api/auth")
@Tag(name = "1. Authentication", description = "Register, log in and log out")
public class AuthenticationController {
    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @Operation(summary = "Register a customer", description = "Always creates a CUSTOMER. Any role in the payload is ignored.")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/register")
    public void register(@Valid @RequestBody RegisterRequest request) { authenticationService.register(request); }

    @Operation(summary = "Log in", description = "Returns a JWT. Click Authorize in Swagger and paste the token.")
    @PostMapping("/login")
    public AuthenticationResponse login(@Valid @RequestBody AuthenticationRequest request) {
        return authenticationService.login(request);
    }

    @Operation(summary = "Log out",
            description = "Invalidates every token issued to the current user (server-side token version bump). Log in again for a new token.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/logout")
    public void logout() { authenticationService.logout(); }
}
