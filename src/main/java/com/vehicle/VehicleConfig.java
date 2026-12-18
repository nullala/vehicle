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
}
