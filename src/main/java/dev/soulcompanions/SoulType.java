package dev.soulcompanions;

import java.util.Locale;

public enum SoulType {
    ALIVE,
    DEAD,
    REINCARNATED,
    EXORCIST,
    VOIDBORN,
    DEMON;

    public static SoulType parse(String value) {
        return value == null ? null : valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
