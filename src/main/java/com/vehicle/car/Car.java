package com.vehicle.car;

import com.vehicle.meshkit.BoundingBox;
import com.vehicle.meshkit.FaceSides;
import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.SceneObject;
import com.vehicle.meshkit.Vector3;
import com.vehicle.meshkit.VertexGroup;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
public class Car {
    private static final double TWO_PI = 2 * Math.PI;

    private final Mesh mesh;

    private final List<Wheel> frontWheels;
    private final List<Wheel> rearWheels;
    private final Body body;

    @Getter
    private final BoundingBox poseBoundingBox;

    private MeshModel meshModel;
    private SceneObject sceneObject;
    private boolean buildFailed;

    private double wheelSpinAngle;

    public Car(Mesh mesh) {
        this.mesh = mesh;

        this.frontWheels = List.of(
                new Wheel(mesh, mesh.getVertexGroup("wheel_fl")),
                new Wheel(mesh, mesh.getVertexGroup("wheel_fr")));
        this.rearWheels = List.of(
                new Wheel(mesh, mesh.getVertexGroup("wheel_rl")),
                new Wheel(mesh, mesh.getVertexGroup("wheel_rr")));

        VertexGroup bodyVertexGroup = mesh.getVertexGroup("body");
        this.body = new Body(
                mesh,
                mesh.getBoundingBoxOfVertexGroup(bodyVertexGroup).getMiddle(),
                bodyVertexGroup,
                mesh.getVertexGroup("headlight"),
                mesh.getVertexGroup("steering_wheel")
        );

        this.poseBoundingBox = calculatePoseBoundingBox();
    }

    private BoundingBox calculatePoseBoundingBox() {
        BoundingBox boundingBox = mesh.getBoundingBox().getBoundingBoxWithMargin(body.getTiltMargin());

        for (Wheel wheel : frontWheels) {
            boundingBox = boundingBox.getBoundingBoxIncludingSphere(wheel.getMiddle(), wheel.getDistanceToFurthestVertex());
        }
        for (Wheel wheel : rearWheels) {
            boundingBox = boundingBox.getBoundingBoxIncludingSphere(wheel.getMiddle(), wheel.getDistanceToFurthestVertex());
        }

        return boundingBox;
    }

    public List<String> getVertexGroupNames() {
        return mesh.getVertexGroupNames();
    }

    public Vector3 getBodyPivot() {
        return body.getPivot();
    }

    public double getBodyRollAngle() {
        return body.getRollAngle();
    }

    public double getBodyPitchAngle() {
        return body.getPitchAngle();
    }

    @Nullable
    public BoundingBox getCurrentBoundingBox() {
        return isBuilt() ? meshModel.getCurrentBoundingBox() : null;
    }

    private boolean isBuilt() {
        return sceneObject != null;
    }

    public boolean buildIfNeeded(Client client) {
        if (isBuilt()) {
            return true;
        }

        if (buildFailed) {
            return false;
        }

        try {
            meshModel = MeshModel.create(client, mesh, poseBoundingBox, FaceSides.FRONT_AND_BACK);
        } catch (IllegalStateException e) {
            log.warn("failed to create car model", e);
            buildFailed = true;
            return false;
        }

        if (meshModel == null) {
            return false;
        }

        sceneObject = new SceneObject(client, meshModel.getModel());
        return true;
    }

    public void setHiddenVertexGroups(Set<String> vertexGroupNames) {
        if (!isBuilt()) {
            return;
        }

        List<VertexGroup> vertexGroups = new ArrayList<>();
        for (String name : getVertexGroupNames()) {
            if (vertexGroupNames.contains(name)) {
                vertexGroups.add(mesh.getVertexGroup(name));
            }
        }

        meshModel.setHiddenVertexGroups(vertexGroups);
    }

    public void pose(double distanceMoved, double steerAngle, double rollAngle, double pitchAngle) {
        if (!isBuilt()) {
            return;
        }

        wheelSpinAngle -= distanceMoved / rearWheels.get(0).getRadius();
        wheelSpinAngle %= TWO_PI;

        for (Wheel wheel : frontWheels) {
            wheel.pose(meshModel, wheelSpinAngle, steerAngle);
        }

        for (Wheel wheel : rearWheels) {
            wheel.pose(meshModel, wheelSpinAngle, 0);
        }

        body.pose(meshModel, rollAngle, pitchAngle);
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

    public void moveTo(LocalPoint position, int plane, int orientation) {
        if (isBuilt()) {
            sceneObject.moveTo(position, plane, orientation);
        }
    }

    public void addToSceneAgainOnNextMove() {
        if (isBuilt()) {
            sceneObject.addToSceneAgainOnNextMove();
        }
    }
}