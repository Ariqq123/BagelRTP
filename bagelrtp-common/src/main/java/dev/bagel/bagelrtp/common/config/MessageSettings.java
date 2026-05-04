package dev.bagel.bagelrtp.common.config;

import java.util.LinkedHashMap;
import java.util.Map;

public record MessageSettings(Map<String, String> values) {
    static MessageSettings parse(Map<String, Object> root) {
        Map<String, String> defaults = defaults();
        Map<String, String> messages = new LinkedHashMap<>(defaults);
        for (Map.Entry<String, Object> entry : root.entrySet()) {
            messages.put(entry.getKey(), String.valueOf(entry.getValue()));
        }
        return new MessageSettings(Map.copyOf(messages));
    }

    public String get(String key) {
        return values.getOrDefault(key, "");
    }

    public String format(String key, Map<String, String> replacements) {
        String text = get(key);
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            text = text.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return text;
    }

    private static Map<String, String> defaults() {
        Map<String, String> messages = new LinkedHashMap<>();
        messages.put("prefix", "&6&lBagelRTP &8» &r");
        messages.put("no-permission", "&cYou do not have permission to do that.");
        messages.put("player-only", "&cOnly players can use this command.");
        messages.put("reload", "&aBagelRTP config reloaded.");
        messages.put("unknown-server", "&cUnknown RTP server: &f%server%&c.");
        messages.put("server-disabled", "&cThat RTP destination is disabled.");
        messages.put("category-denied", "&cYou do not have permission to use that category.");
        messages.put("server-denied", "&cYou do not have permission to use that server.");
        messages.put("cooldown", "&cYou can RTP again in &f%seconds%s&c.");
        messages.put("warmup-start", "&eTeleporting in &f%seconds%s&e. Do not move.");
        messages.put("warmup-cancelled", "&cTeleport cancelled.");
        messages.put("search-start", "&7Finding a safe location...");
        messages.put("search-failed", "&cNo safe location was found. Try again later.");
        messages.put("teleport-success", "&aTeleported to a random location.");
        messages.put("teleport-failed", "&cTeleport failed. Try again later.");
        messages.put("cross-server-start", "&7Sending you to &f%server%&7...");
        messages.put("cross-server-arrival", "&7Arrived on &f%server%&7. Finding a safe location...");
        messages.put("proxy-unavailable", "&cThe proxy did not accept the RTP request.");
        messages.put("info-header", "&6BagelRTP status");
        return messages;
    }
}
