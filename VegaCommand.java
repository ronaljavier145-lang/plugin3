package com.vegacheat.boxpvp;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VegaCommand implements CommandExecutor, TabCompleter {

    private final VegaCheat plugin;

    public VegaCommand(VegaCheat plugin) {
        this.plugin = plugin;
    }

    private String msg(String path) {
        return ViolationManager.color(plugin.getConfig().getString("messages.prefix", "")
                + plugin.getConfig().getString(path, path).replaceFirst("^&8\\[&bVegaCheat&8\\] ", ""));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("vegacheat.admin") && !sender.hasPermission("vegacheat.alerts")) {
            sender.sendMessage(ViolationManager.color(plugin.getConfig()
                    .getString("messages.no-permission", "&cNo tienes permiso.")));
            return true;
        }

        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "alerts" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Solo jugadores.");
                    return true;
                }
                PlayerData d = plugin.data(p);
                d.alerts = !d.alerts;
                p.sendMessage(ViolationManager.color(plugin.getConfig().getString(
                        d.alerts ? "messages.alerts-on" : "messages.alerts-off")));
            }
            case "vl", "info" -> {
                if (args.length < 2) {
                    sender.sendMessage(ViolationManager.color("&cUso: /vegacheat vl <jugador>"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(ViolationManager.color("&cJugador no encontrado."));
                    return true;
                }
                PlayerData d = plugin.data(target);
                sender.sendMessage(ViolationManager.color("&b&lVegaCheat &7- VL de &f" + target.getName()
                        + " &8(&7ping " + target.getPing() + "ms&8)"));
                if (d.vl.isEmpty()) {
                    sender.sendMessage(ViolationManager.color("&aSin violaciones."));
                } else {
                    for (Map.Entry<String, Double> en : d.vl.entrySet()) {
                        sender.sendMessage(ViolationManager.color(
                                "&7- &f" + en.getKey() + "&7: &c" + String.format("%.1f", en.getValue())));
                    }
                }
            }
            case "reset" -> {
                if (!sender.hasPermission("vegacheat.admin")) {
                    sender.sendMessage(ViolationManager.color("&cNo tienes permiso."));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(ViolationManager.color("&cUso: /vegacheat reset <jugador>"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(ViolationManager.color("&cJugador no encontrado."));
                    return true;
                }
                plugin.data(target).vl.clear();
                sender.sendMessage(ViolationManager.color("&aVL de " + target.getName() + " reseteado."));
            }
            case "reload" -> {
                if (!sender.hasPermission("vegacheat.admin")) {
                    sender.sendMessage(ViolationManager.color("&cNo tienes permiso."));
                    return true;
                }
                plugin.reloadConfig();
                plugin.startDecayTask();
                sender.sendMessage(ViolationManager.color(plugin.getConfig()
                        .getString("messages.reloaded", "&aConfiguración recargada.")));
            }
            default -> {
                sender.sendMessage(ViolationManager.color("&b&lVegaCheat BoxPvP &7- comandos"));
                sender.sendMessage(ViolationManager.color("&f/vc alerts &7- activar/desactivar alertas"));
                sender.sendMessage(ViolationManager.color("&f/vc vl <jugador> &7- ver violaciones"));
                sender.sendMessage(ViolationManager.color("&f/vc reset <jugador> &7- resetear VL"));
                sender.sendMessage(ViolationManager.color("&f/vc reload &7- recargar config"));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : Arrays.asList("alerts", "vl", "reset", "reload", "help")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("vl") || args[0].equalsIgnoreCase("reset"))) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(p.getName());
            }
        }
        return out;
    }
}
