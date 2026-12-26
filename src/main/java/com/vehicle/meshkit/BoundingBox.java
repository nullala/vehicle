package com.vehicle.meshkit;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BoundingBox {
    private final float lowestX;
    private final float highestX;

    private final float lowestY;
    private final float highestY;

    private final float lowestZ;
    private final float highestZ;

    public static BoundingBox getBoundingBoxAroundPoints(Iterable<Vector3> points) {
        BoundingBoxBuilder boundingBoxBuilder = new BoundingBoxBuilder();
        for (Vector3 point : points) {
            boundingBoxBuilder.includePoint(point.getX(), point.getY(), point.getZ());
        }

        return boundingBoxBuilder.build();
    }

    public BoundingBox getBoundingBoxWithMargin(float margin) {
        return new BoundingBox(
                lowestX - margin, highestX + margin,
                lowestY - margin, highestY + margin,
                lowestZ - margin, highestZ + margin
        );
    }

    public BoundingBox getBoundingBoxIncludingSphere(Vector3 middle, float radius) {
        return new BoundingBox(
                Math.min(lowestX, middle.getX() - radius), Math.max(highestX, middle.getX() + radius),
                Math.min(lowestY, middle.getY() - radius), Math.max(highestY, middle.getY() + radius),
                Math.min(lowestZ, middle.getZ() - radius), Math.max(highestZ, middle.getZ() + radius)
        );
    }

    public boolean contains(BoundingBox other) {
        return other.lowestX >= lowestX && other.highestX <= highestX
                && other.lowestY >= lowestY && other.highestY <= highestY
                && other.lowestZ >= lowestZ && other.highestZ <= highestZ;
    }

    public Vector3 getMiddle() {
        return new Vector3(lowestX + highestX, lowestY + highestY, lowestZ + highestZ).multiply(0.5f);
    }

    public Vector3 getSize() {
        return new Vector3(highestX - lowestX, highestY - lowestY, highestZ - lowestZ);
    }
}
