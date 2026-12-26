package com.vehicle;

import com.vehicle.car.Car;
import com.vehicle.meshkit.ObjParser;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Runs in a fresh JVM with the packaged agent, without starting RuneLite or logging in. */
public final class AgentSmoke {
    public static void main(String[] args) throws Exception {
        String version = System.getProperty(VehicleRelease.VERSION_PROPERTY);
        if (version == null || !version.equals(VehiclePlugin.class.getPackage().getImplementationVersion())) {
            throw new AssertionError("The packaged Vehicle version was not available for update checks");
        }
        // RuneLite has no getter for this list. Read it only in this isolated test process.
        Field builtins = ExternalPluginManager.class.getDeclaredField("builtinExternals");
        builtins.setAccessible(true);
        Class<?>[] registered = (Class<?>[]) builtins.get(null);
        if (registered == null || !Arrays.asList(registered).contains(VehiclePlugin.class)) {
            throw new AssertionError("The agent did not register Vehicle before main");
        }

        Car car = new Car(ObjParser.parse(resource("ae86.obj"), resource("ae86.mtl"), 78f));
        System.out.println("Vehicle registered before main, loaded AE86 groups " + car.getVertexGroupNames());
    }

    private static String resource(String name) throws IOException {
        try (InputStream stream = VehiclePlugin.class.getResourceAsStream(name)) {
            if (stream == null) {
                throw new AssertionError("Missing packaged resource " + name);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
