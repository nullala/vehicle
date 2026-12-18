package com.vehicle.motion;

import lombok.Getter;

public class VelocityTracker {
    private static final double CLIENT_TICK = 0.02;
    private static final int HISTORY = 6;

    private static final double MOVING_SPEED = 40;

    private final int[] historyX = new int[HISTORY];
    private final int[] historyY = new int[HISTORY];
    private int next = 0;
    private int count = 0;

    @Getter
    private double speed;
    @Getter
    private double heading;
    @Getter
    private boolean isMoving = false;

    public void reset() {
        next = 0;
        count = 0;
        isMoving = false;
    }

    public void traceMovement(int x, int y) {
        historyX[next] = x;
        historyY[next] = y;

        next = (next + 1) % HISTORY;
        count = Math.min(HISTORY, count + 1);

        if (count < 2) {
            speed = 0;
            isMoving = false;
            return;
        }

        int oldest = (next + HISTORY - count) % HISTORY;
        double seconds = (count - 1) * CLIENT_TICK;

        double velocityX = (x - historyX[oldest]) / seconds;
        double velocityY = (y - historyY[oldest]) / seconds;

        speed = Math.hypot(velocityX, velocityY);
        isMoving = speed > MOVING_SPEED;
        if (isMoving) {
            heading = Math.atan2(-velocityX, -velocityY);
        }
    }
}
