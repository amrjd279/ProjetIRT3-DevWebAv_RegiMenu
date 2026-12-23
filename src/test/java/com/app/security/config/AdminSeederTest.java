package com.app.security.config;

import com.app.security.repository.AuthUserJdbcRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminSeederTest {

    @Mock
    private AuthUserJdbcRepository authUserJdbcRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminSeeder adminSeeder;

    @BeforeEach
    void setUp() {
        adminSeeder = new AdminSeeder(authUserJdbcRepository, passwordEncoder, "", "", "");
    }

    @Test
    void shouldNotCreateAnAdministratorWithoutExplicitBootstrapConfiguration() {
        adminSeeder.run();

        verifyNoInteractions(authUserJdbcRepository, passwordEncoder);
    }

    @Test
    void shouldRejectIncompleteBootstrapConfiguration() {
        adminSeeder = new AdminSeeder(
                authUserJdbcRepository,
                passwordEncoder,
                "bootstrap-admin",
                "admin@example.com",
                "short"
        );

        assertThrows(IllegalStateException.class, () -> adminSeeder.run());
        verifyNoInteractions(authUserJdbcRepository, passwordEncoder);
    }

    @Test
    void shouldCreateAdministratorOnlyFromExplicitBootstrapCredentials() {
        String password = "long-bootstrap-password";
        adminSeeder = new AdminSeeder(
                authUserJdbcRepository,
                passwordEncoder,
                "bootstrap-admin",
                "admin@example.com",
                password
        );
        when(authUserJdbcRepository.existsByUsername("bootstrap-admin")).thenReturn(false);
        when(passwordEncoder.encode(password)).thenReturn("hashed-password");

        adminSeeder.run();

        verify(authUserJdbcRepository).createUser(
                "bootstrap-admin",
                "admin@example.com",
                "hashed-password",
                "ROLE_ADMIN"
        );
    }

    @Test
    void shouldNotResetAnExistingBootstrapAccount() {
        adminSeeder = new AdminSeeder(
                authUserJdbcRepository,
                passwordEncoder,
                "bootstrap-admin",
                "admin@example.com",
                "long-bootstrap-password"
        );
        when(authUserJdbcRepository.existsByUsername("bootstrap-admin")).thenReturn(true);

        adminSeeder.run();

        verify(authUserJdbcRepository, never()).createUser(
                anyString(),
                anyString(),
                anyString(),
                anyString()
        );
        verifyNoInteractions(passwordEncoder);
    }
}
