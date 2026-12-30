package com.example.equipment.security;

import com.example.equipment.user.User;
import com.example.equipment.user.UserRepository;
import com.example.equipment.user.UserRole;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DemoUserInitializer {

    @Bean
    public ApplicationRunner createDemoUsers(UserRepository userRepository, PasswordEncoder passwordEncoder,
            @Value("${app.demo-users.enabled:true}") boolean enabled) {

        return args -> {

            if (!enabled) {
                return;
            }

            createUser(userRepository, passwordEncoder, "alice", "UserPass123!", UserRole.USER);

            createUser(userRepository, passwordEncoder, "bob", "UserPass123!", UserRole.USER);

            createUser(userRepository, passwordEncoder, "manager", "ManagerPass123!", UserRole.MANAGER);
        };
    }

    private void createUser(UserRepository repository, PasswordEncoder encoder, String username, String password,
            UserRole role) {

        if (repository.existsByUsername(username)) {
            return;
        }

        User user = User.builder().username(username).password(encoder.encode(password)).role(role).enabled(true)
                .build();

        repository.save(user);
    }
}
