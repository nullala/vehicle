package com.vehicle.car;

import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.Vector3;
import com.vehicle.meshkit.VertexGroup;
import lombok.Getter;

public class Wheel {
    private final Mesh mesh;
    private final VertexGroup vertexGroup;
    @Getter
    private final Vector3 middle;
    @Getter
    private final float radius;

    public Wheel(Mesh mesh, VertexGroup vertexGroup) {
        this.mesh = mesh;
        this.vertexGroup = vertexGroup;

        middle = mesh.getVertexGroupMiddle(vertexGroup);
        radius = mesh.getVertexGroupSize(vertexGroup).getY() / 2;
    }

    public void pose(MeshModel meshModel, double spinRadians, double steerRadians) {
        for (int index : vertexGroup.getVertexIndices()) {
            Vector3 position = mesh.getVertices().get(index)
                    .minus(middle)
                    .rotateX(spinRadians)
                    .rotateY(-steerRadians)
                    .plus(middle);

            meshModel.setVertex(index, position);
        }
    }

    public float getBoundingRadius() {
        float reach = 0;
        for (int index : vertexGroup.getVertexIndices()) {
            reach = Math.max(reach, mesh.getVertices().get(index).minus(middle).length());
        }

        return reach;
    }
}
