package com.vehicle.car;

import com.vehicle.meshkit.*;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;

@Slf4j
public class Car {
    private final Mesh mesh;

    private MeshModel meshModel;
    private SceneObject sceneObject;

    private boolean hasFailed = false;

    private final Wheel frontLeftWheel;
    private final Wheel frontRightWheel;

    public Car(Mesh mesh) {
        this.mesh = mesh;

        this.frontLeftWheel = new Wheel(mesh, mesh.getGroup("wheel_fl"));
        this.frontRightWheel = new Wheel(mesh, mesh.getGroup("wheel_fr"));
    }

    public boolean isBuilt() {
        return sceneObject != null;
    }

    public boolean build(Client client)
    {
        if (isBuilt()) {
            return true;
        }

        if (hasFailed) {
            return false;
        }

        try {
            meshModel = MeshModel.create(client, mesh, PoseLimits.getPoseLimitsAroundMesh(mesh, 0), FaceSides.FRONT_AND_BACK);
        } catch (IllegalStateException e) {
            log.warn("failed to create car model", e);
            hasFailed = true;
            return false;
        }

        if (meshModel == null) {
            return false;
        }

        sceneObject = new SceneObject(client, meshModel.getModel());
        return true;
    }

    public void steer(double radians) {
        if (isBuilt()) {
            float degrees = (float) Math.toDegrees(radians);
            frontLeftWheel.steer(meshModel, degrees);
            frontRightWheel.steer(meshModel, degrees);
        }
    }

    public void hide() {
        if (isBuilt()) {
            sceneObject.hide();
        }
    }

    public void show() {
        if (isBuilt()) {
            sceneObject.show();
        }
    }

    public void moveTo(LocalPoint localPoint, int plane, int orientation) {
        if (isBuilt()) {
            sceneObject.moveTo(localPoint, plane, orientation);
        }
    }

    public void registerAgain() {
        if (isBuilt()) {
            sceneObject.registerAgain();
        }
    }
}
