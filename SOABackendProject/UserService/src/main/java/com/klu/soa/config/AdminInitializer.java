package com.klu.soa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.klu.soa.entity.User;
import com.klu.soa.repository.UserRepository;

@Component
public class AdminInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminInitializer(UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.admin.email:admin@example.com}") String email,
                            @Value("${app.admin.password:admin123}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase();
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (userRepository.findByEmail(email).isEmpty()) {
            User admin = new User("System Administrator", email, "0000000000", "ADMIN",
                    passwordEncoder.encode(password));
            userRepository.save(admin);
        }
    }
}