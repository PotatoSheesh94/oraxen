package io.th0rgal.oraxen.mechanics.provided.gameplay.furniture;

import io.th0rgal.oraxen.utils.VectorUtils;
import io.th0rgal.oraxen.utils.logs.Logs;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.Objects;

public class DisplayEntityProperties {
    //private final Color glowColor;
    private Float viewRange;
    private final Display.Brightness brightness;
    private ItemDisplay.ItemDisplayTransform displayTransform;
    private Display.Billboard trackingRotation;
    private Float shadowStrength;
    private Float shadowRadius;
    private Integer interpolationDuration;
    private Integer interpolationDelay;
    private final float displayWidth;
    private final float displayHeight;
    private final Vector3f scale;
    private final Vector3f translation;

    public DisplayEntityProperties() {
        this.displayWidth = 0f;
        this.displayHeight = 0f;
        this.displayTransform = ItemDisplay.ItemDisplayTransform.NONE;
        this.scale = null;
        this.translation = null;
        this.shadowRadius = null;
        this.shadowStrength = null;
        this.brightness = null;
        this.trackingRotation = null;
        this.viewRange = null;
    }

    public DisplayEntityProperties(ConfigurationSection configSection) {
        this(configSection, configSection.getParent().getParent().getParent().getName());
    }

    public DisplayEntityProperties(ConfigurationSection configSection, String itemID) {
        //glowColor = Utils.toColor(configSection.getString("glow_color", ""));
        viewRange = nonNegativeFloat(configSection, "view_range", itemID);
        interpolationDuration = nonNegativeInteger(configSection, "interpolation_duration", itemID);
        interpolationDelay = nonNegativeInteger(configSection, "interpolation_delay", itemID);
        shadowStrength = boundedFloat(configSection, "shadow_strength", 0f, 1f, itemID);
        shadowRadius = nonNegativeFloat(configSection, "shadow_radius", itemID);
        displayWidth = nonNegativeFloatValue(configSection, "displayWidth", itemID);
        displayHeight = nonNegativeFloatValue(configSection, "displayHeight", itemID);
        Vector configuredScale = VectorUtils.readConfigVector(configSection, "scale", true);
        scale = configuredScale != null && isFinite(configuredScale) ? configuredScale.toVector3f() : null;
        String translationKey = configSection.contains("translation") ? "translation" : "offset";
        Vector configuredTranslation = VectorUtils.readConfigVector(configSection, translationKey, false);
        translation = configuredTranslation != null && isFinite(configuredTranslation) ? configuredTranslation.toVector3f() : null;

        try {
            displayTransform = ItemDisplay.ItemDisplayTransform.valueOf(configSection.getString("display_transform", ItemDisplay.ItemDisplayTransform.NONE.name()));
        } catch (IllegalArgumentException e) {
            Logs.logError("Use of illegal ItemDisplayTransform in furniture: <gold>" + itemID);
            Logs.logWarning("Allowed ones are: <gold>" + Arrays.stream(ItemDisplay.ItemDisplayTransform.values()).map(Enum::name).toList());
            Logs.logWarning("Setting transform to NONE for furniture: <gold>" + itemID);
            displayTransform = ItemDisplay.ItemDisplayTransform.NONE;
        }

        try {
            trackingRotation = Display.Billboard.valueOf(configSection.getString("tracking_rotation", Display.Billboard.FIXED.name()));
        } catch (IllegalArgumentException e) {
            Logs.logError("Use of illegal tracking-rotation in " + itemID + " furniture.");
            Logs.logError("Allowed ones are: " + Arrays.stream(Display.Billboard.values()).map(Enum::name).toList());
            Logs.logWarning("Set tracking-rotation to FIXED for " + itemID);
            trackingRotation = Display.Billboard.FIXED;
        }

        ConfigurationSection brightnessSection = configSection.getConfigurationSection("brightness");
        if (brightnessSection != null) {
            int blockLight = brightnessSection.getInt("block_light", 0);
            int skyLight = brightnessSection.getInt("sky_light", 0);
            if (blockLight >= 0 && blockLight <= 15 && skyLight >= 0 && skyLight <= 15)
                brightness = new Display.Brightness(blockLight, skyLight);
            else {
                Logs.logError("Furniture brightness values must be between 0 and 15 for: <gold>" + itemID);
                brightness = null;
            }
        } else brightness = null;

    }

    private static boolean isFinite(Vector vector) {
        return Double.isFinite(vector.getX()) && Double.isFinite(vector.getY()) && Double.isFinite(vector.getZ())
                && Float.isFinite((float) vector.getX()) && Float.isFinite((float) vector.getY()) && Float.isFinite((float) vector.getZ());
    }

