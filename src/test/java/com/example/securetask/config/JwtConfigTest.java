package com.example.securetask.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtConfigTest {

    private static SecretKey keyFor(String secret) {
        return new JwtConfig(new JwtProperties(secret, null, null)).jwtSecretKey();
    }

    @Test
    void generatesRandomKeyWhenNoSecretIsConfigured() {
        SecretKey first = keyFor("");
        SecretKey second = keyFor(null);

        assertThat(first.getAlgorithm()).isEqualTo("HmacSHA256");
        assertThat(first.getEncoded()).hasSize(64);
        // Une clé aléatoire différente à chaque génération : jamais de clé fixe dans le code
        assertThat(first.getEncoded()).isNotEqualTo(second.getEncoded());
    }

    @Test
    void usesConfiguredSecret() {
        String secret = "a-very-long-secret-of-at-least-32-characters";

        assertThat(keyFor(secret).getEncoded()).isEqualTo(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void rejectsTooShortSecret() {
        assertThatThrownBy(() -> keyFor("too-short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }
}
