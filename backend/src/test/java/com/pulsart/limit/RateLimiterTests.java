package com.pulsart.limit;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimiterTests {

    private Instant now = Instant.parse("2027-01-01T12:00:00Z");
    private final RateLimiter limiter = new RateLimiter(2, Duration.ofMinutes(10), () -> now);

    private String refusal(String key) {
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> limiter.use(key));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, e.getStatusCode());
        return e.getReason();
    }

    @Test
    void refusesOverTheLimitUntilTheTimeIsOver() {
        limiter.use("ana");
        now = now.plus(Duration.ofMinutes(4));
        limiter.use("ana");

        assertEquals("Too many attempts. Please try again in 7 minutes", refusal("ana"));
        limiter.use("bob"); // has their own count

        now = now.plus(Duration.ofMinutes(6));
        limiter.use("ana");
    }

    @Test
    void tryingAgainDoesNotMakeItLonger() {
        limiter.use("ana");
        limiter.use("ana");
        now = now.plus(Duration.ofMinutes(9));
        refusal("ana");

        now = now.plus(Duration.ofMinutes(1));
        limiter.use("ana");
    }

    @Test
    void givingBackAndResettingMakeRoom() {
        limiter.use("ana");
        limiter.use("ana");
        limiter.giveBack("ana");
        limiter.use("ana");
        refusal("ana");

        limiter.reset("ana");
        limiter.use("ana");
        limiter.use("ana");
        refusal("ana");
    }

    @Test
    void forgetsOldKeys() {
        for (int i = 0; i < 100; i++) {
            limiter.use("visitor " + i);
        }
        now = now.plus(Duration.ofMinutes(10));
        limiter.use("ana");

        assertEquals(1, limiter.size());
    }
}
