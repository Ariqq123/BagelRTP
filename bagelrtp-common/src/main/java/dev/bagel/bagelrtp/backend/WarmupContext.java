package dev.bagel.bagelrtp.backend;

import org.bukkit.Location;

record WarmupContext(CancellableTask task, Location origin) {
}
