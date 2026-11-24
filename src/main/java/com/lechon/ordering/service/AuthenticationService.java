package com.lechon.ordering.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import com.lechon.ordering.entity.Authority;
import com.lechon.ordering.entity.User;
import com.lechon.ordering.repository.UserRepository;
import com.lechon.ordering.request.AuthenticationRequest;
import com.lechon.ordering.request.RegisterRequest;
import com.lechon.ordering.response.AuthenticationResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.FindAuthenticatedUser;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final FindAuthenticatedUser currentUser;

    public AuthenticationService(UserRepository users, PasswordEncoder passwords,
                                 AuthenticationManager authenticationManager, JwtService jwtService,
                                 FindAuthenticatedUser currentUser) {
        this.users = users; this.passwords = passwords; this.authenticationManager = authenticationManager;
        this.jwtService = jwtService; this.currentUser = currentUser;
    }

    /** Public registration always creates a CUSTOMER. Roles are never read from the request. */
    @Transactional
    public void register(RegisterRequest input) {
        String email = input.getEmail().trim().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).isPresent()) throw Errors.conflict("Email already taken");
        User user = new User();
        user.setFirstName(input.getFirstName().trim());
        user.setLastName(input.getLastName().trim());
        user.setEmail(email);
        user.setPassword(passwords.encode(input.getPassword()));
        user.setAuthorities(new ArrayList<>(List.of(new Authority(Authority.CUSTOMER))));
        users.save(user);
    }

    @Transactional(readOnly = true)
    public AuthenticationResponse login(AuthenticationRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.getPassword()));
        User user = users.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        return new AuthenticationResponse(jwtService.generateToken(new HashMap<>(), user));
    }

    /** Bumps the user's token version, which invalidates every token issued so far. */
    @Transactional
    public void logout() {
        User user = users.findById(currentUser.getAuthenticatedUser().getId())
                .orElseThrow(() -> Errors.notFound("User not found"));
        user.invalidateTokens();
        users.save(user);
    }
}
