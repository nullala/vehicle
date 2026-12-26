package com.vehicle.car;

import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.Rotation;
import com.vehicle.meshkit.Vector3;
import com.vehicle.meshkit.VertexGroup;

import lombok.Getter;

import java.util.List;

public class Body {
    private static final double MAX_ROLL_ANGLE = Math.toRadians(7);
    private static final double MAX_PITCH_ANGLE = Math.toRadians(3);

    @Getter
    private final Vector3 pivot;
    private final List<VertexGroup> vertexGroups;

    @Getter
    private final float tiltMargin;

    @Getter
    private double rollAngle;

    @Getter
    private double pitchAngle;

    public Body(Mesh mesh, Vector3 pivot, VertexGroup... vertexGroups) {
        this.pivot = pivot;
        this.vertexGroups = List.of(vertexGroups);
        this.tiltMargin = calculateTiltMargin(mesh);
    }

    private float calculateTiltMargin(Mesh mesh) {
        double maxRollRadius = 0;
        double maxPitchRadius = 0;

        for (VertexGroup vertexGroup : vertexGroups) {
            for (Vector3 vertex : mesh.getVerticesOfVertexGroup(vertexGroup)) {
                Vector3 offsetFromPivot = vertex.minus(pivot);
                maxRollRadius = Math.max(maxRollRadius, Math.hypot(offsetFromPivot.getX(), offsetFromPivot.getY()));
                maxPitchRadius = Math.max(maxPitchRadius, Math.hypot(offsetFromPivot.getY(), offsetFromPivot.getZ()));
            }
        }

        return (float) (maxRollRadius * MAX_ROLL_ANGLE + maxPitchRadius * MAX_PITCH_ANGLE);
    }

    public void pose(MeshModel meshModel, double targetRollAngle, double targetPitchAngle) {
        rollAngle = clamp(targetRollAngle, MAX_ROLL_ANGLE);
        pitchAngle = clamp(targetPitchAngle, MAX_PITCH_ANGLE);

        Rotation rollRotation = Rotation.getRotationAroundZ(rollAngle);
        Rotation pitchRotation = Rotation.getRotationAroundX(pitchAngle);

        for (VertexGroup vertexGroup : vertexGroups) {
            meshModel.poseVertexGroup(vertexGroup, positionInMesh -> positionInMesh
                    .minus(pivot)
                    .rotate(rollRotation)
                    .rotate(pitchRotation)
                    .plus(pivot));
        }
    }

    private static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }
}
