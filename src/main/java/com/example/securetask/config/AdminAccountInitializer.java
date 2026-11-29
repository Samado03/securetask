package com.example.securetask.config;

import com.example.securetask.user.AppUser;
import com.example.securetask.user.Role;
import com.example.securetask.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crée un compte administrateur au démarrage si ADMIN_PASSWORD est défini.
 * Aucun mot de passe administrateur n'est écrit dans le code ou dans Git.
 */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminEmail;
    private final String adminPassword;

    public AdminAccountInitializer(UserRepository users, PasswordEncoder passwordEncoder,
                                   @Value("${securetask.admin.username:admin}") String adminUsername,
                                   @Value("${securetask.admin.email:admin@securetask.local}") String adminEmail,
                                   @Value("${securetask.admin.password:}") String adminPassword) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminPassword == null || adminPassword.isBlank()) {
            log.info("ADMIN_PASSWORD non défini : aucun compte administrateur créé");
            return;
        }
        if (users.existsByUsernameIgnoreCase(adminUsername)) {
            return;
        }
        users.save(new AppUser(adminUsername, adminEmail, passwordEncoder.encode(adminPassword), Role.ADMIN));
        log.info("Compte administrateur '{}' créé", adminUsername);
    }
}
