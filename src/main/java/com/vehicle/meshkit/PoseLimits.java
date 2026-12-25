package com.vehicle.meshkit;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PoseLimits {
    private final float lowestX;
    private final float highestX;

    private final float lowestY;
    private final float highestY;

    private final float lowestZ;
    private final float highestZ;

    public boolean contains(PoseLimits other) {
        return other.lowestX >= lowestX && other.highestX <= highestX
                && other.lowestY >= lowestY && other.highestY <= highestY
                && other.lowestZ >= lowestZ && other.highestZ <= highestZ;
    }

    public PoseLimits withRoomForSphere(Vector3 middle, float radius) {
        return new PoseLimits(
                Math.min(lowestX, middle.getX() - radius), Math.max(highestX, middle.getX() + radius),
                Math.min(lowestY, middle.getY() - radius), Math.max(highestY, middle.getY() + radius),
                Math.min(lowestZ, middle.getZ() - radius), Math.max(highestZ, middle.getZ() + radius)
        );
    }

    public static PoseLimits getPoseLimitsAroundMesh(Mesh mesh, float margin) {
        float lowestX = Float.MAX_VALUE;
        float lowestY = Float.MAX_VALUE;
        float lowestZ = Float.MAX_VALUE;

        float highestX = -Float.MAX_VALUE;
        float highestY = -Float.MAX_VALUE;
        float highestZ = -Float.MAX_VALUE;

        for (Vector3 vertex : mesh.getVertices()) {
            lowestX = Math.min(lowestX, vertex.getX());
            highestX = Math.max(highestX, vertex.getX());

            lowestY = Math.min(lowestY, vertex.getY());
            highestY = Math.max(highestY, vertex.getY());

            lowestZ = Math.min(lowestZ, vertex.getZ());
            highestZ = Math.max(highestZ, vertex.getZ());
        }

        return new PoseLimits(
                lowestX - margin, highestX + margin,
                lowestY - margin, highestY + margin,
                lowestZ - margin, highestZ + margin
                );
    }
}
