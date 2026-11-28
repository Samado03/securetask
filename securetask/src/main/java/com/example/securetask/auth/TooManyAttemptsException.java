package com.example.securetask.auth;

import java.time.Duration;

/** Levée quand un compte est temporairement bloqué après trop d'échecs de connexion. */
public class TooManyAttemptsException extends RuntimeException {

    private final transient Duration retryAfter;

    public TooManyAttemptsException(Duration retryAfter) {
        super("Trop de tentatives de connexion. Réessayez plus tard.");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
