package com.lechon.ordering.service;

import com.lechon.ordering.repository.UserRepository;
import com.lechon.ordering.request.PasswordUpdateRequest;
import com.lechon.ordering.util.FindAuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Password handling (kept from the starter).
@Service
public class AccountSecurityService {
    private final UserRepository users;
    private final FindAuthenticatedUser currentUser;
    private final PasswordEncoder passwords;
    public AccountSecurityService(UserRepository users, FindAuthenticatedUser currentUser, PasswordEncoder passwords) {
        this.users = users; this.currentUser = currentUser; this.passwords = passwords;
    }
    @Transactional
    public void changePassword(PasswordUpdateRequest request) {
        var user = currentUser.getAuthenticatedUser();
        if (!passwords.matches(request.getOldPassword(), user.getPassword()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        if (!request.getNewPassword().equals(request.getNewPassword2()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New passwords do not match");
        if (request.getOldPassword().equals(request.getNewPassword()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different");
        user.setPassword(passwords.encode(request.getNewPassword()));
        user.invalidateTokens();
        users.save(user);
    }
}
