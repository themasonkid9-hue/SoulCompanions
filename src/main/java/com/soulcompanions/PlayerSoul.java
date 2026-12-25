package com.soulcompanions;

import org.bukkit.entity.EntityType;

import java.util.LinkedHashSet;
import java.util.Set;

public final class PlayerSoul {
    private CompanionType type;
    private boolean hasSoul;
    private final Set<EntityType> unlockedMobs = new LinkedHashSet<>();
    private String stolenFrom;

    public PlayerSoul(CompanionType type, boolean hasSoul) {
        this.type = type;
        this.hasSoul = hasSoul;
    }

    public CompanionType type() {
        return type;
    }

    public void setType(CompanionType type) {
        this.type = type;
    }

    public boolean hasSoul() {
        return hasSoul;
    }

    public void setHasSoul(boolean hasSoul) {
        this.hasSoul = hasSoul;
    }

    public Set<EntityType> unlockedMobs() {
        return unlockedMobs;
    }

    public String stolenFrom() {
        return stolenFrom;
    }

    public void setStolenFrom(String stolenFrom) {
        this.stolenFrom = stolenFrom;
    }
}
