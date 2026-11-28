package com.example.securetask;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SecureTaskApplicationTests {

    @Test
    void contextLoads() {
        // Vérifie que le contexte Spring démarre (configuration, Flyway, JPA, sécurité)
    }
}
