package com.hospital.booking.config;

import com.hospital.booking.domain.Role;
import com.hospital.booking.entity.User;
import com.hospital.booking.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final String email;
    private final String password;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrap(@Value("${app.bootstrap.admin.email:}") String email,
                          @Value("${app.bootstrap.admin.password:}") String password,
                          UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.email = email;
        this.password = password;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) {
            return;
        }
        if (email.isBlank() || password.length() < 12) {
            throw new IllegalStateException("Set both APP_BOOTSTRAP_ADMIN_EMAIL and a 12+ character APP_BOOTSTRAP_ADMIN_PASSWORD");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        var existing = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existing.isPresent()) {
            if (existing.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException("Bootstrap admin email is already assigned to a non-admin account");
            }
            return;
        }

        User admin = new User();
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setFirstName("System");
        admin.setLastName("Administrator");
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
    }
}
