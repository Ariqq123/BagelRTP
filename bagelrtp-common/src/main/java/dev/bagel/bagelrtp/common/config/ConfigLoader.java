package dev.bagel.bagelrtp.common.config;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class ConfigLoader {
    private ConfigLoader() {
    }

    public static BagelRtpConfig load(Path path, ConfigVariant variant) throws IOException {
        if (Files.notExists(path)) {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                writer.write(defaultConfig(variant));
            }
        }

        Object loaded;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            loaded = new Yaml().load(reader);
        }
        return BagelRtpConfig.parse(Configs.asMap(loaded));
    }

    public static String defaultConfig(ConfigVariant variant) {
        return variant == ConfigVariant.VELOCITY ? velocityDefaultConfig() : backendDefaultConfig();
    }

    private static String backendDefaultConfig() {
        return """
            # BagelRTP backend config. Install this file on every Paper/Folia backend.
            # Change server-id to the Velocity server name for this backend.
            server-id: overworld
            debug: false
            pending-timeout-seconds: 60

            gui:
              main-title: "RANDOM TELEPORT"
              category-title: "%category% RTP"
              confirm-title: "Confirm RTP"
              main-size: 27
              category-size: 27
              filler-item: GRAY_STAINED_GLASS_PANE
              back-button-item: ARROW
              close-button-item: BARRIER
              previous-page-item: SPECTRAL_ARROW
              next-page-item: TIPPED_ARROW
              confirm-item: LIME_WOOL
              cancel-item: RED_WOOL
              disabled-item: GRAY_DYE
              default-server-item: ENDER_PEARL
              show-offline-servers: true
              hide-unavailable-servers: false
              confirmation-enabled: false
              refresh-status-on-open: true

            permissions:
              require-category-permission: true
              require-server-permission: true
              hide-no-permission-categories: false
              hide-no-permission-servers: false

            categories:
              overworld:
                display-name: "&aOverworld"
                icon: GRASS_BLOCK
                description:
                  - "&7Teleport to a random location"
                  - "&7in one of the overworld servers"
                servers:
                  - overworld
                  - overworld1
                  - overworld2
                  - overworld3
              nether:
                display-name: "&cNether"
                icon: NETHERRACK
                description:
                  - "&7Teleport to a random location"
                  - "&7in one of the nether servers"
                servers:
                  - nether
                  - nether1
              end:
                display-name: "&eThe End"
                icon: END_STONE
                description:
                  - "&7Teleport to a random location"
                  - "&7in one of the end servers"
                servers:
                  - end
                  - end1

            servers:
              overworld:
                display-name: "&aOverworld"
                icon: GRASS_BLOCK
                world: world
                min-radius: 500
                max-radius: 5000
              overworld1:
                display-name: "&aOverworld 1"
                icon: GRASS_BLOCK
                world: world
              overworld2:
                display-name: "&aOverworld 2"
                icon: GRASS_BLOCK
                world: world
              overworld3:
                display-name: "&aOverworld 3"
                icon: GRASS_BLOCK
                world: world
              nether:
                display-name: "&cNether"
                icon: NETHERRACK
                world: world_nether
                min-radius: 250
                max-radius: 3000
              nether1:
                display-name: "&cNether 1"
                icon: NETHERRACK
                world: world_nether
              end:
                display-name: "&eThe End"
                icon: END_STONE
                world: world_the_end
                min-radius: 250
                max-radius: 3000
              end1:
                display-name: "&eThe End 1"
                icon: END_STONE
                world: world_the_end

            rtp:
              cooldown-seconds: 300
              warmup-seconds: 5
              cancel-warmup-on-move: true
              cancel-warmup-on-damage: true
              default-world: world
              min-radius: 500
              max-radius: 5000
              max-attempts: 64
              respect-world-border: true
              allow-water: false
              biome-blacklist: []
              unsafe-materials:
                - LAVA
                - FIRE
                - SOUL_FIRE
                - CACTUS
                - MAGMA_BLOCK
                - CAMPFIRE
                - SOUL_CAMPFIRE
                - SWEET_BERRY_BUSH
                - POWDER_SNOW
              worlds:
                world:
                  min-radius: 500
                  max-radius: 5000
                world_nether:
                  min-radius: 250
                  max-radius: 3000
                world_the_end:
                  min-radius: 250
                  max-radius: 3000

            messages:
              prefix: "&6&lBagelRTP &8» &r"
              no-permission: "&cYou do not have permission to do that."
              player-only: "&cOnly players can use this command."
              reload: "&aBagelRTP config reloaded."
              unknown-server: "&cUnknown RTP server: &f%server%&c."
              server-disabled: "&cThat RTP destination is disabled."
              category-denied: "&cYou do not have permission to use that category."
              server-denied: "&cYou do not have permission to use that server."
              cooldown: "&cYou can RTP again in &f%seconds%s&c."
              warmup-start: "&eTeleporting in &f%seconds%s&e. Do not move."
              warmup-cancelled: "&cTeleport cancelled."
              search-start: "&7Finding a safe location..."
              search-failed: "&cNo safe location was found. Try again later."
              teleport-success: "&aTeleported to a random location."
              teleport-failed: "&cTeleport failed. Try again later."
              cross-server-start: "&7Sending you to &f%server%&7..."
              cross-server-arrival: "&7Arrived on &f%server%&7. Finding a safe location..."
              proxy-unavailable: "&cThe proxy did not accept the RTP request."
              info-header: "&6BagelRTP status"
            """;
    }

    private static String velocityDefaultConfig() {
        return """
            # BagelRTP Velocity config. The proxy coordinates transfers only.
            debug: false
            pending-timeout-seconds: 60

            permissions:
              require-server-permission: true

            messages:
              prefix: "&6&lBagelRTP &8» &r"
              unknown-server: "&cUnknown RTP server: &f%server%&c."
              server-denied: "&cYou do not have permission to use that server."
              cross-server-start: "&7Sending you to &f%server%&7..."
              proxy-unavailable: "&cThe proxy did not accept the RTP request."
              teleport-failed: "&cTeleport failed. Try again later."
            """;
    }
}
