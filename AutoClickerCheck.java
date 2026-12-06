package com.vegacheat.boxpvp.checks;

import com.vegacheat.boxpvp.PlayerData;
import com.vegacheat.boxpvp.VegaCheat;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAnimationEvent;

/** Detecta CPS demasiado alto y clicks con intervalos demasiado regulares. */
public final class AutoClickerCheck implements Listener {

    private final VegaCheat plugin;

    public AutoClickerCheck(VegaCheat plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent e) {
        if (!plugin.violations().enabled("autoclicker")) return;

        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.SPECTATOR) return;
        if (p.hasPermission("vegacheat.bypass")) return;

        PlayerData d = plugin.data(p);
        long now = System.currentTimeMillis();

        // Romper/colocar bloques también hace swing: no lo contamos.
        if (now - d.lastBlockAction < 400) return;

        d.clicks.addLast(now);
        while (!d.clicks.isEmpty() && now - d.clicks.peekFirst() > 1000) d.clicks.pollFirst();
        int cps = d.clicks.size();

        int samples = plugin.getConfig().getInt("checks.autoclicker.consistency-samples", 25);
        if (d.lastClick > 0) {
            long interval = now - d.lastClick;
            if (interval < 1000) {
                d.intervals.addLast(interval);
                while (d.intervals.size() > samples) d.intervals.pollFirst();
            }
        }
        d.lastClick = now;

        // 1) CPS máximo
        int maxCps = plugin.getConfig().getInt("checks.autoclicker.max-cps", 18);
        if (cps > maxCps) {
            plugin.violations().flag(p, "autoclicker", 1.0, "cps=" + cps);
        }

        // 2) Consistencia (desviación estándar de los intervalos)
        if (d.intervals.size() >= samples) {
            double mean = 0;
            for (long v : d.intervals) mean += v;
            mean /= d.intervals.size();

            double variance = 0;
            for (long v : d.intervals) variance += (v - mean) * (v - mean);
            double std = Math.sqrt(variance / d.intervals.size());

            double minStd = plugin.getConfig().getDouble("checks.autoclicker.min-stddev", 7.0);
            if (mean < 200 && std < minStd) {
                plugin.violations().flag(p, "autoclicker", 2.0,
                        String.format("std=%.1f avg=%.0fms", std, mean));
                d.intervals.clear();
            }
        }
    }
}
