package com.vehicle.meshkit;

import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.coords.LocalPoint;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class SceneObject extends RuneLiteObjectController {
    private final Client client;
    private final Supplier<Model> modelSupplier;
    private boolean registrationInvalidated;

    public SceneObject(Client client, Supplier<Model> modelSupplier) {
        this.client = client;
        this.modelSupplier = modelSupplier;
    }

    @Nullable
    @Override
    public Model getModel() {
        return modelSupplier.get();
    }

    public void invalidateRegistration() {
        registrationInvalidated = true;
    }

    public void showAt(LocalPoint position, int plane, int orientation, int heightAboveGround) {
        // Remove the object from its old world view before setLocation changes that ID.
        boolean registered = client.isRuneLiteObjectRegistered(this);
        if (registered && (registrationInvalidated || position.getWorldView() != getWorldView())) {
            client.removeRuneLiteObject(this);
            registered = false;
        }
        registrationInvalidated = false;

        setLocation(position, plane);
        setZ(Perspective.getTileHeight(client, position, plane) - heightAboveGround);
        setOrientation(orientation);

        if (!registered) {
            client.registerRuneLiteObject(this);
        }
    }

    public void hide() {
        if (client.isRuneLiteObjectRegistered(this)) {
            client.removeRuneLiteObject(this);
        }
    }
}
