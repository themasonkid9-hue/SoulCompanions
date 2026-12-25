package dev.soulcompanions;

import java.util.HashSet;
import java.util.Set;

public final class PlayerSoul {
    private SoulType type;
    private int soulKills;
    private boolean berserkUnlocked;
    private long berserkReadyAt;
    private String selectedMob;
    private final Set<String> unlockedMobs = new HashSet<>();
    private final Set<String> usedMobs = new HashSet<>();

    public SoulType type() { return type; }
    public void type(SoulType type) { this.type = type; }
    public int soulKills() { return soulKills; }
    public void soulKills(int value) { soulKills = Math.max(0, value); }
    public void addSoulKill() { soulKills++; }
    public boolean berserkUnlocked() { return berserkUnlocked; }
    public void berserkUnlocked(boolean value) { berserkUnlocked = value; }
    public long berserkReadyAt() { return berserkReadyAt; }
    public void berserkReadyAt(long value) { berserkReadyAt = value; }
    public String selectedMob() { return selectedMob; }
    public void selectedMob(String value) { selectedMob = value; }
    public Set<String> unlockedMobs() { return unlockedMobs; }
    public Set<String> usedMobs() { return usedMobs; }

    public void reset() {
        type = null;
        soulKills = 0;
        berserkUnlocked = false;
        berserkReadyAt = 0;
        selectedMob = null;
        unlockedMobs.clear();
        usedMobs.clear();
    }
}
