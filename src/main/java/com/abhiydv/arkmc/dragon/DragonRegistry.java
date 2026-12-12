package com.abhiydv.arkmc.dragon;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public final class DragonRegistry {
    private final Map<DragonSpecies, DragonDefinition> definitions;

    private DragonRegistry(Map<DragonSpecies, DragonDefinition> definitions) {
        this.definitions = Collections.unmodifiableMap(new EnumMap<>(definitions));
    }

    public static DragonRegistry fromConfig(FileConfiguration config) {
        Map<DragonSpecies, DragonDefinition> definitions = new EnumMap<>(DragonSpecies.class);
        for (DragonSpecies species : DragonSpecies.values()) {
            String path = "species." + species.id() + ".display-name";
            String displayName = config.getString(path, species.displayName());
            definitions.put(species, new DragonDefinition(species, displayName));
        }
        return new DragonRegistry(definitions);
    }

    public Optional<DragonDefinition> find(DragonSpecies species) {
        return Optional.ofNullable(definitions.get(species));
    }

    public Optional<DragonDefinition> find(String speciesId) {
        try {
            return find(DragonSpecies.fromId(speciesId));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public Collection<DragonDefinition> all() {
        return definitions.values();
    }

    public int size() {
        return definitions.size();
    }
}
