package com.example.securetask.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Paramètres JWT lus depuis application.yml / variables d'environnement.
 *
 * @param secret   clé HMAC (au moins 32 caractères). Vide en dev : une clé aléatoire est générée.
 * @param issuer   émetteur inscrit dans le jeton (claim "iss")
 * @param validity durée de validité d'un jeton
 */
@ConfigurationProperties(prefix = "securetask.jwt")
public record JwtProperties(String secret, String issuer, Duration validity) {

    public JwtProperties {
        if (issuer == null || issuer.isBlank()) {
            issuer = "securetask";
        }
        if (validity == null) {
            validity = Duration.ofMinutes(15);
        }
    }
}
