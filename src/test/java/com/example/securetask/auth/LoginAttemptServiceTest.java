package com.example.securetask.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    /** Horloge contrôlable pour simuler l'écoulement du temps. */
    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptService service = new LoginAttemptService(3, Duration.ofMinutes(15), clock);

    @Test
    void locksAfterMaxFailures() {
        assertThat(service.recordFailure("bob")).isFalse();
        assertThat(service.recordFailure("bob")).isFalse();
        assertThat(service.recordFailure("BOB")).isTrue(); // insensible à la casse

        assertThatThrownBy(() -> service.checkNotLocked("bob"))
                .isInstanceOf(TooManyAttemptsException.class)
                .satisfies(e -> assertThat(((TooManyAttemptsException) e).getRetryAfter())
                        .isEqualTo(Duration.ofMinutes(15)));
    }

    @Test
    void unlocksAfterLockDuration() {
        for (int i = 0; i < 3; i++) {
            service.recordFailure("alice");
        }
        clock.now = clock.now.plus(Duration.ofMinutes(16));
        assertThatCode(() -> service.checkNotLocked("alice")).doesNotThrowAnyException();
        // le compteur est remis à zéro
        assertThat(service.recordFailure("alice")).isFalse();
    }

    @Test
    void successResetsCounter() {
        service.recordFailure("carol");
        service.recordFailure("carol");
        service.recordSuccess("carol");
        assertThat(service.recordFailure("carol")).isFalse();
        assertThatCode(() -> service.checkNotLocked("carol")).doesNotThrowAnyException();
    }
}
