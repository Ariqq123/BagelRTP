package dev.bagel.bagelrtp.backend;

import dev.bagel.bagelrtp.common.config.BagelRtpConfig;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Map;

public final class BukkitText {
    private BukkitText() {
    }

    public static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    public static void send(CommandSender sender, BagelRtpConfig config, String key) {
        sender.sendMessage(color(config.messages().get("prefix") + config.messages().get(key)));
    }

    public static void send(CommandSender sender, BagelRtpConfig config, String key, Map<String, String> replacements) {
        sender.sendMessage(color(config.messages().get("prefix") + config.messages().format(key, replacements)));
    }
}
