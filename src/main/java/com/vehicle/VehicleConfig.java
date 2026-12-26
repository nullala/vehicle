package com.vehicle;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup("vehicleplugin")
public interface VehicleConfig extends Config {
    @Range(max = 200)
    @Units(Units.PERCENT)
    @ConfigItem(
            keyName = "driftAmount",
            name = "Drift amount",
            description = "how far the car swings out in a turn. 0% is no drift"
    )
    default int driftAmount() {
        return 100;
    }

    @Range(min = 5, max = 80)
    @Units("°")
    @ConfigItem(
            keyName = "maxDriftAngle",
            name = "Max drift angle",
            description = "the furthest the car may swing out in a turn"
    )
    default int maxDriftDegrees() {
        return 42;
    }

    @ConfigItem(
            keyName = "showDebug",
            name = "Show debug",
            description = "draw the car's headings and the names of its parts. the debug settings below only work while this is on"
    )
    default boolean showDebug() {
        return false;
    }

    @ConfigItem(
            keyName = "hiddenParts",
            name = "Hidden parts",
            description = "debug: names of car parts to hide, separated by commas"
    )
    default String hiddenParts() {
        return "";
    }

    @ConfigItem(
            keyName = "showAxes",
            name = "Show axes",
            description = "debug: draw the car's x, y and z axes, each with its grid"
    )
    default boolean showAxes() {
        return false;
    }

    @ConfigItem(
            keyName = "showTilt",
            name = "Show tilt",
            description = "debug: draw a line for the body's roll and one for its pitch, each with the angle"
    )
    default boolean showTilt() {
        return false;
    }

    @ConfigItem(
            keyName = "showPoseLimits",
            name = "Show pose bounding box",
            description = "debug: draw the box the car promised to stay in (yellow) and the box around the car as it is "
                    + "now (green, or red when it sticks out)"
    )
    default boolean showPoseBoundingBox() {
        return false;
    }

    @ConfigItem(
            keyName = "showPlayerCopy",
            name = "Show player copy",
            description = "skeleton work in progress: show a copy of your character one tile east of you"
    )
    default boolean showPlayerCopy() {
        return false;
    }
}
