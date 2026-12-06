package com.vegacheat.boxpvp.checks;

import com.vegacheat.boxpvp.PlayerData;
import com.vegacheat.boxpvp.VegaCheat;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;

/** Checks de movimiento: Fly (ascenso/flotar) y Speed. */
public final class MovementCheck implements Listener {

    private final VegaCheat plugin;

    public MovementCheck(VegaCheat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Location from = e.getFrom();
        Location to = e.getTo();
        if (to == null) return;
        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) return;

        Player p = e.getPlayer();
        PlayerData d = plugin.data(p);
        long now = System.currentTimeMillis();
        long dt = d.lastMove == 0 ? 50 : now - d.lastMove;
        d.lastMove = now;

        if (exempt(p, d, now)) {
            d.resetMovement();
            return;
        }

        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double dy = to.getY() - from.getY();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        if (plugin.violations().enabled("fly")) checkFly(p, d, to, dy);
        if (plugin.violations().enabled("speed")) checkSpeed(p, d, to, horizontal, dt);
    }

    // ---------------------------------------------------------------- FLY

    private void checkFly(Player p, PlayerData d, Location to, double dy) {
        if (nearGround(to) || inSpecialBlock(to)
                || amplifier(p, "levitation") >= 0 || amplifier(p, "slow_falling") >= 0) {
            d.airAscent = 0;
            d.airTicks = 0;
            d.stall = 0;
            return;
        }

        d.airTicks++;
        int jump = amplifier(p, "jump_boost");

        // Subir más de lo que permite un salto
        if (dy > 0) d.airAscent += dy;
        double maxAscent = plugin.getConfig().getDouble("checks.fly.max-ascent", 1.4);
        if (jump >= 0) maxAscent += 0.65 * (jump + 1);
        if (d.airAscent > maxAscent) {
            plugin.violations().flag(p, "fly", 1.0,
                    String.format("ascent=%.2f max=%.2f", d.airAscent, maxAscent));
            d.airAscent = 0;
        }

        // Flotar / caer demasiado lento mucho después de haber saltado
        if (jump < 0 && d.airTicks > 10 && dy > -0.1) {
            d.stall++;
            int limit = plugin.getConfig().getInt("checks.fly.stall-limit", 6);
            if (d.stall >= limit) {
                plugin.violations().flag(p, "fly", 1.0,
                        String.format("hover dy=%.3f ticks=%d", dy, d.airTicks));
                d.stall = 0;
            }
        } else if (d.stall > 0) {
            d.stall--;
        }
    }

    // -------------------------------------------------------------- SPEED

    private void checkSpeed(Player p, PlayerData d, Location to, double horizontal, long dt) {
        double max = plugin.getConfig().getDouble("checks.speed.max-speed", 0.70);

        int speed = amplifier(p, "speed");
        if (speed >= 0) max *= 1.0 + 0.2 * (speed + 1);
        max *= p.getWalkSpeed() / 0.2;

        Material below = to.clone().add(0, -0.5, 0).getBlock().getType();
        if (below.name().contains("ICE")) max *= 1.7;

        // Si llegan paquetes agrupados por lag, permitimos más distancia.
        int ticks = (int) Math.max(1, Math.min(5, Math.round(dt / 50.0)));
        double allowed = max * ticks;

        if (horizontal > allowed) {
            d.speedBuffer++;
        } else {
            d.speedBuffer = Math.max(0, d.speedBuffer - 0.25);
        }

        double buffer = plugin.getConfig().getDouble("checks.speed.buffer", 6);
        if (d.speedBuffer >= buffer) {
            plugin.violations().flag(p, "speed", 1.0,
                    String.format("%.2f b/t max=%.2f", horizontal / ticks, max));
            d.speedBuffer = 0;
        }
    }

    // ------------------------------------------------------------ HELPERS

    private boolean exempt(Player p, PlayerData d, long now) {
        if (p.hasPermission("vegacheat.bypass")) return true;
        GameMode gm = p.getGameMode();
        if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) return true;
        if (p.getAllowFlight() || p.isFlying() || p.isGliding() || p.isInsideVehicle()
                || p.isDead() || p.isRiptiding()) return true;

        long velEx = plugin.getConfig().getLong("checks.fly.exempt-after-velocity-ms", 1500);
        long tpEx = plugin.getConfig().getLong("checks.fly.exempt-after-teleport-ms", 1500);
        return now - d.lastVelocity < velEx || now - d.lastTeleport < tpEx;
    }

    /** ¿Hay un bloque sólido justo bajo los pies (con margen horizontal)? */
    private boolean nearGround(Location loc) {
        double[] offsets = {-0.35, 0, 0.35};
        for (double ox : offsets) {
            for (double oz : offsets) {
                Block b = loc.clone().add(ox, -0.1, oz).getBlock();
                if (!b.isPassable()) return true;
            }
        }
        return false;
    }

    private boolean inSpecialBlock(Location loc) {
        return special(loc.getBlock())
                || special(loc.clone().add(0, 1, 0).getBlock())
                || special(loc.clone().add(0, -0.2, 0).getBlock());
    }

    private boolean special(Block b) {
        Material m = b.getType();
        return b.isLiquid() || Tag.CLIMBABLE.isTagged(m) || m == Material.COBWEB
                || m == Material.SWEET_BERRY_BUSH || m == Material.BUBBLE_COLUMN
                || m == Material.POWDER_SNOW;
    }

    /** Nivel (0 = I) del efecto o -1 si no lo tiene. Se busca por nombre para ser compatible entre versiones. */
    private int amplifier(Player p, String key) {
        for (PotionEffect pe : p.getActivePotionEffects()) {
            if (pe.getType().getKey().getKey().equals(key)) return pe.getAmplifier();
        }
        return -1;
    }
}
