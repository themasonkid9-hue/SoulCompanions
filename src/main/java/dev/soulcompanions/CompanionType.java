package dev.soulcompanions;

import java.util.Locale;

public enum CompanionType {
    ALIVE,
    DEAD,
    REINCARNATED;

    public static CompanionType parse(String value) {
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public String displayName() {
        return switch (this) {
            case ALIVE -> "Alive";
            case DEAD -> "Dead";
            case REINCARNATED -> "Reincarnated";
        };
    }
}
