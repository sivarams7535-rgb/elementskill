package com.elementalskills;

import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Contains the actual effect of every skill. */
@SuppressWarnings("deprecation")
public class SkillCaster {

    private final ElementalSkills plugin;

    public SkillCaster(ElementalSkills plugin) {
        this.plugin = plugin;
    }

    /** @return false if the skill could not be used (e.g. no target) so mana can be refunded. */
    public boolean cast(Player p, Skill skill, double power) {
        switch (skill) {
            case FIREBALL -> fireball(p, power);
            case FLAME_NOVA -> flameNova(p, power);
            case METEOR -> meteor(p, power);
            case WATER_JET -> waterJet(p, power);
            case HEALING_RAIN -> healingRain(p, power);
            case TIDAL_WAVE -> tidalWave(p, power);
            case STONE_SPIKE -> stoneSpike(p, power);
            case EARTH_SHIELD -> earthShield(p);
            case QUAKE -> quake(p, power);
            case LIGHTNING_STRIKE -> lightningStrike(p, power);
            case CHAIN_LIGHTNING -> { return chainLightning(p, power); }
            case THUNDER_DASH -> thunderDash(p, power);
            case GUST -> gust(p, power);
            case LEAP -> leap(p);
            case CYCLONE -> cyclone(p, power);
        }
        return true;
    }

    // ------------------------------------------------------------------ FIRE

