package com.vegacheat.boxpvp;

import com.vegacheat.boxpvp.checks.AutoClickerCheck;
import com.vegacheat.boxpvp.checks.KillAuraCheck;
import com.vegacheat.boxpvp.checks.MovementCheck;
import com.vegacheat.boxpvp.checks.ReachCheck;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VegaCheat extends JavaPlugin {

    private final Map<UUID, PlayerData> data = new ConcurrentHashMap<>();
    private ViolationManager violations;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        violations = new ViolationManager(this);

        getServer().getPluginManager().registerEvents(new DataListener(this), this);
        getServer().getPluginManager().registerEvents(new ReachCheck(this), this);
        getServer().getPluginManager().registerEvents(new AutoClickerCheck(this), this);
        getServer().getPluginManager().registerEvents(new KillAuraCheck(this), this);
        getServer().getPluginManager().registerEvents(new MovementCheck(this), this);

        VegaCommand command = new VegaCommand(this);
        getCommand("vegacheat").setExecutor(command);
        getCommand("vegacheat").setTabCompleter(command);

        startDecayTask();
        getLogger().info("VegaCheat BoxPvP activado.");
    }

    @Override
    public void onDisable() {
        data.clear();
    }

    private int decayTask = -1;

    public void startDecayTask() {
        if (decayTask != -1) getServer().getScheduler().cancelTask(decayTask);
        long ticks = Math.max(1, getConfig().getLong("decay.interval-seconds", 30)) * 20L;
        decayTask = getServer().getScheduler()
                .runTaskTimer(this, () -> violations.decay(), ticks, ticks).getTaskId();
    }

    public PlayerData data(Player player) {
        return data.computeIfAbsent(player.getUniqueId(), PlayerData::new);
    }

    public void removeData(Player player) {
        data.remove(player.getUniqueId());
    }

    public Collection<PlayerData> allData() {
        return data.values();
    }

    public ViolationManager violations() {
        return violations;
    }
}
