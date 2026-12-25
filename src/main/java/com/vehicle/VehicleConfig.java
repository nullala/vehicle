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
}