    private void fireball(Player p, double power) {
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 1f);
        bolt(p, Particle.FLAME, 40, hit -> explodeFire(p, hit, 3.5, 7 * power));
    }

    private void explodeFire(Player p, Location loc, double radius, double damage) {
        World w = loc.getWorld();
        w.spawnParticle(Particle.EXPLOSION, loc, 3, 0.5, 0.5, 0.5, 0);
        w.spawnParticle(Particle.FLAME, loc, 80, radius / 2, radius / 2, radius / 2, 0.05);
        w.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1f);
        for (LivingEntity t : nearby(p, loc, radius)) {
            hurt(p, t, damage);
            t.setFireTicks(100);
        }
    }

    private void flameNova(Player p, double power) {
        Location c = p.getLocation().add(0, 1, 0);
        World w = c.getWorld();
        w.playSound(c, Sound.ENTITY_BLAZE_SHOOT, 1f, 0.6f);
        for (LivingEntity t : nearby(p, c, 6)) {
            hurt(p, t, 6 * power);
            t.setFireTicks(80);
            t.setVelocity(away(c, t.getLocation()).multiply(0.9).setY(0.35));
        }
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                ring(c.clone().add(0, -0.5, 0), t * 1.2, Particle.FLAME, 40);
                if (t >= 5) cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void meteor(Player p, double power) {
        Location target = groundBelow(targetLocation(p, 40));
        World w = target.getWorld();
        w.playSound(target, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                ring(target.clone().add(0, 0.2, 0), 5, Particle.FLAME, 30);
                double y = 30 - t * 2.0;
                Location m = target.clone().add(0, Math.max(0, y), 0);
                w.spawnParticle(Particle.FLAME, m, 40, 0.8, 0.8, 0.8, 0.05);
                w.spawnParticle(Particle.LARGE_SMOKE, m, 10, 0.6, 0.6, 0.6, 0.02);
                if (t >= 15) {
                    explodeFire(p, target, 6, 14 * power);
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    // ----------------------------------------------------------------- WATER

    private void waterJet(Player p, double power) {
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PLAYER_SPLASH, 1f, 1.2f);
        bolt(p, Particle.SPLASH, 25, hit -> {
            hit.getWorld().spawnParticle(Particle.SPLASH, hit, 60, 0.6, 0.6, 0.6, 0.1);
            for (LivingEntity t : nearby(p, hit, 2.5)) {
                hurt(p, t, 6 * power);
                t.setFireTicks(0);
                t.setVelocity(away(p.getLocation(), t.getLocation()).multiply(1.1).setY(0.4));
            }
        });
    }

    private void healingRain(Player p, double power) {
        Location c = p.getLocation();
        World w = c.getWorld();
        w.playSound(c, Sound.ENTITY_PLAYER_SPLASH, 1f, 0.7f);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                w.spawnParticle(Particle.SPLASH, c.clone().add(0, 3, 0), 80, 2.5, 0.3, 2.5, 0.1);
                if (t % 2 == 0) {
                    for (Player x : w.getPlayers()) {
                        if (x.getGameMode() == GameMode.SPECTATOR) continue;
                        if (x.getLocation().distanceSquared(c) > 36) continue;
                        double max = x.getMaxHealth();
                        x.setHealth(Math.min(max, x.getHealth() + 3 * power));
                        w.spawnParticle(Particle.HAPPY_VILLAGER, x.getLocation().add(0, 1, 0), 8, 0.4, 0.6, 0.4, 0);
                    }
                }
                if (t >= 10) cancel();
            }
        }.runTaskTimer(plugin, 0L, 10L);
    }

    private void tidalWave(Player p, double power) {
        Location origin = p.getLocation().add(0, 0.5, 0);
        Vector dir = flatDir(p);
        Vector side = new Vector(-dir.getZ(), 0, dir.getX());
        World w = origin.getWorld();
        Set<UUID> hit = new HashSet<>();
        w.playSound(origin, Sound.ENTITY_PLAYER_SPLASH, 1.5f, 0.5f);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                Location center = origin.clone().add(dir.clone().multiply(2 + t * 1.2));
                for (double x = -3; x <= 3; x += 0.5) {
                    Location pos = center.clone().add(side.clone().multiply(x));
                    w.spawnParticle(Particle.SPLASH, pos, 8, 0.2, 0.6, 0.2, 0.1);
                }
                for (LivingEntity e : nearby(p, center, 3.5)) {
                    e.setVelocity(dir.clone().multiply(1.4).setY(0.35));
                    if (hit.add(e.getUniqueId())) {
                        hurt(p, e, 5 * power);
                        e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1));
                    }
                }
                if (t >= 12) cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ----------------------------------------------------------------- EARTH

    private void stoneSpike(Player p, double power) {
        Location origin = p.getLocation();
        Vector dir = flatDir(p);
        World w = origin.getWorld();
        BlockData stone = Material.STONE.createBlockData();
        BlockData dripstone = Material.DRIPSTONE_BLOCK.createBlockData();
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                Location loc = origin.clone().add(dir.clone().multiply(t));
                w.spawnParticle(Particle.BLOCK, loc, 25, 0.3, 0.7, 0.3, 0.1, stone);
                w.spawnParticle(Particle.BLOCK, loc.clone().add(0, 0.5, 0), 15, 0.2, 0.6, 0.2, 0.1, dripstone);
                w.playSound(loc, Sound.BLOCK_STONE_BREAK, 1f, 0.8f);
                for (LivingEntity e : nearby(p, loc.clone().add(0, 1, 0), 1.7)) {
                    if (hit.add(e.getUniqueId())) {
                        hurt(p, e, 5 * power);
                        e.setVelocity(new Vector(0, 0.9, 0));
                    }
                }
                if (t >= 12) cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void earthShield(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 200, 0));
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_STONE_PLACE, 1f, 0.6f);
        BlockData dirt = Material.COARSE_DIRT.createBlockData();
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                Location c = p.getLocation().add(0, 1, 0);
                for (int i = 0; i < 12; i++) {
                    double a = 2 * Math.PI * i / 12 + t * 0.4;
                    c.getWorld().spawnParticle(Particle.BLOCK, c.getX() + Math.cos(a) * 1.1,
                            c.getY() + Math.sin(t * 0.3 + i) * 0.6, c.getZ() + Math.sin(a) * 1.1,
                            2, 0, 0, 0, 0, dirt);
                }
                if (t >= 20 || !p.isOnline()) cancel();
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private void quake(Player p, double power) {
        Location c = p.getLocation();
        World w = c.getWorld();
        BlockData dirt = Material.DIRT.createBlockData();
        Set<UUID> hit = new HashSet<>();
        w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.5f);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                double r = t * 2.5;
                for (int i = 0; i < 40; i++) {
                    double a = 2 * Math.PI * i / 40;
                    w.spawnParticle(Particle.BLOCK, c.getX() + Math.cos(a) * r, c.getY() + 0.2,
                            c.getZ() + Math.sin(a) * r, 4, 0.2, 0.2, 0.2, 0.1, dirt);
                }
                w.playSound(c, Sound.BLOCK_STONE_BREAK, 1f, 0.5f);
                for (LivingEntity e : nearby(p, c, r + 1)) {
                    if (hit.add(e.getUniqueId())) {
                        hurt(p, e, 6 * power);
                        e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 2));
                        e.setVelocity(new Vector(0, 0.55, 0));
                    }
                }
                if (t >= 3) cancel();
            }
        }.runTaskTimer(plugin, 0L, 6L);
    }

    // --------------------------------------------------------------- THUNDER

    private void lightningStrike(Player p, double power) {
        LivingEntity t = rayTarget(p, 40);
        Location loc = t != null ? t.getLocation() : groundBelow(targetLocation(p, 40));
        World w = loc.getWorld();
        w.strikeLightningEffect(loc);
        w.spawnParticle(Particle.ELECTRIC_SPARK, loc.clone().add(0, 1, 0), 80, 1, 1.5, 1, 0.3);
        for (LivingEntity e : nearby(p, loc, 3)) {
            hurt(p, e, 10 * power);
        }
    }

    private boolean chainLightning(Player p, double power) {
        LivingEntity cur = rayTarget(p, 25);
        if (cur == null) cur = closest(p, p.getLocation(), 12, null);
        if (cur == null) {
            p.sendMessage("§cNo target in range.");
            return false;
        }
        Set<UUID> visited = new HashSet<>();
        Location prev = p.getEyeLocation().add(0, -0.3, 0);
        for (int i = 0; i < 5 && cur != null; i++) {
            visited.add(cur.getUniqueId());
            Location cl = cur.getLocation().add(0, cur.getHeight() / 2, 0);
            line(prev, cl, Particle.ELECTRIC_SPARK);
            cl.getWorld().strikeLightningEffect(cur.getLocation());
            hurt(p, cur, 7 * power * (1 - 0.15 * i));
            prev = cl;
            cur = closest(p, cl, 7, visited);
        }
        return true;
    }

    private void thunderDash(Player p, double power) {
        Vector d = p.getLocation().getDirection().normalize();
        p.setVelocity(new Vector(d.getX() * 2.0, Math.max(0.2, d.getY() * 2.0), d.getZ() * 2.0));
        p.setFallDistance(0);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 2));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 1.6f);
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                Location l = p.getLocation().add(0, 1, 0);
                l.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, l, 30, 0.4, 0.6, 0.4, 0.2);
                p.setFallDistance(0);
                for (LivingEntity e : nearby(p, l, 2.2)) {
                    if (hit.add(e.getUniqueId())) hurt(p, e, 5 * power);
                }
                if (t >= 8 || !p.isOnline()) {
                    l.getWorld().strikeLightningEffect(p.getLocation());
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ------------------------------------------------------------------ WIND

    private void gust(Player p, double power) {
        Location c = p.getLocation().add(0, 1, 0);
        Vector dir = c.getDirection().normalize();
        World w = c.getWorld();
        w.playSound(c, Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.2f);
        for (int d = 1; d <= 8; d++) {
            Location l = c.clone().add(dir.clone().multiply(d));
            w.spawnParticle(Particle.CLOUD, l, 6 + d, d * 0.12, d * 0.12, d * 0.12, 0.05);
        }
        for (LivingEntity e : nearby(p, c, 9)) {
            Vector to = e.getLocation().add(0, 1, 0).toVector().subtract(c.toVector());
            if (to.lengthSquared() < 0.0001) continue;
            if (to.normalize().dot(dir) > 0.5) {
                hurt(p, e, 2 * power);
                e.setVelocity(dir.clone().multiply(2.0).setY(0.45));
            }
        }
    }

    private void leap(Player p) {
        Vector d = p.getLocation().getDirection().normalize();
        p.setVelocity(new Vector(d.getX() * 0.9, 1.1, d.getZ() * 0.9));
        p.setFallDistance(0);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.5f);
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 40, 0.5, 0.1, 0.5, 0.1);
    }

    private void cyclone(Player p, double power) {
        Location center = groundBelow(targetLocation(p, 15));
        World w = center.getWorld();
        w.playSound(center, Sound.ENTITY_ENDER_DRAGON_FLAP, 1.5f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                t++;
                for (double h = 0; h <= 5; h += 0.5) {
                    double a = t * 0.5 + h;
                    double r = 0.8 + h * 0.4;
                    w.spawnParticle(Particle.CLOUD, center.getX() + Math.cos(a) * r, center.getY() + h,
                            center.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
                Location mid = center.clone().add(0, 1.5, 0);
                for (LivingEntity e : nearby(p, mid, 5)) {
                    Vector pull = mid.toVector().subtract(e.getLocation().toVector()).multiply(0.15);
                    if (pull.length() > 0.8) pull.normalize().multiply(0.8);
                    pull.setY(pull.getY() + 0.25);
                    e.setVelocity(pull);
                    if (t % 10 == 0) hurt(p, e, 2 * power);
                }
                if (t >= 40) cancel();
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    // --------------------------------------------------------------- HELPERS

    private void bolt(Player p, Particle particle, double range, Consumer<Location> onHit) {
        Location start = p.getEyeLocation();
        Vector dir = start.getDirection().normalize();
        new BukkitRunnable() {
            final Location loc = start.clone().add(dir.clone().multiply(1));
            double travelled = 0;
            public void run() {
                for (int i = 0; i < 2; i++) {
                    loc.add(dir.clone().multiply(0.8));
                    travelled += 0.8;
                    loc.getWorld().spawnParticle(particle, loc, 6, 0.1, 0.1, 0.1, 0.01);
                    boolean hit = !loc.getBlock().isPassable() || travelled > range
                            || !nearby(p, loc, 1.2).isEmpty();
                    if (hit) {
                        onHit.accept(loc.clone());
                        cancel();
                        return;
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private List<LivingEntity> nearby(Player caster, Location loc, double r) {
        List<LivingEntity> out = new ArrayList<>();
        boolean players = plugin.getConfig().getBoolean("affect-players", true);
        for (Entity e : loc.getWorld().getNearbyEntities(loc, r, r, r)) {
            if (!(e instanceof LivingEntity le)) continue;
            if (e instanceof ArmorStand || e.equals(caster) || le.isDead()) continue;
            if (e instanceof Player pl) {
                if (!players || pl.getGameMode() == GameMode.SPECTATOR) continue;
            }
            Location mid = le.getLocation().add(0, le.getHeight() / 2, 0);
            if (mid.distanceSquared(loc) > (r + 0.5) * (r + 0.5)) continue;
            out.add(le);
        }
        return out;
    }

    private LivingEntity closest(Player p, Location from, double r, Set<UUID> exclude) {
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : nearby(p, from, r)) {
            if (exclude != null && exclude.contains(e.getUniqueId())) continue;
            double d = e.getLocation().distanceSquared(from);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    private void hurt(Player p, LivingEntity target, double dmg) {
        target.damage(dmg, p);
    }

    private LivingEntity rayTarget(Player p, double range) {
        Location eye = p.getEyeLocation();
        RayTraceResult r = p.getWorld().rayTraceEntities(eye, eye.getDirection(), range, 0.6,
                e -> e instanceof LivingEntity && !e.equals(p) && !(e instanceof ArmorStand));
        if (r != null && r.getHitEntity() instanceof LivingEntity le) return le;
        return null;
    }

    private Location targetLocation(Player p, double range) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        RayTraceResult r = p.getWorld().rayTraceBlocks(eye, dir, range, FluidCollisionMode.NEVER, true);
        if (r != null && r.getHitPosition() != null) {
            return r.getHitPosition().toLocation(p.getWorld());
        }
        return eye.clone().add(dir.clone().multiply(range));
    }

    private Location groundBelow(Location loc) {
        Location l = loc.clone();
        int min = l.getWorld().getMinHeight();
        int steps = 0;
        while (l.getY() > min && steps < 60 && l.getBlock().isPassable()) {
            l.subtract(0, 1, 0);
            steps++;
        }
        if (!l.getBlock().isPassable()) l.add(0, 1, 0);
        return l;
    }

    private Vector flatDir(Player p) {
        Vector d = p.getLocation().getDirection().setY(0);
        if (d.lengthSquared() < 0.0001) d = new Vector(0, 0, 1);
        return d.normalize();
    }

    private Vector away(Location from, Location to) {
        Vector v = to.toVector().subtract(from.toVector()).setY(0);
        if (v.lengthSquared() < 0.0001) return new Vector(0, 0, 0);
        return v.normalize();
    }

    private void ring(Location c, double r, Particle pt, int points) {
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            c.getWorld().spawnParticle(pt, c.getX() + Math.cos(a) * r, c.getY(), c.getZ() + Math.sin(a) * r,
                    1, 0, 0, 0, 0);
        }
    }

    private void line(Location a, Location b, Particle pt) {
        Vector v = b.toVector().subtract(a.toVector());
        double len = v.length();
        if (len < 0.1) return;
        v.normalize();
        for (double d = 0; d < len; d += 0.4) {
            Location l = a.clone().add(v.clone().multiply(d));
            a.getWorld().spawnParticle(pt, l, 1, 0, 0, 0, 0);
        }
    }
}
