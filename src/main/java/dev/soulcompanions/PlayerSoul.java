package dev.soulcompanions;

import java.util.HashSet;
import java.util.Set;

public final class PlayerSoul {
    private SoulType type;
    private int soulKills;
    private boolean berserkUnlocked;
    private long berserkReadyAt;
    private long deadReadyAt;
    private long voidbornReadyAt;
    private String selectedMob;
    private int exorcistKills;
    private int voidbornKills;
    private int demonBloodlustStacks;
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
    public long deadReadyAt() { return deadReadyAt; }
    public void deadReadyAt(long value) { deadReadyAt = value; }
    public long voidbornReadyAt() { return voidbornReadyAt; }
    public void voidbornReadyAt(long value) { voidbornReadyAt = value; }
    public int exorcistKills() { return exorcistKills; }
    public void exorcistKills(int value) { exorcistKills = Math.max(0, value); }
    public void addExorcistKill() { exorcistKills++; }
    public int voidbornKills() { return voidbornKills; }
    public void voidbornKills(int value) { voidbornKills = Math.max(0, value); }
    public void addVoidbornKill() { voidbornKills++; }
    public int demonBloodlustStacks() { return demonBloodlustStacks; }
    public void demonBloodlustStacks(int value) { demonBloodlustStacks = Math.max(0, value); }
    public void addDemonBloodlustStack(int maximum) {
        demonBloodlustStacks = Math.min(Math.max(0, maximum), demonBloodlustStacks + 1);
    }
    public String selectedMob() { return selectedMob; }
    public void selectedMob(String value) { selectedMob = value; }
    public Set<String> unlockedMobs() { return unlockedMobs; }
    public Set<String> usedMobs() { return usedMobs; }

    public void reset() {
        type = null;
        soulKills = 0;
        berserkUnlocked = false;
        berserkReadyAt = 0;
        deadReadyAt = 0;
        voidbornReadyAt = 0;
        selectedMob = null;
        exorcistKills = 0;
        voidbornKills = 0;
        demonBloodlustStacks = 0;
        unlockedMobs.clear();
        usedMobs.clear();
    }
}
