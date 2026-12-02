package com.elementalskills;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;

@SuppressWarnings("deprecation")
public class ElementalSkills extends JavaPlugin {

    public static final String PREFIX = "§8[§6Elements§8] §r";

    private PlayerDataManager data;
    private SkillCaster caster;
    private NamespacedKey wandKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        wandKey = new NamespacedKey(this, "skill_wand");
        data = new PlayerDataManager(this);
        caster = new SkillCaster(this);

        getServer().getPluginManager().registerEvents(new SkillListener(this), this);
        ElementCommand cmd = new ElementCommand(this);
        getCommand("element").setExecutor(cmd);
        getCommand("element").setTabCompleter(cmd);

        // Mana regeneration + action bar, every second
        new BukkitRunnable() {
            public void run() {
                double regen = getConfig().getDouble("mana.regen-per-second", 3);
                for (Player p : Bukkit.getOnlinePlayers()) {
                    PlayerData d = data.get(p);
                    if (d.element == null || d.rolling) continue;
                    double max = data.maxMana(d);
                    d.mana = Math.min(max, d.mana + regen);
                    showBar(p, d);
                }
            }
        }.runTaskTimer(this, 20L, 20L);

        // Autosave every 5 minutes
        new BukkitRunnable() {
            public void run() {
                data.saveAll();
            }
        }.runTaskTimer(this, 6000L, 6000L);

        getLogger().info("ElementalSkills enabled.");
    }

    @Override
    public void onDisable() {
        if (data != null) data.saveAll();
    }

    public PlayerDataManager getData() { return data; }

    public void showBar(Player p, PlayerData d) {
        if (d.element == null) return;
        List<Skill> skills = Skill.forElement(d.element);
        Skill s = skills.get(Math.max(0, Math.min(skills.size() - 1, d.selected)));
        int lvl = data.level(d);
        String text = d.element.colored() + " Lv." + lvl + " §8| §bMana §f" + (int) d.mana + "/"
                + (int) data.maxMana(d) + " §8| §aSkill: §f" + s.getDisplayName();
        p.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(text));
    }

    // ------------------------------------------------------------------ wand

    public ItemStack createWand(Element e) {
        Material m = Material.matchMaterial(getConfig().getString("wand-material", "BLAZE_ROD"));
        if (m == null) m = Material.BLAZE_ROD;
        ItemStack item = new ItemStack(m);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName((e != null ? e.getColor() : "§f") + "§lElemental Wand");
        meta.setLore(List.of(
                "§7Right-click §f- cast skill",
                "§7Left-click §f- switch skill"));
        meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }

    public void giveWand(Player p) {
        PlayerData d = data.get(p);
        p.getInventory().addItem(createWand(d.element));
    }

    // ---------------------------------------------------------------- roll

    public Element randomElement() {
        Element[] all = Element.values();
        double total = 0;
        double[] w = new double[all.length];
        for (int i = 0; i < all.length; i++) {
            w[i] = Math.max(0, getConfig().getDouble("join-roll.weights." + all[i].name().toLowerCase(), 1));
            total += w[i];
        }
        if (total <= 0) return all[(int) (Math.random() * all.length)];
        double r = Math.random() * total;
        for (int i = 0; i < all.length; i++) {
            r -= w[i];
            if (r < 0) return all[i];
        }
        return all[all.length - 1];
    }

    /** Gives the player an element (random if forced is null) and plays the spinning animation. */
    public void startRoll(Player p, Element forced) {
        PlayerData d = data.get(p);
        if (d.rolling) return;
        Element result = forced != null ? forced : randomElement();
        d.element = result;
        d.selected = 0;
        d.xp = 0;
        d.cooldowns.clear();
        d.mana = data.maxMana(d);
        data.saveAll();
        RollAnimation.start(this, p, result);
    }

    // ------------------------------------------------------------- casting

    public void tryCast(Player p) {
        if (!p.hasPermission("elementalskills.use")) return;
        if (getConfig().getStringList("disabled-worlds").contains(p.getWorld().getName())) {
            p.sendMessage(PREFIX + "§cSkills are disabled in this world.");
            return;
        }
        PlayerData d = data.get(p);
        if (d.rolling) return;
        if (d.element == null) {
            p.sendMessage(PREFIX + "§cYou have no element yet.");
            return;
        }
        List<Skill> skills = Skill.forElement(d.element);
        Skill s = skills.get(Math.max(0, Math.min(skills.size() - 1, d.selected)));
        int lvl = data.level(d);
        if (lvl < s.getRequiredLevel()) {
            p.sendMessage(PREFIX + "§c" + s.getDisplayName() + " unlocks at level " + s.getRequiredLevel() + ".");
            return;
        }
        long now = System.currentTimeMillis();
        Long until = d.cooldowns.get(s);
        if (until != null && until > now) {
            double left = (until - now) / 1000.0;
            p.sendMessage(PREFIX + "§c" + s.getDisplayName() + " is on cooldown: §f" + String.format("%.1f", left) + "s");
            return;
        }
        if (d.mana < s.getMana()) {
            p.sendMessage(PREFIX + "§cNot enough mana! §7(need " + s.getMana() + ", have " + (int) d.mana + ")");
            return;
        }

        double power = 1.0 + (lvl - 1) * getConfig().getDouble("progression.damage-bonus-per-level", 0.03);
        boolean ok = caster.cast(p, s, power);
        if (!ok) return;

        d.mana -= s.getMana();
        d.cooldowns.put(s, now + s.getCooldown() * 1000L);

        int before = lvl;
        d.xp += getConfig().getInt("progression.xp-per-cast", 5);
        int after = data.level(d);
        if (after > before) {
            p.sendMessage(PREFIX + d.element.colored() + " §aleveled up to §f" + after + "§a!");
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            for (Skill u : skills) {
                if (u.getRequiredLevel() > before && u.getRequiredLevel() <= after) {
                    p.sendMessage(PREFIX + "§6New skill unlocked: §f" + u.getDisplayName());
                }
            }
        }
        showBar(p, d);
    }

    public void cycleSkill(Player p) {
        PlayerData d = data.get(p);
        if (d.element == null) return;
        List<Skill> skills = Skill.forElement(d.element);
        int lvl = data.level(d);
        for (int i = 1; i <= skills.size(); i++) {
            int idx = (d.selected + i) % skills.size();
            if (skills.get(idx).getRequiredLevel() <= lvl) {
                d.selected = idx;
                break;
            }
        }
        Skill s = skills.get(d.selected);
        p.sendMessage(PREFIX + "§7Selected: " + d.element.getColor() + s.getDisplayName()
                + " §8(§b" + s.getMana() + " mana§8, §7" + s.getCooldown() + "s cd§8)");
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.5f);
        showBar(p, d);
    }
}
