package com.vehicle;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class VehiclePluginTest {
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(VehiclePlugin.class);
        RuneLite.main(args);
    }
}
