package com.vegacheat.boxpvp.checks;

import com.vegacheat.boxpvp.VegaCheat;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.util.BoundingBox;

/** Detecta golpes desde una distancia mayor a la permitida. */
public final class ReachCheck implements Listener {

    private final VegaCheat plugin;

    public ReachCheck(VegaCheat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player attacker)) return;
        if (!(e.getEntity() instanceof LivingEntity target)) return;
        if (e.getCause() != DamageCause.ENTITY_ATTACK) return;
        if (!plugin.violations().enabled("reach")) return;

        GameMode gm = attacker.getGameMode();
        if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) return;
        if (attacker.hasPermission("vegacheat.bypass")) return;

        double distance = distanceToHitbox(attacker.getEyeLocation(), target.getBoundingBox());

        double max = plugin.getConfig().getDouble("checks.reach.max-distance", 3.1);
        if (plugin.getConfig().getBoolean("checks.reach.ping-compensation", true)) {
            int ping = Math.min(Math.max(attacker.getPing(), 0), 250);
            max += (ping / 250.0) * 0.4;
        }

        if (distance > max) {
            plugin.violations().flag(attacker, "reach", 1.0,
                    String.format("dist=%.2f max=%.2f", distance, max));
            if (plugin.getConfig().getBoolean("checks.reach.cancel-hit", true)) {
                e.setCancelled(true);
            }
        }
    }

    /** Distancia desde el ojo hasta el punto más cercano de la hitbox. */
    static double distanceToHitbox(Location eye, BoundingBox box) {
        double cx = clamp(eye.getX(), box.getMinX(), box.getMaxX());
        double cy = clamp(eye.getY(), box.getMinY(), box.getMaxY());
        double cz = clamp(eye.getZ(), box.getMinZ(), box.getMaxZ());
        double dx = eye.getX() - cx;
        double dy = eye.getY() - cy;
        double dz = eye.getZ() - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
