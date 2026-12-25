package com.soulcompanions;

import java.util.Locale;

public enum CompanionType {
    ALIVE,
    DEAD,
    REINCARNATED;

    public static CompanionType parse(String value) {
        return value == null ? null : switch (value.toUpperCase(Locale.ROOT)) {
            case "ALIVE" -> ALIVE;
            case "DEAD" -> DEAD;
            case "REINCARNATED", "REINCARNATE" -> REINCARNATED;
            default -> null;
        };
    }

    public String displayName() {
        return switch (this) {
            case ALIVE -> "Alive";
            case DEAD -> "Dead";
            case REINCARNATED -> "Reincarnated";
        };
    }
}
