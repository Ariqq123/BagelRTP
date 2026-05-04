package dev.bagel.bagelrtp.common.message;

import java.util.List;
import java.util.UUID;

public record PluginMessage(
    MessageType type,
    UUID playerId,
    String targetServerId,
    String categoryId,
    String token,
    boolean success,
    String text,
    List<String> requestedServers,
    List<ServerAvailability> availability
) {
    public static PluginMessage crossServerRequest(UUID playerId, String targetServerId, String categoryId) {
        return new PluginMessage(
            MessageType.CROSS_SERVER_REQUEST,
            playerId,
            targetServerId,
            categoryId,
            "",
            false,
            "",
            List.of(),
            List.of()
        );
    }

    public static PluginMessage arrivalRequest(UUID playerId, String targetServerId, String categoryId, String token) {
        return new PluginMessage(
            MessageType.ARRIVAL_REQUEST,
            playerId,
            targetServerId,
            categoryId,
            token,
            false,
            "",
            List.of(),
            List.of()
        );
    }

    public static PluginMessage availabilityRequest(List<String> requestedServers) {
        return new PluginMessage(
            MessageType.AVAILABILITY_REQUEST,
            null,
            "",
            "",
            "",
            false,
            "",
            List.copyOf(requestedServers),
            List.of()
        );
    }

    public static PluginMessage availabilityResponse(List<ServerAvailability> availability) {
        return new PluginMessage(
            MessageType.AVAILABILITY_RESPONSE,
            null,
            "",
            "",
            "",
            false,
            "",
            List.of(),
            List.copyOf(availability)
        );
    }

    public static PluginMessage rtpComplete(UUID playerId, String token, boolean success, String text) {
        return new PluginMessage(
            MessageType.RTP_COMPLETE,
            playerId,
            "",
            "",
            token,
            success,
            text,
            List.of(),
            List.of()
        );
    }
}
