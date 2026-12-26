package com.vehicle.meshkit;

public final class Rotation {
    private enum Axis {
        X,
        Y,
        Z
    }

    private final Axis axis;
    private final float cos;
    private final float sin;

    private Rotation(Axis axis, double angle) {
        this.axis = axis;
        this.cos = (float) Math.cos(angle);
        this.sin = (float) Math.sin(angle);
    }

    public static Rotation getRotationAroundX(double angle) {
        return new Rotation(Axis.X, angle);
    }

    public static Rotation getRotationAroundY(double angle) {
        return new Rotation(Axis.Y, angle);
    }

    public static Rotation getRotationAroundZ(double angle) {
        return new Rotation(Axis.Z, angle);
    }

    Vector3 rotate(Vector3 vector) {
        float x = vector.getX();
        float y = vector.getY();
        float z = vector.getZ();

        switch (axis) {
            case X:
                return new Vector3(x, y * cos - z * sin, y * sin + z * cos);
            case Y:
                return new Vector3(x * cos - z * sin, y, x * sin + z * cos);
            case Z:
                return new Vector3(x * cos - y * sin, x * sin + y * cos, z);
            default:
                throw new IllegalStateException("unknown axis " + axis);
        }
    }
}
