package dev.bagel.bagelrtp.common.message;

public record ServerAvailability(String serverId, boolean known, boolean online, int playerCount) {
    public static ServerAvailability unknown(String serverId) {
        return new ServerAvailability(serverId, false, false, -1);
    }
}