    @Nullable
    private static Float nonNegativeFloat(ConfigurationSection section, String key, String itemID) {
        if (!section.contains(key)) return null;
        double value = section.getDouble(key);
        if (!Double.isFinite(value) || !Float.isFinite((float) value) || value < 0) {
            Logs.logError("Invalid furniture property '" + key + "' for: <gold>" + itemID);
            return null;
        }
        return value == 0 ? null : (float) value;
    }

    private static float nonNegativeFloatValue(ConfigurationSection section, String key, String itemID) {
        double value = section.getDouble(key, 0);
        if (!Double.isFinite(value) || !Float.isFinite((float) value) || value < 0) {
            Logs.logError("Invalid furniture property '" + key + "' for: <gold>" + itemID + ". Using 0");
            return 0f;
        }
        return (float) value;
    }

    @Nullable
    private static Integer nonNegativeInteger(ConfigurationSection section, String key, String itemID) {
        if (!section.contains(key)) return null;
        int value = section.getInt(key);
        if (value < 0) {
            Logs.logError("Ignoring negative furniture property '" + key + "' for: <gold>" + itemID);
            return null;
        }
        return value == 0 ? null : value;
    }

    @Nullable
    private static Float boundedFloat(ConfigurationSection section, String key, float min, float max, String itemID) {
        if (!section.contains(key)) return null;
        double value = section.getDouble(key);
        if (!Double.isFinite(value) || !Float.isFinite((float) value) || value < min || value > max) {
            Logs.logError("Furniture property '" + key + "' must be between " + min + " and " + max + " for: <gold>" + itemID);
            return null;
        }
        return value == 0 ? null : (float) value;
    }

    //public boolean hasGlowColor() { return glowColor != null; }
    //public Color getGlowColor() { return glowColor; }
    public boolean hasSpecifiedViewRange() {
        return viewRange != null;
    }

    public float getViewRange() {
        return viewRange;
    }

    public boolean hasInterpolationDuration() {
        return interpolationDuration != null;
    }

    public int getInterpolationDuration() {
        return interpolationDuration;
    }

    public boolean hasInterpolationDelay() {
        return interpolationDelay != null;
    }

    public int getInterpolationDelay() {
        return interpolationDelay;
    }

    public boolean hasBrightness() {
        return brightness != null;
    }

    public Display.Brightness getBrightness() {
        return brightness;
    }

    public ItemDisplay.ItemDisplayTransform getDisplayTransform() {
        return displayTransform;
    }

    public boolean hasTrackingRotation() {
        return trackingRotation != null;
    }

    public Display.Billboard getTrackingRotation() {
        return trackingRotation;
    }

    public boolean hasShadowStrength() {
        return shadowStrength != null;
    }

    public float getShadowStrength() {
        return shadowStrength;
    }

    public boolean hasShadowRadius() {
        return shadowRadius != null;
    }

    public float getShadowRadius() {
        return shadowRadius;
    }

    public float getDisplayWidth() {
        return displayWidth;
    }

    public float getDisplayHeight() {
        return displayHeight;
    }

    public boolean hasScale() {
        return scale != null;
    }

    public Vector3f getScale() {
        return scale;
    }

    public boolean hasTranslation() {
        return translation != null;
    }

    public Vector3f getTranslation() {
        return translation;
    }

    public boolean ensureSameDisplayProperties(@NotNull Entity entity) {
        return ensureSameDisplayProperties(entity, null);
    }

    public boolean ensureSameDisplayProperties(@NotNull Entity entity, @Nullable Quaternionfc modelRotation) {
        if (!(entity instanceof ItemDisplay itemDisplay)) return false;
        itemDisplay.setItemDisplayTransform(displayTransform);
        itemDisplay.setBillboard(Objects.requireNonNullElse(trackingRotation, Display.Billboard.FIXED));
        itemDisplay.setBrightness(brightness);
        itemDisplay.setShadowRadius(Objects.requireNonNullElse(shadowRadius, 0f));
        itemDisplay.setShadowStrength(Objects.requireNonNullElse(shadowStrength, 1f));
        itemDisplay.setViewRange(Objects.requireNonNullElse(viewRange, 1f));
        itemDisplay.setInterpolationDuration(Objects.requireNonNullElse(interpolationDuration, 0));
        itemDisplay.setInterpolationDelay(Objects.requireNonNullElse(interpolationDelay, 0));
        Transformation transformation = itemDisplay.getTransformation();
        if (modelRotation != null) transformation.getLeftRotation().set(modelRotation);
        float defaultScale = displayTransform == ItemDisplay.ItemDisplayTransform.FIXED ? 0.5f : 1f;
        transformation.getScale().set(Objects.requireNonNullElse(scale, new Vector3f(defaultScale)));
        transformation.getTranslation().set(Objects.requireNonNullElse(translation, new Vector3f(0,0,0)));
        itemDisplay.setTransformation(transformation);

        return true;
    }
}
