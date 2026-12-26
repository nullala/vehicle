package com.vehicle.motion;

final class MotionMath {
    private static final double TWO_PI = 2 * Math.PI;

    private MotionMath() {
    }

    static double lerp(double current, double target, double deltaTime, double followRate) {
        return current + (target - current) * getLerpFactor(deltaTime, followRate);
    }

    private static double getLerpFactor(double deltaTime, double followRate) {
        return 1 - Math.exp(-deltaTime * followRate);
    }

    static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }

    static double getShortestAngleBetween(double from, double to) {
        double angle = (to - from) % TWO_PI;

        if (angle > Math.PI) {
            angle -= TWO_PI;
        }

        if (angle < -Math.PI) {
            angle += TWO_PI;
        }

        return angle;
    }
}
