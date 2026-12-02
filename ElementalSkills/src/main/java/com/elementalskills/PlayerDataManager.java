package com.elementalskills;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

public class PlayerDataManager {
    private final ElementalSkills plugin;
    private final File file;
    private final YamlConfiguration yaml;
    private final Map<UUID, PlayerData> map = new HashMap<>();

    public PlayerDataManager(ElementalSkills plugin) {
        this.plugin = plugin;
        plugin.getDataFolder().mkdirs();
        this.file = new File(plugin.getDataFolder(), "players.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public PlayerData get(Player p) {
        return map.computeIfAbsent(p.getUniqueId(), this::load);
    }

    private PlayerData load(UUID id) {
        PlayerData d = new PlayerData();
        String s = yaml.getString(id + ".element");
        if (s != null) d.element = Element.from(s);
        d.xp = yaml.getInt(id + ".xp", 0);
        d.selected = Math.max(0, Math.min(2, yaml.getInt(id + ".selected", 0)));
        d.mana = maxMana(d);
        return d;
    }

    private void write(UUID id) {
        PlayerData d = map.get(id);
        if (d == null) return;
        yaml.set(id + ".element", d.element == null ? null : d.element.name());
        yaml.set(id + ".xp", d.xp);
        yaml.set(id + ".selected", d.selected);
    }

    private void flush() {
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save players.yml: " + e.getMessage());
        }
    }

    public void saveAll() {
        for (UUID id : new HashSet<>(map.keySet())) write(id);
        flush();
    }

    public void unload(UUID id) {
        write(id);
        map.remove(id);
        flush();
    }

    public int level(PlayerData d) {
        int per = Math.max(1, plugin.getConfig().getInt("progression.xp-per-level", 40));
        int max = plugin.getConfig().getInt("progression.max-level", 30);
        return Math.min(max, 1 + d.xp / per);
    }

    public double maxMana(PlayerData d) {
        double base = plugin.getConfig().getDouble("mana.base", 100);
        double per = plugin.getConfig().getDouble("mana.per-level", 3);
        return base + (level(d) - 1) * per;
    }
}
