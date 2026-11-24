package com.lechon.ordering.service;

import com.lechon.ordering.entity.User;
import com.lechon.ordering.repository.UserRepository;
import com.lechon.ordering.request.ProfileUpdateRequest;
import com.lechon.ordering.response.UserResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.FindAuthenticatedUser;
import com.lechon.ordering.util.Mappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository users;
    private final FindAuthenticatedUser currentUser;

    public UserService(UserRepository users, FindAuthenticatedUser currentUser) {
        this.users = users; this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public UserResponse getUserInfo() { return Mappers.user(load()); }

    /** Only first and last name can change; email, password and roles are not editable here. */
    @Transactional
    public UserResponse updateProfile(ProfileUpdateRequest request) {
        User user = load();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        return Mappers.user(users.save(user));
    }

    private User load() {
        return users.findById(currentUser.getAuthenticatedUser().getId())
                .orElseThrow(() -> Errors.notFound("User not found"));
    }
}
