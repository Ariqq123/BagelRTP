package dev.bagel.bagelrtp.backend;

import dev.bagel.bagelrtp.common.config.RtpSettings;
import dev.bagel.bagelrtp.common.config.RtpTarget;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public final class SafeLocationUtil {
    private SafeLocationUtil() {
    }

    public static int[] randomCoordinates(RtpTarget target) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int radius = random.nextInt(target.minRadius(), target.maxRadius() + 1);
        double angle = random.nextDouble(0.0D, Math.PI * 2.0D);
        int x = (int) Math.round(Math.cos(angle) * radius);
        int z = (int) Math.round(Math.sin(angle) * radius);
        return new int[]{x, z};
    }

    public static boolean withinWorldBorder(World world, int x, int z) {
        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();
        double half = border.getSize() / 2.0D;
        return x >= center.getX() - half
            && x <= center.getX() + half
            && z >= center.getZ() - half
            && z <= center.getZ() + half;
    }

    public static Optional<Location> findSafeLocation(World world, int x, int z, RtpSettings settings) {
        if (settings.respectWorldBorder() && !withinWorldBorder(world, x, z)) {
            return Optional.empty();
        }

        Block ground = world.getHighestBlockAt(x, z);
        int y = ground.getY() + 1;
        if (ground.getY() <= world.getMinHeight() || y >= world.getMaxHeight() - 1) {
            return Optional.empty();
        }

        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        if (!isSafeGround(ground.getType(), settings)) {
            return Optional.empty();
        }
        if (!feet.isPassable() || !head.isPassable()) {
            return Optional.empty();
        }
        if (isUnsafe(feet.getType(), settings) || isUnsafe(head.getType(), settings)) {
            return Optional.empty();
        }
        if (settings.biomeBlacklist().contains(feet.getBiome().name().toUpperCase())) {
            return Optional.empty();
        }

        Location location = new Location(world, x + 0.5D, y, z + 0.5D);
        location.setYaw(ThreadLocalRandom.current().nextFloat(-180.0F, 180.0F));
        location.setPitch(0.0F);
        return Optional.of(location);
    }

    private static boolean isSafeGround(Material material, RtpSettings settings) {
        if (!material.isSolid()) {
            return false;
        }
        if (!settings.allowWater() && material == Material.WATER) {
            return false;
        }
        return !isUnsafe(material, settings);
    }

    private static boolean isUnsafe(Material material, RtpSettings settings) {
        if (!settings.allowWater() && material == Material.WATER) {
            return true;
        }
        return settings.unsafeMaterials().contains(material.name());
    }
}
