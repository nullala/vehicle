package com.vehicle.motion;

import lombok.Getter;

public class CarMotion {
    private static final double TWO_PI = Math.PI * 2.0f;
    private static final double RUN_SPEED = 128 * 2 / 0.6f;
    private static final double MAX_STEER = Math.toRadians(35);
    private static final double FOLLOW_RATE = 2.7;

    @Getter
    private double target;
    @Getter
    private double travelHeading;
    @Getter
    private double bodyYaw;

    public void update(double deltaTime, VelocityTracker playerVelocity, double driftAmount, double maxDriftAngle) {
        boolean moving = playerVelocity.isMoving();

        if (moving) {
            target = playerVelocity.getHeading();
        }

        travelHeading += getAngleDiff(target, travelHeading) * (1 - Math.exp(-deltaTime * FOLLOW_RATE));

        double behind = getAngleDiff(target, travelHeading);
        double grip = Math.min(1, playerVelocity.getSpeed() / RUN_SPEED * 1.3);

        double slide = moving ? clamp(behind * driftAmount, maxDriftAngle) * grip : 0;

        bodyYaw += getAngleDiff(target + slide, bodyYaw) * (1 - Math.exp(-deltaTime * 8));
    }

    private static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }

    public double getSteerAngle() {
        double steer = -getAngleDiff(travelHeading, bodyYaw);
        return clamp(steer, MAX_STEER);
    }

    public int getOrientation() {
        return (int) Math.round(bodyYaw / TWO_PI * 2048) & 2047;
    }

    private static double getAngleDiff(double to, double from) {
        double diff = (to - from) % TWO_PI;

        if (diff > Math.PI) {
            diff -= TWO_PI;
        }

        if (diff < -Math.PI) {
            diff += TWO_PI;
        }

        return diff;
    }
}
