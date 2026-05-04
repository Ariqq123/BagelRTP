package dev.bagel.bagelrtp.velocity;

import java.time.Instant;
import java.util.UUID;

record PendingRtpRequest(UUID playerId, String targetServerId, String categoryId, String token, Instant createdAt) {
}
