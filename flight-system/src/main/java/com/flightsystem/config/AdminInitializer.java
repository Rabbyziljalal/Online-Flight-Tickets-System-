package com.flightsystem.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.flightsystem.model.User;
import com.flightsystem.repository.UserRepository;

@Component
public class AdminInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String adminEmail = "rabbyziljalal@gmail.com";
        userRepository.findByEmail(adminEmail).ifPresentOrElse(
            user -> {
                if (!"ROLE_ADMIN".equals(user.getRole())) {
                    user.setRole("ROLE_ADMIN");
                    userRepository.save(user);
                    System.out.println("[FlyNova] Existing user promoted to ADMIN: " + adminEmail);
                } else {
                    System.out.println("[FlyNova] Admin account already configured: " + adminEmail);
                }
            },
            () -> {
                User admin = new User();
                admin.setName("Admin");
                admin.setEmail(adminEmail);
                admin.setPassword(passwordEncoder.encode("123456"));
                admin.setRole("ROLE_ADMIN");
                admin.setCreatedAt(java.time.LocalDateTime.now());
                userRepository.save(admin);
                System.out.println("[FlyNova] Admin account created: " + adminEmail);
            }
        );
    }
}