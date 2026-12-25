package com.vehicle.car;

import com.vehicle.meshkit.*;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;

import java.util.HashSet;
import java.util.Set;

@Slf4j
public class Car {
    private static final double TWO_PI = Math.PI * 2;

    private final Mesh mesh;

    private MeshModel meshModel;
    private SceneObject sceneObject;

    private boolean hasFailed = false;

    private final Wheel frontLeftWheel;
    private final Wheel frontRightWheel;

    private final Wheel rearLeftWheel;
    private final Wheel rearRightWheel;

    private double spinAngle;

    private Set<String> hiddenGroups = Set.of();

    public Car(Mesh mesh) {
        this.mesh = mesh;

        this.frontLeftWheel = new Wheel(mesh, mesh.getGroup("wheel_fl"));
        this.frontRightWheel = new Wheel(mesh, mesh.getGroup("wheel_fr"));

        this.rearLeftWheel = new Wheel(mesh, mesh.getGroup("wheel_rl"));
        this.rearRightWheel = new Wheel(mesh, mesh.getGroup("wheel_rr"));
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
            meshModel = MeshModel.create(client, mesh, getPoseLimits(), FaceSides.FRONT_AND_BACK);
        } catch (IllegalStateException e) {
            log.warn("failed to create car model", e);
            hasFailed = true;
            return false;
        }

        if (meshModel == null) {
            return false;
        }

        sceneObject = new SceneObject(client, meshModel.getModel());
        hideGroups();
        return true;
    }

    private PoseLimits getPoseLimits() {
        PoseLimits limits = PoseLimits.getPoseLimitsAroundMesh(mesh, 0);
        for (Wheel wheel : new Wheel[]{frontLeftWheel, frontRightWheel, rearLeftWheel, rearRightWheel}) {
            limits = limits.withRoomForSphere(wheel.getMiddle(), wheel.getReach());
        }

        return limits;
    }

    public void setHiddenGroups(Set<String> groupNames) {
        Set<String> known = new HashSet<>(mesh.getGroupNames());
        known.retainAll(groupNames);

        if (isBuilt()) {
            for (String name : hiddenGroups) {
                meshModel.showGroup(mesh.getGroup(name));
            }
        }

        hiddenGroups = known;
        hideGroups();
    }

    private void hideGroups() {
        if (isBuilt()) {
            for (String name : hiddenGroups) {
                meshModel.hideGroup(mesh.getGroup(name));
            }
        }
    }

    public void updateWheels(double distance, double steerRadians) {
        if (isBuilt()) {
            spinAngle -= distance / rearLeftWheel.getRadius();
            spinAngle %= TWO_PI;

            frontLeftWheel.pose(meshModel, spinAngle, steerRadians);
            frontRightWheel.pose(meshModel, spinAngle, steerRadians);
            rearLeftWheel.pose(meshModel, spinAngle, 0);
            rearRightWheel.pose(meshModel, spinAngle, 0);

            hideGroups();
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