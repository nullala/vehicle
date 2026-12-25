package com.vehicle;

import net.runelite.client.config.*;

@ConfigGroup("vehicleplugin")
public interface VehicleConfig extends Config {
    @Range(max = 200)
    @Units(Units.PERCENT)
    @ConfigItem(
            keyName = "driftAmount",
            name = "Drift amount",
            description = "drift amount"
    )
    default int driftAmount() {
        return 100;
    }

    @Range(min = 5, max = 80)
    @Units("°")
    @ConfigItem(
            keyName = "maxDriftAngle",
            name = "Max Drift Angle",
            description = "drift angle"
    )
    default int maxDriftAngle() {
        return 42;
    }

    @ConfigItem(
            keyName = "showDebug",
            name = "Show Debug",
            description = "draw debug"
    )
    default boolean showDebug() {
        return false;
    }

    @ConfigItem(
            keyName = "hiddenParts",
            name = "Hidden parts",
            description = "debug: names of car parts to hide, separated by commas. "
                    + "only used while Show Debug is on, which also lists the names on screen"
    )
    default String hiddenParts() {
        return "";
    }

    @ConfigItem(
            keyName = "showAxes",
            name = "Show axes",
            description = "debug: draw the car's x, y and z axes, each with its grid. only used while Show Debug is on"
    )
    default boolean showAxes() {
        return false;
    }

    @ConfigItem(
            keyName = "showTilt",
            name = "Show tilt",
            description = "debug: draw a line for the body tilt, with the angle. only used while Show Debug is on"
    )
    default boolean showTilt() {
        return false;
    }

    @ConfigItem(
            keyName = "showPoseLimits",
            name = "Show pose limits",
            description = "debug: draw the box the car promised to stay in (yellow) and the box around the car as it is "
                    + "now (green, or red when it sticks out). only used while Show Debug is on"
    )
    default boolean showPoseLimits() {
        return false;
    }
}
