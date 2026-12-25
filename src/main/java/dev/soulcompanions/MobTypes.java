package dev.soulcompanions;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;

import java.util.Locale;

public final class MobTypes {
    private MobTypes() { }

    public static EntityType parse(String name) {
        try {
            return EntityType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public static boolean isSummonable(EntityType type) {
        return type != null && type.getEntityClass() != null
                && type != EntityType.PLAYER && type != EntityType.ARMOR_STAND
                && LivingEntity.class.isAssignableFrom(type.getEntityClass());
    }

    public static boolean isUndead(EntityType type) {
        if (type == null || !isSummonable(type)) return false;
        String name = type.name();
        return name.contains("ZOMBIE") || name.contains("SKELETON") || name.contains("HUSK")
                || name.contains("DROWNED") || name.contains("PHANTOM") || name.contains("WITHER")
                || name.contains("ZOGLIN") || name.equals("BOGGED") || name.equals("PARCHED")
                || name.equals("GIANT");
    }
}
