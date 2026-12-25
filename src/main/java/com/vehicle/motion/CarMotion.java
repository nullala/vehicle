package com.vehicle.motion;

import lombok.Getter;

public class CarMotion {
    private static final double TWO_PI = Math.PI * 2.0f;
    private static final double RUN_SPEED = 128 * 2 / 0.6f;
    private static final double MAX_STEER = Math.toRadians(35);
    private static final double ROLL_SHARE_OF_SLIDE = 0.3;
    private static final double TRAVEL_FOLLOW_RATE = 2.7;
    private static final double YAW_FOLLOW_RATE = 8;
    private static final double SPEED_OF_FULL_DRIFT = RUN_SPEED / 1.3;
    private static final double PITCH_PER_ACCELERATION = 0.00006;
    private static final double PITCH_FOLLOW_RATE = 5;

    private static final int GAME_ANGLE_UNITS_PER_TURN = 2048;
    private static final int GAME_ANGLE_MASK = GAME_ANGLE_UNITS_PER_TURN - 1;

    @Getter
    private double target;
    @Getter
    private double travelHeading;
    @Getter
    private double bodyYaw;
    @Getter
    private double pitchAngle;

    private double prevSpeed;

    public void update(double deltaTime, VelocityTracker playerVelocity, double driftAmount, double maxDriftAngle) {
        if (deltaTime > 0) {
            double acceleration = (playerVelocity.getSpeed() - prevSpeed) / deltaTime;
            double targetPitch = -acceleration * PITCH_PER_ACCELERATION;

            pitchAngle += (targetPitch - pitchAngle) * (1 - Math.exp(-deltaTime * PITCH_FOLLOW_RATE));
        }

        prevSpeed = playerVelocity.getSpeed();

        boolean moving = playerVelocity.isMoving();

        if (moving) {
            target = playerVelocity.getHeading();
        }

        travelHeading += getAngleDiff(target, travelHeading) * (1 - Math.exp(-deltaTime * TRAVEL_FOLLOW_RATE));

        double behind = getAngleDiff(target, travelHeading);
        double driftStrength = Math.min(1, playerVelocity.getSpeed() / SPEED_OF_FULL_DRIFT);

        double slide = moving ? clamp(behind * driftAmount, maxDriftAngle) * driftStrength : 0;

        bodyYaw += getAngleDiff(target + slide, bodyYaw) * (1 - Math.exp(-deltaTime * YAW_FOLLOW_RATE));

        if (!Double.isFinite(target + travelHeading + bodyYaw + pitchAngle)) {
            reset();
        }
    }

    private void reset() {
        target = 0;
        travelHeading = 0;
        bodyYaw = 0;
        pitchAngle = 0;
        prevSpeed = 0;
    }

    private static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }

    public double getSteerAngle() {
        double steer = -getAngleDiff(travelHeading, bodyYaw);
        return clamp(steer, MAX_STEER);
    }

    public double getRollAngle() {
        return -getAngleDiff(travelHeading, bodyYaw) * ROLL_SHARE_OF_SLIDE;
    }

    public int getOrientation() {
        return (int) Math.round(bodyYaw / TWO_PI * GAME_ANGLE_UNITS_PER_TURN) & GAME_ANGLE_MASK;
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
