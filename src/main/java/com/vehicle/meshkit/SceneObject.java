package com.vehicle.meshkit;

import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;

public class SceneObject {
    private final RuneLiteObject runeLiteObject;
    private boolean mustBeAddedToSceneAgain;

    public SceneObject(Client client, Model model) {
        runeLiteObject = client.createRuneLiteObject();
        runeLiteObject.setModel(model);
    }

    public void addToSceneAgainOnNextMove() {
        mustBeAddedToSceneAgain = true;
    }

    public void moveTo(LocalPoint position, int plane, int orientation) {
        if (mustBeAddedToSceneAgain) {
            mustBeAddedToSceneAgain = false;
            runeLiteObject.setActive(false);
        }

        runeLiteObject.setLocation(position, plane);
        runeLiteObject.setOrientation(orientation);
    }

    public void moveTo(LocalPoint position, int plane, int orientation, int heightAboveGround) {
        moveTo(position, plane, orientation);
        runeLiteObject.setZ(runeLiteObject.getZ() - heightAboveGround);
    }

    public void show() {
        if (!runeLiteObject.isActive()) {
            runeLiteObject.setActive(true);
        }
    }

    public void hide() {
        if (runeLiteObject.isActive()) {
            runeLiteObject.setActive(false);
        }
    }

}
