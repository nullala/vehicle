package com.vehicle.motion;

import static com.vehicle.motion.MotionMath.clamp;
import static com.vehicle.motion.MotionMath.getShortestAngleBetween;
import static com.vehicle.motion.MotionMath.lerp;

import lombok.Getter;
import net.runelite.api.Perspective;

public class CarMotion {
    private static final int TILES_PER_GAME_TICK_WHEN_RUNNING = 2;
    private static final float SECONDS_PER_GAME_TICK = 0.6f;
    private static final double RUN_SPEED = TILES_PER_GAME_TICK_WHEN_RUNNING * Perspective.LOCAL_TILE_SIZE / SECONDS_PER_GAME_TICK;
    private static final double FULL_DRIFT_SPEED = RUN_SPEED / 1.3;

    private static final double TRAVEL_HEADING_FOLLOW_RATE = 2.7;
    private static final double CAR_HEADING_FOLLOW_RATE = 8;
    private static final double PITCH_FOLLOW_RATE = 5;

    private static final double MAX_STEER_ANGLE = Math.toRadians(35);
    private static final double ROLL_ANGLE_PER_SLIDE_ANGLE = 0.3;
    private static final double PITCH_ANGLE_PER_ACCELERATION = 0.00006;

    private static final int ORIENTATION_UNITS_PER_TURN = 2048;

    @Getter
    private double playerHeading;
    @Getter
    private double travelHeading;
    @Getter
    private double carHeading;
    @Getter
    private double pitchAngle;

    public void update(double deltaTime, VelocityTracker playerVelocityTracker, double driftAmount, double maxDriftAngle) {
        updateHeadings(deltaTime, playerVelocityTracker, driftAmount, maxDriftAngle);

        if (!Double.isFinite(playerHeading + travelHeading + carHeading + pitchAngle)) {
            reset();
        }
    }

    public void reset() {
        playerHeading = 0;
        travelHeading = 0;
        carHeading = 0;
        pitchAngle = 0;
    }

    public void updatePitchOnClientTick(double acceleration) {
        double targetPitchAngle = acceleration * PITCH_ANGLE_PER_ACCELERATION;
        pitchAngle = lerp(pitchAngle, targetPitchAngle, VelocityTracker.SECONDS_PER_CLIENT_TICK, PITCH_FOLLOW_RATE);
    }

    private void updateHeadings(double deltaTime, VelocityTracker playerVelocityTracker, double driftAmount, double maxDriftAngle) {
        if (playerVelocityTracker.isMoving()) {
            playerHeading = carHeading + getShortestAngleBetween(carHeading, playerVelocityTracker.getHeading());
        }

        travelHeading = lerp(travelHeading, playerHeading, deltaTime, TRAVEL_HEADING_FOLLOW_RATE);

        double driftAngle = getDriftAngle(playerVelocityTracker, driftAmount, maxDriftAngle);
        carHeading = lerp(carHeading, playerHeading + driftAngle, deltaTime, CAR_HEADING_FOLLOW_RATE);
    }

    private double getDriftAngle(VelocityTracker playerVelocityTracker, double driftAmount, double maxDriftAngle) {
        if (!playerVelocityTracker.isMoving()) {
            return 0;
        }

        double remainingTurnAngle = playerHeading - travelHeading;
        double speedDriftFactor = Math.min(1, playerVelocityTracker.getSpeed() / FULL_DRIFT_SPEED);

        return clamp(remainingTurnAngle * driftAmount, maxDriftAngle) * speedDriftFactor;
    }

    public double getSteerAngle() {
        return clamp(getSlideAngle(), MAX_STEER_ANGLE);
    }

    public double getRollAngle() {
        return getSlideAngle() * ROLL_ANGLE_PER_SLIDE_ANGLE;
    }

    private double getSlideAngle() {
        return carHeading - travelHeading;
    }

    public int getGameOrientation() {
        int orientation = (int) Math.round(carHeading / (2 * Math.PI) * ORIENTATION_UNITS_PER_TURN);
        return Math.floorMod(orientation, ORIENTATION_UNITS_PER_TURN);
    }
}
