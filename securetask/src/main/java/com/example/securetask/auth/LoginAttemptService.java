package com.example.securetask.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Protection contre la force brute : après N échecs de connexion pour un même nom d'utilisateur,
 * le compte est bloqué pendant une durée donnée (réponse HTTP 429).
 * Stockage en mémoire : suffisant pour une instance ; en production multi-instances, utiliser Redis.
 */
@Service
public class LoginAttemptService {

    private final int maxAttempts;
    private final Duration lockDuration;
    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(@Value("${securetask.security.login.max-attempts:5}") int maxAttempts,
                               @Value("${securetask.security.login.lock-duration:15m}") Duration lockDuration,
                               Clock clock) {
        this.maxAttempts = maxAttempts;
        this.lockDuration = lockDuration;
        this.clock = clock;
    }

    /** Lève TooManyAttemptsException si le compte est actuellement bloqué. */
    public void checkNotLocked(String username) {
        Attempts a = attempts.get(key(username));
        if (a != null && a.lockedUntil != null) {
            Instant now = clock.instant();
            if (now.isBefore(a.lockedUntil)) {
                throw new TooManyAttemptsException(Duration.between(now, a.lockedUntil));
            }
            attempts.remove(key(username));
        }
    }

    /** Enregistre un échec ; renvoie true si cet échec vient de déclencher le blocage. */
    public boolean recordFailure(String username) {
        Attempts a = attempts.computeIfAbsent(key(username), k -> new Attempts());
        synchronized (a) {
            a.failures++;
            if (a.failures >= maxAttempts && a.lockedUntil == null) {
                a.lockedUntil = clock.instant().plus(lockDuration);
                return true;
            }
            return false;
        }
    }

    public void recordSuccess(String username) {
        attempts.remove(key(username));
    }

    private static String key(String username) {
        return username == null ? "" : username.toLowerCase(Locale.ROOT);
    }

    private static final class Attempts {
        private int failures;
        private Instant lockedUntil;
    }
}
