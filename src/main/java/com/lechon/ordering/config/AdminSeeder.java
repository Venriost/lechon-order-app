package com.lechon.ordering.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.lechon.ordering.entity.Authority;
import com.lechon.ordering.entity.User;
import com.lechon.ordering.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Creates the first ADMIN from environment variables, only when no admin exists yet. */
@Configuration
public class AdminSeeder {
    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    @Bean
    CommandLineRunner seedAdmin(UserRepository users, PasswordEncoder passwords,
                                @Value("${app.admin.email:}") String email,
                                @Value("${app.admin.password:}") String password) {
        return args -> {
            if (email.isBlank() || password.isBlank()) {
                log.info("ADMIN_EMAIL/ADMIN_PASSWORD not set; no admin seeded.");
                return;
            }
            if (users.existsWithRole(Authority.ADMIN)) return;
            String normalized = email.trim().toLowerCase(Locale.ROOT);
            if (users.findByEmail(normalized).isPresent()) {
                log.warn("Admin seeding skipped: {} already exists as a non-admin account. Existing accounts are never elevated.", normalized);
                return;
            }
            User admin = new User();
            admin.setFirstName("System");
            admin.setLastName("Admin");
            admin.setEmail(normalized);
            admin.setPassword(passwords.encode(password));
            admin.setAuthorities(new ArrayList<>(List.of(new Authority(Authority.ADMIN))));
            users.save(admin);
            log.info("Seeded initial admin account {}", normalized);
        };
    }
}
