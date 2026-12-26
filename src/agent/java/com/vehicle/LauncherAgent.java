package com.vehicle;

import net.runelite.client.externalplugins.ExternalPluginManager;

public final class LauncherAgent {
    private LauncherAgent() {
    }

    @SuppressWarnings("unchecked") // RuneLite's loadBuiltin accepts a generic varargs array.
    public static void premain(String agentArguments) {
        try {
            ExternalPluginManager.loadBuiltin(VehiclePlugin.class);
        } catch (RuntimeException | LinkageError | AssertionError error) {
            // A missing or incompatible RuneLite API should not abort startup.
            System.err.println("Vehicle plugin not loaded: " + error);
        }
    }
}
