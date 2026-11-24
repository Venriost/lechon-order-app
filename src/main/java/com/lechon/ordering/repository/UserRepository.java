package com.lechon.ordering.repository;

import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    @Query("select count(u) from User u join u.authorities a where a.authority = :role")
    long countWithRole(@Param("role") String role);

    default boolean existsWithRole(String role) { return countWithRole(role) > 0; }

    @Query(value = "select u from User u join u.authorities a where a.authority = :role",
            countQuery = "select count(u) from User u join u.authorities a where a.authority = :role")
    Page<User> findByRole(@Param("role") String role, Pageable pageable);

    @Query("select u from User u join u.authorities a where u.id = :id and a.authority = :role")
    Optional<User> findByIdAndRole(@Param("id") UUID id, @Param("role") String role);
}
