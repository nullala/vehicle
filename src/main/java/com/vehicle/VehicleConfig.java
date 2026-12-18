package com.vehicle;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("vehicleplugin")
public interface VehicleConfig extends Config {
    @ConfigItem(
            keyName = "showDebug",
            name = "Show Debug",
            description = "draw debug"
    )
    default boolean showDebug() {
        return false;
    }
}
