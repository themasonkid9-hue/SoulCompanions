package dev.soulcompanions;

import java.util.HashSet;
import java.util.Set;
import org.bukkit.entity.EntityType;

public final class PlayerSoulData {
    private CompanionType type;
    private int soulKills;
    private boolean berserkUnlocked;
    private final Set<EntityType> unlockedMobs = new HashSet<>();
    private EntityType selectedMob;

    public CompanionType type() {
        return type;
    }

    public void setType(CompanionType type) {
        this.type = type;
    }

    public boolean hasSoul() {
        return type != null;
    }

    public int soulKills() {
        return soulKills;
    }

    public void addSoulKill() {
        soulKills++;
    }

    public void setSoulKills(int soulKills) {
        this.soulKills = Math.max(0, soulKills);
    }

    public boolean berserkUnlocked() {
        return berserkUnlocked;
    }

    public void setBerserkUnlocked(boolean berserkUnlocked) {
        this.berserkUnlocked = berserkUnlocked;
    }

    public Set<EntityType> unlockedMobs() {
        return unlockedMobs;
    }

    public EntityType selectedMob() {
        return selectedMob;
    }

    public void setSelectedMob(EntityType selectedMob) {
        this.selectedMob = selectedMob;
    }
}
