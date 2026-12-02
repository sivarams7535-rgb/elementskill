package com.elementalskills;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class ElementCommand implements CommandExecutor, TabCompleter {

    private final ElementalSkills plugin;

    public ElementCommand(ElementalSkills plugin) {
        this.plugin = plugin;
    }

    private void msg(CommandSender s, String m) {
        s.sendMessage(ElementalSkills.PREFIX + m);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase();

        if (sub.equals("admin")) {
            admin(sender, args);
            return true;
        }

        if (!(sender instanceof Player p)) {
            msg(sender, "§cOnly players can use this.");
            return true;
        }
        PlayerData d = plugin.getData().get(p);

        switch (sub) {
            case "choose" -> {
                if (!plugin.getConfig().getBoolean("allow-self-choose", false)
                        && !p.hasPermission("elementalskills.admin")) {
                    msg(p, "§cElements are given to you randomly or by an admin.");
                    return true;
                }
                if (args.length < 2) {
                    msg(p, "§cUsage: /element choose <fire|water|earth|thunder|wind>");
                    return true;
                }
                Element el = Element.from(args[1]);
                if (el == null) {
                    msg(p, "§cUnknown element. Choose: fire, water, earth, thunder, wind.");
                    return true;
                }
                if (d.element != null && !plugin.getConfig().getBoolean("allow-element-change", true)
                        && !p.hasPermission("elementalskills.admin")) {
                    msg(p, "§cYou already chose an element and cannot change it.");
                    return true;
                }
                if (d.element != null && d.element != el) {
                    d.xp = 0;
                    d.cooldowns.clear();
                }
                d.element = el;
                d.selected = 0;
                d.mana = plugin.getData().maxMana(d);
                msg(p, "§aYou are now a master of " + el.colored() + "§a!");
                boolean has = false;
                for (var it : p.getInventory().getContents()) {
                    if (plugin.isWand(it)) { has = true; break; }
                }
                if (!has) plugin.giveWand(p);
                plugin.showBar(p, d);
            }
            case "info" -> {
                if (d.element == null) {
                    msg(p, "§7You have no element. Use §f/element choose <element>");
                    return true;
                }
                int lvl = plugin.getData().level(d);
                int per = plugin.getConfig().getInt("progression.xp-per-level", 40);
                msg(p, "§7Element: " + d.element.colored() + " §7| Level §f" + lvl
                        + " §7| XP §f" + d.xp + " §7(" + (d.xp % per) + "/" + per + " to next)");
                msg(p, "§7Mana: §b" + (int) d.mana + "/" + (int) plugin.getData().maxMana(d));
            }
            case "skills" -> {
                if (d.element == null) {
                    msg(p, "§7Choose an element first.");
                    return true;
                }
                int lvl = plugin.getData().level(d);
                msg(p, d.element.colored() + " §7skills:");
                int i = 1;
                for (Skill s : Skill.forElement(d.element)) {
                    boolean unlocked = lvl >= s.getRequiredLevel();
                    p.sendMessage((unlocked ? "§a" : "§8") + " " + i + ". " + s.getDisplayName()
                            + " §7- " + s.getDescription()
                            + " §8(" + s.getMana() + " mana, " + s.getCooldown() + "s"
                            + (unlocked ? "" : ", unlocks Lv." + s.getRequiredLevel()) + ")");
                    i++;
                }
            }
            case "select" -> {
                if (d.element == null) {
                    msg(p, "§7Choose an element first.");
                    return true;
                }
                if (args.length < 2) {
                    msg(p, "§cUsage: /element select <1-3>");
                    return true;
                }
                int n;
                try {
                    n = Integer.parseInt(args[1]);
                } catch (NumberFormatException ex) {
                    msg(p, "§cThat is not a number.");
                    return true;
                }
                List<Skill> skills = Skill.forElement(d.element);
                if (n < 1 || n > skills.size()) {
                    msg(p, "§cChoose a number from 1 to " + skills.size() + ".");
                    return true;
                }
                Skill s = skills.get(n - 1);
                if (plugin.getData().level(d) < s.getRequiredLevel()) {
                    msg(p, "§c" + s.getDisplayName() + " unlocks at level " + s.getRequiredLevel() + ".");
                    return true;
                }
                d.selected = n - 1;
                msg(p, "§7Selected: " + d.element.getColor() + s.getDisplayName());
                plugin.showBar(p, d);
            }
            case "wand" -> {
                if (d.element == null) {
                    msg(p, "§7Choose an element first.");
                    return true;
                }
                plugin.giveWand(p);
                msg(p, "§aHere is your Elemental Wand.");
            }
            default -> help(sender);
        }
        return true;
    }

    private void admin(CommandSender s, String[] args) {
        if (!s.hasPermission("elementalskills.admin")) {
            msg(s, "§cYou do not have permission.");
            return;
        }
        if (args.length < 2) {
            msg(s, "§7/element admin <give|roll|set|reset|xp|mana|wand|reload> ...");
            return;
        }
        String a = args[1].toLowerCase();
        if (a.equals("reload")) {
            plugin.reloadConfig();
            msg(s, "§aConfig reloaded.");
            return;
        }
        if (args.length < 3) {
            msg(s, "§cUsage: /element admin " + a + " <player> ...");
            return;
        }
        Player t = Bukkit.getPlayerExact(args[2]);
        if (t == null) {
            msg(s, "§cPlayer not found.");
            return;
        }
        PlayerData d = plugin.getData().get(t);
        d.rolling = d.rolling && !a.equals("reset");
        switch (a) {
            case "set" -> {
                Element el = args.length > 3 ? Element.from(args[3]) : null;
                if (el == null) {
                    msg(s, "§cUsage: /element admin set <player> <element>");
                    return;
                }
                d.element = el;
                d.selected = 0;
                msg(s, "§aSet " + t.getName() + "'s element to " + el.colored());
                msg(t, "§7Your element is now " + el.colored());
            }
            case "give" -> {
                String x = args.length > 3 ? args[3] : null;
                Element el = (x == null || x.equalsIgnoreCase("random")) ? null : Element.from(x);
                if (x != null && !x.equalsIgnoreCase("random") && el == null) {
                    msg(s, "§cUsage: /element admin give <player> <element|random>");
                    return;
                }
                plugin.startRoll(t, el);
                msg(s, "§aRolling an element for " + t.getName() + (el == null ? " (random)" : " (" + el.colored() + "§a)") + "...");
            }
            case "roll" -> {
                plugin.startRoll(t, null);
                msg(s, "§aRolling a random element for " + t.getName() + "...");
            }
            case "wand" -> {
                plugin.giveWand(t);
                msg(s, "§aGave a wand to " + t.getName() + ".");
            }
            case "reset" -> {
                d.element = null;
                d.xp = 0;
                d.selected = 0;
                d.cooldowns.clear();
                msg(s, "§aReset " + t.getName() + ".");
            }
            case "xp" -> {
                try {
                    d.xp += Integer.parseInt(args[3]);
                    msg(s, "§aGave XP. " + t.getName() + " is now level " + plugin.getData().level(d));
                } catch (Exception ex) {
                    msg(s, "§cUsage: /element admin xp <player> <amount>");
                }
            }
            case "mana" -> {
                d.mana = plugin.getData().maxMana(d);
                msg(s, "§aRefilled mana for " + t.getName() + ".");
            }
            default -> msg(s, "§cUnknown admin command.");
        }
    }

    private void help(CommandSender s) {
        s.sendMessage("§8§m------§r §6ElementalSkills §8§m------");
        s.sendMessage("§e/element choose <element> §7- pick Fire, Water, Earth, Thunder or Wind");
        s.sendMessage("§e/element info §7- level, XP and mana");
        s.sendMessage("§e/element skills §7- list your skills");
        s.sendMessage("§e/element select <1-3> §7- choose a skill");
        s.sendMessage("§e/element wand §7- get a new wand");
        s.sendMessage("§7Hold the wand: §fRight-click §7casts, §fLeft-click §7switches skill.");
        if (s.hasPermission("elementalskills.admin")) {
            s.sendMessage("§c/element admin give <player> <element|random> §7- give with spin animation");
            s.sendMessage("§c/element admin roll <player> §7- re-roll a random element");
            s.sendMessage("§c/element admin set|reset|xp|mana|wand <player> ... §7/ reload");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String x : List.of("help", "choose", "info", "skills", "select", "wand")) out.add(x);
            if (sender.hasPermission("elementalskills.admin")) out.add("admin");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("choose")) {
            for (Element e : Element.values()) out.add(e.name().toLowerCase());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("select")) {
            out.addAll(List.of("1", "2", "3"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            out.addAll(List.of("give", "roll", "set", "reset", "xp", "mana", "wand", "reload"));
        } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (args.length == 4 && args[0].equalsIgnoreCase("admin")
                && (args[1].equalsIgnoreCase("set") || args[1].equalsIgnoreCase("give"))) {
            for (Element e : Element.values()) out.add(e.name().toLowerCase());
            if (args[1].equalsIgnoreCase("give")) out.add("random");
        }
        String last = args[args.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
