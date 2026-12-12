package com.abhiydv.arkmc.dragon;

import java.util.Arrays;
import java.util.Locale;

public enum DragonSpecies {
    FIRE("fire", "Fire Dragon"),
    ICE("ice", "Ice Dragon"),
    SHADOW("shadow", "Shadow Dragon"),
    POISON("poison", "Poison Dragon"),
    LIGHTNING("lightning", "Lightning Dragon"),
    EARTH("earth", "Earth Dragon"),
    LIGHT("light", "Light Dragon"),
    ANCIENT("ancient", "Ancient Dragon");

    private final String id;
    private final String displayName;

    DragonSpecies(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }

    public static DragonSpecies fromId(String id) {
        if (id == null) throw new IllegalArgumentException("Species id cannot be null");
        return Arrays.stream(values())
                .filter(species -> species.id.equals(id.toLowerCase(Locale.ROOT)))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown dragon species: " + id));
    }
}
