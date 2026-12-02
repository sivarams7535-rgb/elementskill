package com.elementalskills;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;

/** Slot-machine style title animation that ends on the chosen element. */
@SuppressWarnings("deprecation")
public class RollAnimation {

    public static void start(ElementalSkills plugin, Player p, Element result) {
        PlayerData d = plugin.getData().get(p);
        d.rolling = true;
        Element[] all = Element.values();
        int n = all.length;
        int resultIdx = result.ordinal();
        int frames = 26;

        new BukkitRunnable() {
            int frame = 0;
            int tick = 0;
            int nextAt = 0;

            public void run() {
                if (!p.isOnline()) {
                    d.rolling = false;
                    cancel();
                    return;
                }
                if (tick < nextAt) {
                    tick++;
                    return;
                }
                int idx = Math.floorMod(resultIdx - (frames - 1 - frame), n);
                Element cur = all[idx];
                Element prev = all[Math.floorMod(idx - 1, n)];
                Element next = all[Math.floorMod(idx + 1, n)];

                if (frame < frames - 1) {
                    String title = "\u00a78" + prev.getDisplayName() + "  \u00a77\u25b8 " + cur.getColor() + "\u00a7l"
                            + cur.getDisplayName() + " \u00a77\u25c2  \u00a78" + next.getDisplayName();
                    p.sendTitle(title, "\u00a77Rolling your element...", 0, 20, 0);
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 0.8f + frame * 0.04f);
                    nextAt = tick + 1 + (frame * frame) / 60;
                    frame++;
                    tick++;
                    return;
                }

                // final reveal
                p.sendTitle(cur.getColor() + "\u00a7l" + cur.getDisplayName(),
                        "\u00a77The element has chosen you!", 5, 70, 20);
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
                p.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f, 1f);
                p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 80, 0.6, 1, 0.6, 0.4);

                d.rolling = false;
                boolean hasWand = false;
                for (var it : p.getInventory().getContents()) {
                    if (plugin.isWand(it)) { hasWand = true; break; }
                }
                if (!hasWand) plugin.giveWand(p);

                p.sendMessage(ElementalSkills.PREFIX + "\u00a7aYou received the element " + cur.colored() + "\u00a7a!");
                List<Skill> skills = Skill.forElement(cur);
                p.sendMessage(ElementalSkills.PREFIX + "\u00a77First skill: \u00a7f" + skills.get(0).getDisplayName()
                        + "\u00a77. Use your wand: right-click casts, left-click switches skill. \u00a78(/element help)");
                plugin.showBar(p, d);
                cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
