package com.abhiydv.arkmc.dragon;

import java.util.Objects;

public record DragonDefinition(DragonSpecies species, String displayName) {
    public DragonDefinition {
        Objects.requireNonNull(species, "species");
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("displayName cannot be blank");
        }
    }
}
