package com.vegacheat.boxpvp.checks;

import com.vegacheat.boxpvp.PlayerData;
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
import org.bukkit.util.Vector;

/** Detecta KillAura: golpear sin mirar al objetivo y golpear a varios objetivos a la vez. */
public final class KillAuraCheck implements Listener {

    private final VegaCheat plugin;

    public KillAuraCheck(VegaCheat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player attacker)) return;
        if (!(e.getEntity() instanceof LivingEntity target)) return;
        if (e.getCause() != DamageCause.ENTITY_ATTACK) return;
        if (!plugin.violations().enabled("killaura")) return;

        GameMode gm = attacker.getGameMode();
        if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) return;
        if (attacker.hasPermission("vegacheat.bypass")) return;

        PlayerData d = plugin.data(attacker);
        long now = System.currentTimeMillis();
        boolean cancel = false;

        // 1) Ángulo: ¿realmente miraba hacia el objetivo?
        Location eye = attacker.getEyeLocation();
        Vector toTarget = target.getBoundingBox().getCenter().subtract(eye.toVector());
        if (toTarget.length() > 1.5) {
            double angle = Math.toDegrees(eye.getDirection().angle(toTarget));
            double maxAngle = plugin.getConfig().getDouble("checks.killaura.max-angle", 60.0);
            if (angle > maxAngle) {
                plugin.violations().flag(attacker, "killaura", 1.0,
                        String.format("angle=%.0f max=%.0f", angle, maxAngle));
                cancel = true;
            }
        }

        // 2) Multi-aura: dos objetivos distintos casi en el mismo instante
        long window = plugin.getConfig().getLong("checks.killaura.multi-target-ms", 40);
        if (d.lastTarget != null && !d.lastTarget.equals(target.getUniqueId())
                && now - d.lastAttack < window) {
            plugin.violations().flag(attacker, "killaura", 2.0,
                    "multi-target " + (now - d.lastAttack) + "ms");
            cancel = true;
        }

        d.lastTarget = target.getUniqueId();
        d.lastAttack = now;

        if (cancel && plugin.getConfig().getBoolean("checks.killaura.cancel-hit", true)) {
            e.setCancelled(true);
        }
    }
}
