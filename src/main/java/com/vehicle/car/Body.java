package com.vehicle.car;

import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.Vector3;
import com.vehicle.meshkit.VertexGroup;

import lombok.Getter;

import java.util.List;

public class Body {
    private static final double MAX_ROLL = Math.toRadians(7);

    private final Mesh mesh;
    @Getter
    private final Vector3 pivot;
    private final List<VertexGroup> vertexGroups;

    @Getter
    private double rollRadians;

    public Body(Mesh mesh, Vector3 pivot, VertexGroup... vertexGroups) {
        this.mesh = mesh;
        this.pivot = pivot;
        this.vertexGroups = List.of(vertexGroups);
    }

    public void tilt(MeshModel meshModel, double wantedRollRadians) {
        rollRadians = Math.max(-MAX_ROLL, Math.min(MAX_ROLL, wantedRollRadians));

        for (VertexGroup vertexGroup : vertexGroups) {
            for (int index : vertexGroup.getVertexIndices()) {
                Vector3 pos = mesh.getVertices().get(index)
                        .minus(pivot)
                        .rotateZ(rollRadians)
                        .plus(pivot);

                meshModel.setVertex(index, pos);
            }
        }
    }

    public float getFurthestMoveFromRest() {
        double furthestFromPivot = 0;
        for (VertexGroup vertexGroup : vertexGroups) {
            for (int index : vertexGroup.getVertexIndices()) {
                Vector3 fromPivot = mesh.getVertices().get(index).minus(pivot);
                furthestFromPivot = Math.max(furthestFromPivot, Math.hypot(fromPivot.getX(), fromPivot.getY()));
            }
        }

        return (float) (furthestFromPivot * MAX_ROLL);
    }
}
