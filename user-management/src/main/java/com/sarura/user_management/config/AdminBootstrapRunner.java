package com.sarura.user_management.config;

import com.sarura.user_management.entities.Role;
import com.sarura.user_management.entities.User;
import com.sarura.user_management.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates one ADMIN account on startup if none exists yet, so there's always a way
 * into the admin-only endpoints without a chicken-and-egg "who creates the first admin" problem.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.bootstrap.email:admin@sarura.local}")
    private String bootstrapEmail;

    @Value("${admin.bootstrap.password:}")
    private String bootstrapPassword;

    @Override
    public void run(String... args) {
        if (userRepository.findUserByRole(org.springframework.data.domain.PageRequest.of(0, 1), Role.ADMIN).hasContent()) {
            return;
        }

        if (bootstrapPassword == null || bootstrapPassword.isBlank()) {
            log.warn("No ADMIN account exists and ADMIN_BOOTSTRAP_PASSWORD is not set - skipping admin bootstrap. " +
                    "Set ADMIN_BOOTSTRAP_PASSWORD in .env and restart to create one.");
            return;
        }

        User admin = User.builder()
                .fullName("Admin")
                .email(bootstrapEmail)
                .password(passwordEncoder.encode(bootstrapPassword))
                .role(Role.ADMIN)
                .emailVerified(true)
                .phoneVerified(true)
                .enabled(true)
                .build();

        userRepository.save(admin);
        log.info("Bootstrap ADMIN account created: {}", bootstrapEmail);
    }
}
