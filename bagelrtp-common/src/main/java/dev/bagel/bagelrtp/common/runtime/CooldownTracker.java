package dev.bagel.bagelrtp.common.runtime;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CooldownTracker {
    private final Clock clock;
    private final Map<UUID, Long> expiresAtMillis = new ConcurrentHashMap<>();

    public CooldownTracker() {
        this(Clock.systemUTC());
    }

    CooldownTracker(Clock clock) {
        this.clock = clock;
    }

    public void set(UUID playerId, int seconds) {
        if (seconds <= 0) {
            expiresAtMillis.remove(playerId);
            return;
        }
        expiresAtMillis.put(playerId, clock.millis() + seconds * 1000L);
    }

    public long remainingSeconds(UUID playerId) {
        Long expires = expiresAtMillis.get(playerId);
        if (expires == null) {
            return 0L;
        }
        long remainingMillis = expires - clock.millis();
        if (remainingMillis <= 0L) {
            expiresAtMillis.remove(playerId);
            return 0L;
        }
        return Math.max(1L, (remainingMillis + 999L) / 1000L);
    }

    public void clear(UUID playerId) {
        expiresAtMillis.remove(playerId);
    }

    public void clearAll() {
        expiresAtMillis.clear();
    }
}
