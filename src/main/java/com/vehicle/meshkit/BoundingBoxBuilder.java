package com.vehicle.meshkit;

final class BoundingBoxBuilder {
    private float lowestX = Float.MAX_VALUE;
    private float lowestY = Float.MAX_VALUE;
    private float lowestZ = Float.MAX_VALUE;

    private float highestX = -Float.MAX_VALUE;
    private float highestY = -Float.MAX_VALUE;
    private float highestZ = -Float.MAX_VALUE;

    private boolean hasPoint;

    void includePoint(float x, float y, float z) {
        hasPoint = true;

        lowestX = Math.min(lowestX, x);
        highestX = Math.max(highestX, x);

        lowestY = Math.min(lowestY, y);
        highestY = Math.max(highestY, y);

        lowestZ = Math.min(lowestZ, z);
        highestZ = Math.max(highestZ, z);
    }

    BoundingBox build() {
        if (!hasPoint) {
            throw new IllegalArgumentException("a bounding box needs at least one point");
        }

        return new BoundingBox(lowestX, highestX, lowestY, highestY, lowestZ, highestZ);
    }
}
