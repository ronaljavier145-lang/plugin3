package com.vegacheat.boxpvp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.Iterator;
import java.util.Map;

/** Gestiona los puntos de violación (VL), alertas y castigos. */
public final class ViolationManager {

    private final VegaCheat plugin;

    public ViolationManager(VegaCheat plugin) {
        this.plugin = plugin;
    }

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public boolean enabled(String check) {
        return plugin.getConfig().getBoolean("checks." + check + ".enabled", true);
    }

    public void flag(Player player, String check, double weight, String info) {
        if (player.hasPermission("vegacheat.bypass")) return;

        FileConfiguration cfg = plugin.getConfig();
        PlayerData data = plugin.data(player);
        double vl = data.vl.merge(check, weight, Double::sum);

        long now = System.currentTimeMillis();
        long cooldown = cfg.getLong("alert-cooldown-ms", 500);
        Long last = data.lastAlert.get(check);
        if (last == null || now - last >= cooldown) {
            data.lastAlert.put(check, now);
            String msg = color(cfg.getString("messages.alert",
                    "&8[&bVegaCheat&8] &f%player% &7falló &c%check% &8(&7%info%&8) &7VL: &c%vl%")
                    .replace("%player%", player.getName())
                    .replace("%check%", check)
                    .replace("%info%", info)
                    .replace("%vl%", String.format("%.1f", vl)));
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission("vegacheat.alerts") && plugin.data(staff).alerts) {
                    staff.sendMessage(msg);
                }
            }
            plugin.getLogger().info(ChatColor.stripColor(msg));
        }

        double punish = cfg.getDouble("checks." + check + ".punish-vl", 0);
        if (punish > 0 && vl >= punish) {
            data.vl.put(check, 0.0);
            for (String cmd : cfg.getStringList("checks." + check + ".punish-commands")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                        cmd.replace("%player%", player.getName()).replace("%check%", check));
            }
        }
    }

    /** Baja el VL de todos los jugadores (se llama periódicamente). */
    public void decay() {
        double amount = plugin.getConfig().getDouble("decay.amount", 1.0);
        for (PlayerData data : plugin.allData()) {
            Iterator<Map.Entry<String, Double>> it = data.vl.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Double> e = it.next();
                double nv = e.getValue() - amount;
                if (nv <= 0) it.remove();
                else e.setValue(nv);
            }
        }
    }
}
