package com.inkwell.auth.config;

import com.inkwell.auth.entity.User;
import com.inkwell.auth.entity.User.Provider;
import com.inkwell.auth.entity.User.Role;
import com.inkwell.auth.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class AdminUserSeeder {

    private static final Logger logger = LoggerFactory.getLogger(AdminUserSeeder.class);

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.enabled:true}")
    private boolean enabled;

    @Value("${app.seed.admin.username:admin}")
    private String username;

    @Value("${app.seed.admin.email:admin@inkwell.local}")
    private String email;

    @Value("${app.seed.admin.password:Admin@12345}")
    private String password;

    @Value("${app.seed.admin.full-name:InkWell Admin}")
    private String fullName;

    @Bean
    public CommandLineRunner seedAdminUser() {
        return args -> {
            if (!enabled) {
                logger.info("Admin user seeding is disabled.");
                return;
            }

            if (!userRepository.findAllByRole(Role.ADMIN).isEmpty()) {
                logger.info("Admin user already exists; skipping admin seed.");
                return;
            }

            Optional<User> existingUser = userRepository.findByUsername(username)
                    .or(() -> userRepository.findByEmail(email));

            User admin = existingUser.orElseGet(User::new);
            admin.setUsername(username);
            admin.setEmail(email);
            admin.setFullName(fullName);
            admin.setPasswordHash(passwordEncoder.encode(password));
            admin.setRole(Role.ADMIN);
            admin.setProvider(Provider.LOCAL);
            admin.setIsActive(true);
            if (admin.getCreatedAt() == null) {
                admin.setCreatedAt(LocalDateTime.now());
            }
            admin.setUpdatedAt(LocalDateTime.now());

            userRepository.save(admin);
            logger.info("Seeded first admin user with username '{}'.", username);
        };
    }
}
