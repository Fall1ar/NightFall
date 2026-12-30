package dev.fall1ar.nightfall;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;

import java.util.List;
import java.util.Locale;

/**
 * Decides which entities never receive Nightfall bonuses or elite status.
 * Bosses are always excluded; {@code excludedEntities} in the config adds
 * vanilla or modded entity ids.
 */
public final class Exclusions {
    private Exclusions() {
    }

    public static boolean isExcluded(Entity entity, NightfallConfig config) {
        if (entity instanceof EnderDragon || entity instanceof WitherBoss) {
            return true;
        }
        return isExcludedId(EntityType.getKey(entity.getType()).toString(), config.excludedEntities);
    }

    /** Pure id check, also used by unit tests. */
    public static boolean isExcludedId(String entityId, List<String> excludedEntities) {
        if (entityId == null || excludedEntities == null || excludedEntities.isEmpty()) {
            return false;
        }
        String normalized = entityId.toLowerCase(Locale.ROOT);
        for (String excluded : excludedEntities) {
            if (excluded != null && excluded.toLowerCase(Locale.ROOT).equals(normalized)) {
                return true;
            }
        }
        return false;
    }
}
