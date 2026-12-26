package com.vehicle;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(VehicleConfig.GROUP)
public interface VehicleConfig extends Config {
    String GROUP = "vehicleplugin";
    String UPDATE_CHECK = "checkForUpdates";

    @Range(max = 200)
    @Units(Units.PERCENT)
    @ConfigItem(
            keyName = "driftAmount",
            position = 0,
            name = "Drift amount",
            description = "How far the car swings out in a turn. Set to 0% to disable drifting."
    )
    default int driftAmount() {
        return 100;
    }

    @Range(min = 5, max = 80)
    @Units("°")
    @ConfigItem(
            keyName = "maxDriftAngle",
            position = 1,
            name = "Max drift angle",
            description = "The maximum angle the car can drift through a turn."
    )
    default int maxDriftDegrees() {
        return 42;
    }

    @ConfigItem(
            keyName = UPDATE_CHECK,
            position = 2,
            name = "Check for updates",
            description = "Check GitHub on startup for a newer Vehicle release. Updates require your approval."
    )
    default boolean checkForUpdates() {
        return true;
    }

    @ConfigSection(
            name = "Debug",
            description = "Inspect the car model and its movement.",
            position = 3,
            closedByDefault = true
    )
    String DEBUG_SECTION = "debug";

    @ConfigItem(
            keyName = "showDebug",
            position = 3,
            name = "Show debug",
            description = "Show headings and part names. Enables hidden parts, axes, tilt and bounding boxes.",
            section = DEBUG_SECTION
    )
    default boolean showDebug() {
        return false;
    }

    @ConfigItem(
            keyName = "hiddenParts",
            position = 4,
            name = "Hidden parts",
            description = "Enter the names of car parts to hide, separated by commas.",
            section = DEBUG_SECTION
    )
    default String hiddenParts() {
        return "";
    }

    @ConfigItem(
            keyName = "showAxes",
            position = 5,
            name = "Show axes",
            description = "Draw the car's X, Y and Z axes and their grids.",
            section = DEBUG_SECTION
    )
    default boolean showAxes() {
        return false;
    }

    @ConfigItem(
            keyName = "showTilt",
            position = 6,
            name = "Show tilt",
            description = "Show the body's roll and pitch angles.",
            section = DEBUG_SECTION
    )
    default boolean showTilt() {
        return false;
    }

    @ConfigItem(
            keyName = "showPoseLimits",
            position = 7,
            name = "Show pose bounding box",
            description = "Show the allowed bounds in yellow. The car's current bounds turn from green to red if exceeded.",
            section = DEBUG_SECTION
    )
    default boolean showPoseBoundingBox() {
        return false;
    }

    @ConfigItem(
            keyName = "showPlayerCopy",
            position = 8,
            name = "Show player copy",
            description = "Show a copy of your character one tile east of you.",
            section = DEBUG_SECTION
    )
    default boolean showPlayerCopy() {
        return false;
    }
}
