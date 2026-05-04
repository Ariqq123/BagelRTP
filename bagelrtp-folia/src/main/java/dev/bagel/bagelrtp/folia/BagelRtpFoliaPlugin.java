package dev.bagel.bagelrtp.folia;

import dev.bagel.bagelrtp.backend.BackendEventListener;
import dev.bagel.bagelrtp.backend.BackendRtpController;
import dev.bagel.bagelrtp.backend.RtpCommand;
import dev.bagel.bagelrtp.common.BagelRtpConstants;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.logging.Level;

public final class BagelRtpFoliaPlugin extends JavaPlugin {
    private BackendRtpController controller;

    @Override
    public void onEnable() {
        FoliaPlatform platform = new FoliaPlatform(this);
        controller = new BackendRtpController(platform, new FoliaSafeTeleportFinder(platform));
        try {
            controller.load();
        } catch (IOException exception) {
            getLogger().log(Level.SEVERE, "Unable to load BagelRTP config", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getMessenger().registerOutgoingPluginChannel(this, BagelRtpConstants.CHANNEL);
        getServer().getMessenger().registerIncomingPluginChannel(this, BagelRtpConstants.CHANNEL, controller);
        getServer().getPluginManager().registerEvents(new BackendEventListener(controller), this);

        RtpCommand command = new RtpCommand(controller);
        PluginCommand rtp = getCommand("rtp");
        if (rtp != null) {
            rtp.setExecutor(command);
            rtp.setTabCompleter(command);
        }
    }

    @Override
    public void onDisable() {
        if (controller != null) {
            getServer().getMessenger().unregisterIncomingPluginChannel(this, BagelRtpConstants.CHANNEL, controller);
            getServer().getMessenger().unregisterOutgoingPluginChannel(this, BagelRtpConstants.CHANNEL);
        }
    }
}
