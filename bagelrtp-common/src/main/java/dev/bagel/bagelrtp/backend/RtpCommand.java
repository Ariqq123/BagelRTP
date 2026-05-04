package dev.bagel.bagelrtp.backend;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RtpCommand implements CommandExecutor, TabCompleter {
    private final BackendRtpController controller;

    public RtpCommand(BackendRtpController controller) {
        this.controller = controller;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        return controller.handleCommand(sender, args);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return controller.tabCompletions(sender, args).stream()
            .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(prefix))
            .sorted()
            .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }
}
