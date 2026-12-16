
package com.homso.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.homso.entity.User;
import com.homso.enums.RoleType;
import com.homso.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

        String email = "admin@homso.com";

        if (userRepository.existsByEmail(email)) {
            return;
        }

        String password = System.getenv("HOMSO_ADMIN_PASSWORD");

        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                "HOMSO_ADMIN_PASSWORD is required");
        }

        User admin = new User();

        admin.setName("HOMSO Admin");
        admin.setEmail(email);
        admin.setMobileNumber("9999999999");
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(RoleType.ADMIN);
        admin.setActive(true);

        userRepository.save(admin);

        System.out.println("Development ADMIN created successfully");
    }
}
