package dev.bagel.bagelrtp.velocity;

import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Map;

final class VelocityText {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private VelocityText() {
    }

    static Component message(BagelRtpConfig config, String key) {
        return LEGACY.deserialize(config.messages().get("prefix") + config.messages().get(key));
    }

    static Component message(BagelRtpConfig config, String key, Map<String, String> replacements) {
        return LEGACY.deserialize(config.messages().get("prefix") + config.messages().format(key, replacements));
    }
}
