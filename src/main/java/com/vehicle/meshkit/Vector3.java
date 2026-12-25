package com.vehicle.meshkit;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Vector3 {
    private float x;
    private float y;
    private float z;

    public Vector3 cross(Vector3 other) {
        // (ax, ay, az)
        // (bx, by, bz)
        // a x b = (ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx)
        return new Vector3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
    }

    public float dot(Vector3 other) {
        // (ax, ay, az)
        // (bx, by, bz)
        // a dot b = ax * bx + ay * by + az * bz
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

    public Vector3 rotateX(double radians) {
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        return new Vector3(x, y * cos - z * sin, y * sin + z * cos);
    }

    public Vector3 rotateY(double radians) {
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        return new Vector3(x * cos - z * sin, y, x * sin + z * cos);
    }
}
