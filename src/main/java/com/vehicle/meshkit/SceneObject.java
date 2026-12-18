package com.vehicle.meshkit;

import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;

public class SceneObject {
    private final RuneLiteObject object;
    private boolean mustRegisterAgain;

    public SceneObject(Client client, Model model) {
        object = client.createRuneLiteObject();
        object.setModel(model);
    }

    public void registerAgain() {
        mustRegisterAgain = true;
    }

    public void moveTo(LocalPoint position, int level, int orientation) {
        if (mustRegisterAgain) {
            mustRegisterAgain = false;
            object.setActive(false);
        }

        object.setLocation(position, level);
        object.setOrientation(orientation);
    }

    public void show() {
        if (!object.isActive()) {
            object.setActive(true);
        }
    }

    public void hide() {
        if (object.isActive()) {
            object.setActive(false);
        }
    }

    public void raise(int height) {
        object.setZ(object.getZ() - height);
    }
}
