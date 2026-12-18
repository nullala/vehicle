package com.vehicle.car;

import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.Vector3;
import com.vehicle.meshkit.VertexGroup;

public class Wheel {
    private final Mesh mesh;
    private final VertexGroup vertexGroup;
    private final Vector3 middle;

    public Wheel(Mesh mesh, VertexGroup vertexGroup) {
        this.mesh = mesh;
        this.vertexGroup = vertexGroup;

        middle = mesh.getVertexGroupMiddle(vertexGroup);
    }

    public void steer(MeshModel meshModel, float degrees) {
        float cos = (float) Math.cos(Math.toRadians(degrees));
        float sin = (float) Math.sin(Math.toRadians(degrees));

        for (int index : vertexGroup.getVertexIndices()) {
            Vector3 current = mesh.getVertices().get(index);

            float offsetX = current.getX() - middle.getX();
            float offsetZ = current.getZ() - middle.getZ();

            float rotatedX = offsetX * cos - offsetZ * sin;
            float rotatedZ = offsetX * sin + offsetZ * cos;

            meshModel.setVertex(
                    index,
                    middle.getX() + rotatedX,
                    current.getY(),
                    middle.getZ() + rotatedZ
            );
        }
    }
}
