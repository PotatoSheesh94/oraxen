package io.th0rgal.oraxen.mechanics.provided.gameplay.furniture;

import io.th0rgal.oraxen.utils.VectorUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;
/**
 * Extra properties for ARMOR_STAND based furniture.
 *
 * Note: ArmorStands do not support arbitrary per-entity scaling like Display entities.
 * The optional scale is used both as a small-stand hint and for generated model display.head transforms.
 */
public class ArmorStandProperties {
    private final Vector translation;
    private final Vector scale;

    public ArmorStandProperties() {
        this.translation = null;
        this.scale = null;
    }

    public ArmorStandProperties(@Nullable ConfigurationSection configSection) {
        if (configSection == null) {
            this.translation = null;
            this.scale = null;
            return;
        }
        String translationKey = configSection.contains("translation") ? "translation" : "offset";
        Vector configuredTranslation = VectorUtils.readConfigVector(configSection, translationKey, false);
        this.translation = isFinite(configuredTranslation) ? configuredTranslation : null;
        Vector configuredScale = VectorUtils.readConfigVector(configSection, "scale", true);
        this.scale = isValidScale(configuredScale) ? configuredScale : null;
        if (configuredTranslation != null && this.translation == null)
            org.bukkit.Bukkit.getLogger().warning("Ignoring non-finite armor-stand furniture translation.");
        if (configuredScale != null && this.scale == null)
            org.bukkit.Bukkit.getLogger().warning("Ignoring invalid armor-stand furniture scale. Scale components must be finite and greater than zero.");
    }

    private static boolean isFinite(@Nullable Vector vector) {
        return vector == null || (Double.isFinite(vector.getX()) && Double.isFinite(vector.getY()) && Double.isFinite(vector.getZ()));
    }

    private static boolean isValidScale(@Nullable Vector vector) {
        return vector == null || (isFinite(vector) && vector.getX() > 0 && vector.getY() > 0 && vector.getZ() > 0);
    }

    public boolean hasTranslation() {
        return translation != null;
    }

    @Nullable
    public Vector getTranslation() {
        return translation;
    }

    public boolean hasScale() {
        return scale != null;
    }

    @Nullable
    public Vector getScale() {
        return scale;
    }

    public float getScaleY() {
        return scale != null ? (float) scale.getY() : 1.0f;
    }

    /**
     * Best-effort mapping of a continuous scale hint to ArmorStand's discrete size.
     */
    public boolean hintSmallFromScale() {
        return hasScale() && getScaleY() < 0.75f;
    }
}
