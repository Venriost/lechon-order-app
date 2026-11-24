package com.lechon.ordering.repository;

import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.Address;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, UUID> {
    Page<Address> findByUserId(UUID userId, Pageable pageable);
    Optional<Address> findByIdAndUserId(UUID id, UUID userId);
}
