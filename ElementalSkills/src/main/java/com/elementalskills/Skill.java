package com.elementalskills;

import java.util.ArrayList;
import java.util.List;

public enum Skill {
    // FIRE
    FIREBALL(Element.FIRE, "Fireball", 15, 3, 1, "Hurl an exploding ball of fire."),
    FLAME_NOVA(Element.FIRE, "Flame Nova", 25, 8, 5, "A burst of flames burns everything around you."),
    METEOR(Element.FIRE, "Meteor Strike", 45, 20, 10, "Call down a meteor on your target."),
    // WATER
    WATER_JET(Element.WATER, "Water Jet", 12, 2, 1, "Shoot a high pressure jet of water."),
    HEALING_RAIN(Element.WATER, "Healing Rain", 25, 12, 5, "A healing rain restores allies nearby."),
    TIDAL_WAVE(Element.WATER, "Tidal Wave", 40, 15, 10, "Send a huge wave crashing forward."),
    // EARTH
    STONE_SPIKE(Element.EARTH, "Stone Spike", 14, 3, 1, "Spikes burst from the ground in a line."),
    EARTH_SHIELD(Element.EARTH, "Earth Shield", 25, 15, 5, "Wrap yourself in a protective stone shell."),
    QUAKE(Element.EARTH, "Quake", 40, 16, 10, "Shake the ground, hurting and slowing enemies."),
    // THUNDER
    LIGHTNING_STRIKE(Element.THUNDER, "Lightning Strike", 15, 3, 1, "Call lightning down on your target."),
    CHAIN_LIGHTNING(Element.THUNDER, "Chain Lightning", 28, 9, 5, "Lightning jumps between up to 5 enemies."),
    THUNDER_DASH(Element.THUNDER, "Thunder Dash", 40, 12, 10, "Dash forward in a flash, shocking enemies."),
    // WIND
    GUST(Element.WIND, "Gust", 12, 3, 1, "A blast of wind knocks enemies back."),
    LEAP(Element.WIND, "Wind Leap", 20, 8, 5, "Launch into the air and glide down softly."),
    CYCLONE(Element.WIND, "Cyclone", 40, 18, 10, "A cyclone pulls in and lifts enemies.");

    private final Element element;
    private final String displayName;
    private final int mana;
    private final int cooldown;
    private final int requiredLevel;
    private final String description;

    Skill(Element element, String displayName, int mana, int cooldown, int requiredLevel, String description) {
        this.element = element;
        this.displayName = displayName;
        this.mana = mana;
        this.cooldown = cooldown;
        this.requiredLevel = requiredLevel;
        this.description = description;
    }

    public Element getElement() { return element; }
    public String getDisplayName() { return displayName; }
    public int getMana() { return mana; }
    public int getCooldown() { return cooldown; }
    public int getRequiredLevel() { return requiredLevel; }
    public String getDescription() { return description; }

    public static List<Skill> forElement(Element element) {
        List<Skill> list = new ArrayList<>();
        for (Skill s : values()) {
            if (s.element == element) list.add(s);
        }
        return list;
    }
}
