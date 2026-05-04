package dev.bagel.bagelrtp.backend;

import dev.bagel.bagelrtp.common.message.ServerAvailability;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AvailabilityCache {
    private final Map<String, ServerAvailability> availability = new ConcurrentHashMap<>();

    public ServerAvailability get(String serverId) {
        return availability.getOrDefault(serverId, ServerAvailability.unknown(serverId));
    }

    public void put(ServerAvailability serverAvailability) {
        availability.put(serverAvailability.serverId(), serverAvailability);
    }

    public void clear() {
        availability.clear();
    }
}
