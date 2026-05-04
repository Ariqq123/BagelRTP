package dev.bagel.bagelrtp.common.message;

import dev.bagel.bagelrtp.common.BagelRtpConstants;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PluginMessageCodec {
    private PluginMessageCodec() {
    }

    public static byte[] encode(PluginMessage message) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(BagelRtpConstants.PROTOCOL_VERSION);
            out.writeUTF(message.type().name());
            switch (message.type()) {
                case CROSS_SERVER_REQUEST -> {
                    writeUuid(out, message.playerId());
                    out.writeUTF(message.targetServerId());
                    out.writeUTF(message.categoryId());
                }
                case ARRIVAL_REQUEST -> {
                    writeUuid(out, message.playerId());
                    out.writeUTF(message.targetServerId());
                    out.writeUTF(message.categoryId());
                    out.writeUTF(message.token());
                }
                case AVAILABILITY_REQUEST -> {
                    out.writeInt(message.requestedServers().size());
                    for (String serverId : message.requestedServers()) {
                        out.writeUTF(serverId);
                    }
                }
                case AVAILABILITY_RESPONSE -> {
                    out.writeInt(message.availability().size());
                    for (ServerAvailability availability : message.availability()) {
                        out.writeUTF(availability.serverId());
                        out.writeBoolean(availability.known());
                        out.writeBoolean(availability.online());
                        out.writeInt(availability.playerCount());
                    }
                }
                case RTP_COMPLETE -> {
                    writeUuid(out, message.playerId());
                    out.writeUTF(message.token());
                    out.writeBoolean(message.success());
                    out.writeUTF(message.text());
                }
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to encode BagelRTP plugin message", exception);
        }
    }

    public static Optional<PluginMessage> decode(byte[] payload) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload));
            int protocol = in.readInt();
            if (protocol != BagelRtpConstants.PROTOCOL_VERSION) {
                return Optional.empty();
            }

            MessageType type = MessageType.valueOf(in.readUTF());
            return switch (type) {
                case CROSS_SERVER_REQUEST -> Optional.of(PluginMessage.crossServerRequest(
                    readUuid(in),
                    in.readUTF(),
                    in.readUTF()
                ));
                case ARRIVAL_REQUEST -> Optional.of(PluginMessage.arrivalRequest(
                    readUuid(in),
                    in.readUTF(),
                    in.readUTF(),
                    in.readUTF()
                ));
                case AVAILABILITY_REQUEST -> {
                    int size = in.readInt();
                    List<String> servers = new ArrayList<>(size);
                    for (int index = 0; index < size; index++) {
                        servers.add(in.readUTF());
                    }
                    yield Optional.of(PluginMessage.availabilityRequest(servers));
                }
                case AVAILABILITY_RESPONSE -> {
                    int size = in.readInt();
                    List<ServerAvailability> availability = new ArrayList<>(size);
                    for (int index = 0; index < size; index++) {
                        availability.add(new ServerAvailability(in.readUTF(), in.readBoolean(), in.readBoolean(), in.readInt()));
                    }
                    yield Optional.of(PluginMessage.availabilityResponse(availability));
                }
                case RTP_COMPLETE -> Optional.of(PluginMessage.rtpComplete(
                    readUuid(in),
                    in.readUTF(),
                    in.readBoolean(),
                    in.readUTF()
                ));
            };
        } catch (IOException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private static void writeUuid(DataOutputStream out, UUID uuid) throws IOException {
        out.writeLong(uuid.getMostSignificantBits());
        out.writeLong(uuid.getLeastSignificantBits());
    }

    private static UUID readUuid(DataInputStream in) throws IOException {
        return new UUID(in.readLong(), in.readLong());
    }
}
