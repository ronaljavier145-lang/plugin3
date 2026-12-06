package com.vegacheat.boxpvp;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Datos temporales de cada jugador usados por los checks. */
public final class PlayerData {

    public final UUID uuid;
    public final long joinTime = System.currentTimeMillis();

    public boolean alerts = true;

    // Marcas de tiempo
    public long lastVelocity;
    public long lastTeleport;
    public long lastMove;
    public long lastBlockAction;

    // Autoclicker
    public final Deque<Long> clicks = new ArrayDeque<>();
    public final Deque<Long> intervals = new ArrayDeque<>();
    public long lastClick;

    // KillAura
    public long lastAttack;
    public UUID lastTarget;

    // Movimiento
    public double airAscent;
    public int airTicks;
    public int stall;
    public double speedBuffer;

    // Violaciones
    public final Map<String, Double> vl = new HashMap<>();
    public final Map<String, Long> lastAlert = new HashMap<>();

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    public void resetMovement() {
        airAscent = 0;
        airTicks = 0;
        stall = 0;
        speedBuffer = 0;
    }
}
