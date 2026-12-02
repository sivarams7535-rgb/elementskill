package com.elementalskills;

public enum Element {
    FIRE("Fire", "§c"),
    WATER("Water", "§9"),
    EARTH("Earth", "§6"),
    THUNDER("Thunder", "§e"),
    WIND("Wind", "§b");

    private final String displayName;
    private final String color;

    Element(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() { return displayName; }
    public String getColor() { return color; }
    public String colored() { return color + displayName; }

    public static Element from(String s) {
        if (s == null) return null;
        for (Element e : values()) {
            if (e.name().equalsIgnoreCase(s)) return e;
        }
        return null;
    }
}
