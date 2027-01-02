package com.pulsart.limit;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.Map;

/**
 * Counts how often something happens per key, for example per email. Over the limit it answers 429
 * until the time is over, which starts with the first use. The counts are only in memory, so a restart
 * clears them. That is enough for one server.
 */
public class RateLimiter {

    private record Count(Instant end, int used) {
    }

    private final int maximum;
    private final Duration time;
    private final InstantSource clock;
    private final Map<String, Count> counts = new HashMap<>();
    private Instant nextCleanup;

    public RateLimiter(int maximum, Duration time, InstantSource clock) {
        this.maximum = maximum;
        this.time = time;
        this.clock = clock;
        this.nextCleanup = clock.instant().plus(time);
    }

    /** Counts first and decides then, so many requests at the same moment cannot slip through. */
    public synchronized void use(String key) {
        Instant now = clock.instant();
        removeOld(now);
        Count count = counts.get(key);
        if (count == null || !now.isBefore(count.end())) {
            count = new Count(now.plus(time), 0);
        }
        if (count.used() >= maximum) {
            long minutes = Duration.between(now, count.end()).toMinutes() + 1;
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Please try again in " + minutes + (minutes == 1 ? " minute" : " minutes"));
        }
        counts.put(key, new Count(count.end(), count.used() + 1));
    }

    /** For a use that should not count after all. */
    public synchronized void giveBack(String key) {
        counts.computeIfPresent(key, (k, count) -> new Count(count.end(), Math.max(0, count.used() - 1)));
    }

    public synchronized void reset(String key) {
        counts.remove(key);
    }

    /** Otherwise every key would stay in memory forever. */
    private void removeOld(Instant now) {
        if (!now.isBefore(nextCleanup)) {
            counts.values().removeIf(count -> !now.isBefore(count.end()));
            nextCleanup = now.plus(time);
        }
    }

    synchronized int size() {
        return counts.size();
    }
}
