package com.vehicle.meshkit;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Vector3 {
    private final float x;
    private final float y;
    private final float z;

    public Vector3 cross(Vector3 other) {
        return new Vector3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
    }

    public float dot(Vector3 other) {
        return x * other.x + y * other.y + z * other.z;
    }

    public float length() {
        return (float) Math.sqrt(dot(this));
    }

    public Vector3 plus(Vector3 other) {
        return new Vector3(x + other.x, y + other.y, z + other.z);
    }

    public Vector3 minus(Vector3 other) {
        return new Vector3(x - other.x, y - other.y, z - other.z);
    }

    public Vector3 multiply(float amount) {
        return new Vector3(x * amount, y * amount, z * amount);
    }

    public Vector3 rotate(Rotation rotation) {
        return rotation.rotate(this);
    }

    public Vector3 rotateX(double angle) {
        return rotate(Rotation.getRotationAroundX(angle));
    }

    public Vector3 rotateY(double angle) {
        return rotate(Rotation.getRotationAroundY(angle));
    }

    public Vector3 rotateZ(double angle) {
        return rotate(Rotation.getRotationAroundZ(angle));
    }
}
