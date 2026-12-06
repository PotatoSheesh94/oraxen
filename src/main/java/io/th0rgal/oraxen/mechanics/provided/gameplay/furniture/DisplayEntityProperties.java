package io.th0rgal.oraxen.mechanics.provided.gameplay.furniture;

import io.th0rgal.oraxen.utils.logs.Logs;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.Objects;

public class DisplayEntityProperties {
    //private final Color glowColor;
    private Integer viewRange;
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
        String itemID = configSection.getParent().getParent().getParent().getName();
        //glowColor = Utils.toColor(configSection.getString("glow_color", ""));
        viewRange = nonNegativeInt(configSection, "view_range", itemID);
        interpolationDuration = nonNegativeInt(configSection, "interpolation_duration", itemID);
        interpolationDelay = nonNegativeInt(configSection, "interpolation_delay", itemID);
        shadowStrength = boundedFloat(configSection, "shadow_strength", 0f, 1f, itemID);
        shadowRadius = nonNegativeFloat(configSection, "shadow_radius", itemID);
        displayWidth = nonNegativeFloatValue(configSection, "displayWidth", itemID, 0f);
        displayHeight = nonNegativeFloatValue(configSection, "displayHeight", itemID, 0f);
        if (configSection.isConfigurationSection("scale"))
            scale = new Vector3f(finiteFloat(configSection, "scale.x", 1f, itemID),
                    finiteFloat(configSection, "scale.y", 1f, itemID),
                    finiteFloat(configSection, "scale.z", 1f, itemID));
        else scale = null;

        if (configSection.isConfigurationSection("translation"))
            translation = new Vector3f(finiteFloat(configSection, "translation.x", 0f, itemID),
                    finiteFloat(configSection, "translation.y", 0f, itemID),
                    finiteFloat(configSection, "translation.z", 0f, itemID));
        else translation = null;

        if (viewRange == 0) viewRange = null;
        if (interpolationDuration == 0) interpolationDuration = null;
        if (interpolationDelay == 0) interpolationDelay = null;
        if (shadowStrength == 0f) shadowStrength = null;
        if (shadowRadius == 0f) shadowRadius = null;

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
            Logs.logError("Allowed ones are: " + Arrays.stream(ItemDisplay.ItemDisplayTransform.values()).toList().stream().map(Enum::name));
            Logs.logWarning("Set tracking-rotation to FIXED for " + itemID);
            trackingRotation = Display.Billboard.FIXED;
        }

        ConfigurationSection brightnessSection = configSection.getConfigurationSection("brightness");
        if (brightnessSection != null) {
            int blockLight = brightnessSection.getInt("block_light", 0);
            int skyLight = brightnessSection.getInt("sky_light", 0);
            if (blockLight >= 0 && blockLight <= 15 && skyLight >= 0 && skyLight <= 15) {
                brightness = new Display.Brightness(blockLight, skyLight);
            } else {
                Logs.logError("Furniture brightness values must be between 0 and 15 for: <gold>" + itemID);
                brightness = null;
            }
        } else brightness = null;

    }

    private static Integer nonNegativeInt(ConfigurationSection section, String path, String itemID) {
        int value = section.getInt(path);
        if (value < 0) {
            Logs.logError("Ignoring negative furniture property '" + path + "' for: <gold>" + itemID);
            return null;
        }
        return value == 0 ? null : value;
    }

    private static float finiteFloat(ConfigurationSection section, String path, float fallback, String itemID) {
        double value = section.getDouble(path, fallback);
        float converted = (float) value;
        if (!Double.isFinite(value) || !Float.isFinite(converted)) {
            Logs.logError("Invalid non-finite furniture property '" + path + "' for: <gold>" + itemID);
            return fallback;
        }
        return converted;
    }

    private static float nonNegativeFloatValue(ConfigurationSection section, String path, String itemID, float fallback) {
        double value = section.getDouble(path, fallback);
        float converted = (float) value;
        if (!Double.isFinite(value) || !Float.isFinite(converted) || converted < 0f) {
            Logs.logError("Invalid furniture property '" + path + "' for: <gold>" + itemID + ". Using " + fallback);
            return fallback;
        }
        return converted;
    }

    private static Float nonNegativeFloat(ConfigurationSection section, String path, String itemID) {
        return nonNegativeFloat(section, path, itemID, 0f);
    }

    private static Float nonNegativeFloat(ConfigurationSection section, String path, String itemID, float fallback) {
        double value = section.getDouble(path, fallback);
        float converted = (float) value;
        if (!Double.isFinite(value) || !Float.isFinite(converted) || converted < 0f) {
            Logs.logError("Invalid furniture property '" + path + "' for: <gold>" + itemID + ". Using " + fallback);
            return fallback == 0f ? null : fallback;
        }
        return converted == 0f ? null : converted;
    }

    private static Float boundedFloat(ConfigurationSection section, String path, float minimum, float maximum, String itemID) {
        double value = section.getDouble(path);
        float converted = (float) value;
        if (!Double.isFinite(value) || !Float.isFinite(converted) || converted < minimum || converted > maximum) {
            Logs.logError("Furniture property '" + path + "' must be between " + minimum + " and " + maximum + " for: <gold>" + itemID);
            return null;
        }
        return converted == 0f ? null : converted;
    }

    //public boolean hasGlowColor() { return glowColor != null; }
    //public Color getGlowColor() { return glowColor; }
    public boolean hasSpecifiedViewRange() {
        return viewRange != null;
    }

    public int getViewRange() {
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
        if (!(entity instanceof ItemDisplay itemDisplay)) return false;
        itemDisplay.setItemDisplayTransform(displayTransform);
        itemDisplay.setBillboard(Objects.requireNonNullElse(trackingRotation, Display.Billboard.FIXED));
        itemDisplay.setBrightness(Objects.requireNonNullElse(brightness, new Display.Brightness(0,0)));
        itemDisplay.setShadowRadius(Objects.requireNonNullElse(shadowRadius, 0f));
        itemDisplay.setShadowStrength(Objects.requireNonNullElse(shadowStrength, 0f));
        itemDisplay.setViewRange(Objects.requireNonNullElse(viewRange, 0));
        itemDisplay.setInterpolationDuration(Objects.requireNonNullElse(interpolationDuration, 0));
        itemDisplay.setInterpolationDelay(Objects.requireNonNullElse(interpolationDelay, 0));
        itemDisplay.getTransformation().getScale().set(Objects.requireNonNullElse(scale, new Vector3f(1,1,1)));
        itemDisplay.getTransformation().getTranslation().set(Objects.requireNonNullElse(translation, new Vector3f(0,0,0)));

        return true;
    }
}
