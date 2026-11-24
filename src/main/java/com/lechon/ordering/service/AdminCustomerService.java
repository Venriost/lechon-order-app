package com.lechon.ordering.service;

import java.util.UUID;
import com.lechon.ordering.entity.Authority;
import com.lechon.ordering.entity.User;
import com.lechon.ordering.entity.VerificationStatus;
import com.lechon.ordering.repository.IdentityVerificationRepository;
import com.lechon.ordering.repository.UserRepository;
import com.lechon.ordering.response.CustomerResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.util.Errors;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminCustomerService {
    private final UserRepository users;
    private final IdentityVerificationRepository verifications;

    public AdminCustomerService(UserRepository users, IdentityVerificationRepository verifications) {
        this.users = users; this.verifications = verifications;
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> list(Pageable p) {
        return PageResponse.of(users.findByRole(Authority.CUSTOMER, p), this::toResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(UUID id) {
        return toResponse(users.findByIdAndRole(id, Authority.CUSTOMER).orElseThrow(() -> Errors.notFound("Customer not found")));
    }

    private CustomerResponse toResponse(User u) {
        VerificationStatus status = verifications.findFirstByUserIdOrderBySubmittedAtDesc(u.getId())
                .map(v -> v.getStatus()).orElse(null);
        return new CustomerResponse(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.getCreatedAt(), status);
    }
}
