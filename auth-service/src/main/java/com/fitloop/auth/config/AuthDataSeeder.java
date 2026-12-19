package com.fitloop.auth.config;

import com.fitloop.auth.model.AppUser;
import com.fitloop.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        String email = "parth@example.com";
        if (userRepository.existsByEmail(email)) {
            return;
        }

        AppUser demo = new AppUser();
        demo.setEmail(email);
        demo.setPasswordHash(passwordEncoder.encode("password123"));
        demo.setFullName("Parth");
        demo.setRolesCsv("CUSTOMER");
        userRepository.save(demo);
    }
}
