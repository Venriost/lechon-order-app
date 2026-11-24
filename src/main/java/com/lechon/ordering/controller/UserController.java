package com.lechon.ordering.controller;

import com.lechon.ordering.request.PasswordUpdateRequest;
import com.lechon.ordering.request.ProfileUpdateRequest;
import com.lechon.ordering.response.UserResponse;
import com.lechon.ordering.service.AccountSecurityService;
import com.lechon.ordering.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
@Tag(name = "2. My profile")
public class UserController {
    private final UserService users;
    private final AccountSecurityService accounts;

    public UserController(UserService users, AccountSecurityService accounts) {
        this.users = users; this.accounts = accounts;
    }

    @GetMapping
    @Operation(summary = "Get my profile")
    public UserResponse getProfile() { return users.getUserInfo(); }

    @PutMapping
    @Operation(summary = "Update my name", description = "Only first and last name can be changed.")
    public UserResponse updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return users.updateProfile(request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change my password", description = "Invalidates existing tokens; log in again afterwards.")
    public void changePassword(@Valid @RequestBody PasswordUpdateRequest request) { accounts.changePassword(request); }
}
