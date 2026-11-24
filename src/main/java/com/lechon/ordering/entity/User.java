package com.lechon.ordering.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Table(name = "users")
@Entity
public class User extends BaseEntity implements UserDetails {

    @Column(nullable = false, length = 30)
    private String firstName;

    @Column(nullable = false, length = 30)
    private String lastName;

    @Column(unique = true, length = 100, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_authorities", joinColumns = @JoinColumn(name = "user_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "authority"}))
    private List<Authority> authorities = new ArrayList<>();

    @Column(nullable = false)
    private long tokenVersion;

    public User() {}

    public long getTokenVersion() { return tokenVersion; }
    public void invalidateTokens() { tokenVersion++; }

    public boolean isAdmin() {
        return authorities.stream().anyMatch(a -> Authority.ADMIN.equals(a.getAuthority()));
    }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    public void setAuthorities(List<Authority> authorities) { this.authorities = authorities; }
    @Override public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    @Override public String getUsername() { return email; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
