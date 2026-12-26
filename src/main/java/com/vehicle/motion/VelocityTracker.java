package com.vehicle.motion;

import lombok.Getter;
import net.runelite.api.Constants;
import net.runelite.api.Perspective;

public class VelocityTracker {
    static final double SECONDS_PER_CLIENT_TICK = Constants.CLIENT_TICK_LENGTH / 1000.0;
    private static final int HISTORY_SIZE = 6;

    private static final double MIN_MOVING_SPEED = 40;
    private static final int MIN_TELEPORT_DISTANCE = Perspective.LOCAL_TILE_SIZE;

    private final int[] historyX = new int[HISTORY_SIZE];
    private final int[] historyY = new int[HISTORY_SIZE];
    private int nextSlot = 0;
    private int filledSlots = 0;

    @Getter
    private double speed;

    @Getter
    private double heading;

    @Getter
    private boolean moving = false;

    @Getter
    private double acceleration;

    public void reset() {
        nextSlot = 0;
        filledSlots = 0;
        speed = 0;
        acceleration = 0;
        moving = false;
    }

    private boolean hasMeasuredSpeed() {
        return filledSlots >= 2;
    }

    public void addPosition(int x, int y) {
        if (isTeleport(x, y)) {
            reset();
        }

        boolean hadMeasuredSpeed = hasMeasuredSpeed();
        double previousSpeed = speed;

        historyX[nextSlot] = x;
        historyY[nextSlot] = y;

        nextSlot = (nextSlot + 1) % HISTORY_SIZE;
        filledSlots = Math.min(HISTORY_SIZE, filledSlots + 1);

        if (!hasMeasuredSpeed()) {
            return;
        }

        int oldestSlot = (nextSlot + HISTORY_SIZE - filledSlots) % HISTORY_SIZE;
        double seconds = (filledSlots - 1) * SECONDS_PER_CLIENT_TICK;

        double velocityX = (x - historyX[oldestSlot]) / seconds;
        double velocityY = (y - historyY[oldestSlot]) / seconds;

        speed = Math.hypot(velocityX, velocityY);
        acceleration = hadMeasuredSpeed ? (speed - previousSpeed) / SECONDS_PER_CLIENT_TICK : 0;
        moving = speed > MIN_MOVING_SPEED;
        if (moving) {
            heading = Math.atan2(-velocityX, -velocityY);
        }
    }

    private boolean isTeleport(int x, int y) {
        if (filledSlots == 0) {
            return false;
        }

        int previousSlot = (nextSlot + HISTORY_SIZE - 1) % HISTORY_SIZE;
        return Math.hypot(x - historyX[previousSlot], y - historyY[previousSlot]) >= MIN_TELEPORT_DISTANCE;
    }
}
