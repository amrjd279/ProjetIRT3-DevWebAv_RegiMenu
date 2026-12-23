package com.app.security.config;

import com.app.security.repository.AuthUserJdbcRepository;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Initialise un compte administrateur par défaut au démarrage s'il n'existe pas encore,
 * afin de faciliter le développement et les tests du module Admin.
 */
@Component
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AuthUserJdbcRepository authUserJdbcRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapUsername;
    private final String bootstrapEmail;
    private final String bootstrapPassword;

    public AdminSeeder(
            AuthUserJdbcRepository authUserJdbcRepository,
            PasswordEncoder passwordEncoder,
            @Value("${admin.bootstrap.username:}") String bootstrapUsername,
            @Value("${admin.bootstrap.email:}") String bootstrapEmail,
            @Value("${admin.bootstrap.password:}") String bootstrapPassword) {
        this.authUserJdbcRepository = authUserJdbcRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapUsername = bootstrapUsername;
        this.bootstrapEmail = bootstrapEmail;
        this.bootstrapPassword = bootstrapPassword;
    }

    @Override
    public void run(String... args) {
        if (isBlank(bootstrapUsername) && isBlank(bootstrapEmail) && isBlank(bootstrapPassword)) {
            log.info("Aucun compte administrateur initial configuré.");
            return;
        }

        if (isBlank(bootstrapUsername)
                || isBlank(bootstrapEmail)
                || bootstrapPassword == null
                || bootstrapPassword.length() < 12) {
            throw new IllegalStateException(
                    "Configure ADMIN_BOOTSTRAP_USERNAME, ADMIN_BOOTSTRAP_EMAIL and an ADMIN_BOOTSTRAP_PASSWORD of at least 12 characters.");
        }

        if (authUserJdbcRepository.existsByUsername(bootstrapUsername)) {
            log.info("Le compte administrateur initial configuré existe déjà.");
            return;
        }

        String hashedPassword = passwordEncoder.encode(bootstrapPassword);
        authUserJdbcRepository.createUser(bootstrapUsername, bootstrapEmail, hashedPassword, "ROLE_ADMIN");
        log.info("Compte administrateur initial créé à partir de la configuration d’environnement.");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
