package com.vehicle.car;

import com.vehicle.meshkit.BoundingBox;
import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.Rotation;
import com.vehicle.meshkit.Vector3;
import com.vehicle.meshkit.VertexGroup;
import lombok.Getter;

public class Wheel {
    private final VertexGroup vertexGroup;

    @Getter
    private final Vector3 middle;

    @Getter
    private final float radius;

    @Getter
    private final float distanceToFurthestVertex;

    public Wheel(Mesh mesh, VertexGroup vertexGroup) {
        this.vertexGroup = vertexGroup;

        BoundingBox boundingBox = mesh.getBoundingBoxOfVertexGroup(vertexGroup);
        middle = boundingBox.getMiddle();
        radius = boundingBox.getSize().getY() / 2;
        if (radius <= 0) {
            throw new IllegalArgumentException("wheel " + vertexGroup.getName() + " has no height, so no radius");
        }

        distanceToFurthestVertex = measureDistanceToFurthestVertex(mesh);
    }

    private float measureDistanceToFurthestVertex(Mesh mesh) {
        float longestDistance = 0;
        for (Vector3 vertex : mesh.getVerticesOfVertexGroup(vertexGroup)) {
            longestDistance = Math.max(longestDistance, vertex.minus(middle).length());
        }

        return longestDistance;
    }

    public void pose(MeshModel meshModel, double spinAngle, double steerAngle) {
        Rotation spinRotation = Rotation.getRotationAroundX(spinAngle);
        Rotation steerRotation = Rotation.getRotationAroundY(-steerAngle);

        meshModel.poseVertexGroup(vertexGroup, positionInMesh -> positionInMesh
                .minus(middle)
                .rotate(spinRotation)
                .rotate(steerRotation)
                .plus(middle));
    }
}
