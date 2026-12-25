package com.vehicle.car;

import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.Vector3;
import com.vehicle.meshkit.VertexGroup;

import lombok.Getter;

import java.util.List;

public class Body {
    private static final double MAX_ROLL = Math.toRadians(7);
    private static final double MAX_PITCH = Math.toRadians(3);

    private final Mesh mesh;
    @Getter
    private final Vector3 pivot;
    private final List<VertexGroup> vertexGroups;

    @Getter
    private double rollRadians;

    @Getter
    private double pitchRadians;

    public Body(Mesh mesh, Vector3 pivot, VertexGroup... vertexGroups) {
        this.mesh = mesh;
        this.pivot = pivot;
        this.vertexGroups = List.of(vertexGroups);
    }

    public void tilt(MeshModel meshModel, double targetRollRadians, double targetPitchRadians) {
        rollRadians = Math.max(-MAX_ROLL, Math.min(MAX_ROLL, targetRollRadians));
        pitchRadians = Math.max(-MAX_PITCH, Math.min(MAX_PITCH, targetPitchRadians));

        for (VertexGroup vertexGroup : vertexGroups) {
            for (int index : vertexGroup.getVertexIndices()) {
                Vector3 pos = mesh.getVertices().get(index)
                        .minus(pivot)
                        .rotateZ(rollRadians)
                        .rotateX(pitchRadians)
                        .plus(pivot);

                meshModel.setVertex(index, pos);
            }
        }
    }

    public float getTiltMargin() {
        double rollRadius = 0;
        double pitchRadius = 0;

        for (VertexGroup vertexGroup : vertexGroups) {
            for (int index : vertexGroup.getVertexIndices()) {
                Vector3 fromPivot = mesh.getVertices().get(index).minus(pivot);
                rollRadius = Math.max(rollRadius, Math.hypot(fromPivot.getX(), fromPivot.getY()));
                pitchRadius = Math.max(pitchRadius, Math.hypot(fromPivot.getY(), fromPivot.getZ()));
            }
        }

        return (float) (rollRadius * MAX_ROLL + pitchRadius * MAX_PITCH);
    }
}
