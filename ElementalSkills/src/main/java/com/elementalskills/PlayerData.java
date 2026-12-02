package com.elementalskills;

import java.util.EnumMap;
import java.util.Map;

public class PlayerData {
    public Element element;
    public int xp;
    public int selected;
    public double mana;
    public boolean rolling; // true while the join animation is playing (not saved)
    public final Map<Skill, Long> cooldowns = new EnumMap<>(Skill.class);
}
