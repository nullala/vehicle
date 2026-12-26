package com.vehicle.meshkit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

public class SceneObjectTest {
    private final List<String> events = new ArrayList<>();
    private boolean registered;

    // No scene is loaded in this fixture, so Perspective returns ground height zero.
    private final Client client = (Client) Proxy.newProxyInstance(
            Client.class.getClassLoader(), new Class<?>[]{Client.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getWorldView":
                        return null;
                    case "isRuneLiteObjectRegistered":
                        return registered;
                    case "registerRuneLiteObject":
                        assertFalse(registered);
                        registered = true;
                        events.add("add " + ((SceneObject) args[0]).getWorldView());
                        return null;
                    case "removeRuneLiteObject":
                        assertTrue(registered);
                        registered = false;
                        events.add("remove " + ((SceneObject) args[0]).getWorldView());
                        return null;
                    default:
                        throw new AssertionError(method.getName());
                }
            });

    @Test
    public void movingUpdatesThePoseAndOnlyReregistersWhenNeeded() {
        SceneObject object = new SceneObject(client, () -> null);
        LocalPoint start = new LocalPoint(128, 256, 1);
        object.showAt(start, 0, 0, 0);
        object.showAt(start.dx(128), 0, 512, 12);
        assertEquals(start.dx(128), object.getLocation());
        assertEquals(512, object.getOrientation());
        assertEquals(-12, object.getZ());
        assertEquals(List.of("add 1"), events);

        object.invalidateRegistration();
        object.showAt(start, 0, 0, 0);
        object.showAt(new LocalPoint(128, 256, 2), 0, 0, 0);
        object.hide();
        object.hide();
        assertEquals(List.of("add 1", "remove 1", "add 1", "remove 1", "add 2", "remove 2"), events);
    }
}
