package com.elementalskills;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

public class SkillListener implements Listener {

    private final ElementalSkills plugin;

    public SkillListener(ElementalSkills plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerData d = plugin.getData().get(p);
        d.mana = plugin.getData().maxMana(d);
        if (d.element == null) {
            if (plugin.getConfig().getBoolean("join-roll.enabled", true)) {
                long delay = plugin.getConfig().getLong("join-roll.delay-ticks", 60L);
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (p.isOnline() && plugin.getData().get(p).element == null) {
                        plugin.startRoll(p, null);
                    }
                }, delay);
            } else if (plugin.getConfig().getBoolean("allow-self-choose", false)) {
                p.sendMessage(ElementalSkills.PREFIX + "§7Welcome! Choose your element with §f/element choose <fire|water|earth|thunder|wind>");
            } else {
                p.sendMessage(ElementalSkills.PREFIX + "§7You have no element yet. Ask an admin to give you one.");
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.getData().unload(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() == Action.PHYSICAL) return;
        Player p = e.getPlayer();
        if (!plugin.isWand(p.getInventory().getItemInMainHand())) return;

        e.setCancelled(true);
        Action a = e.getAction();
        if (a == Action.RIGHT_CLICK_AIR || a == Action.RIGHT_CLICK_BLOCK) {
            plugin.tryCast(p);
        } else if (a == Action.LEFT_CLICK_AIR || a == Action.LEFT_CLICK_BLOCK) {
            plugin.cycleSkill(p);
        }
    }
}
