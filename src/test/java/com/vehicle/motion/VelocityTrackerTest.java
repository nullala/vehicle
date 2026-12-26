package com.vehicle.motion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VelocityTrackerTest {
    private static final double TOLERANCE = 0.0001;

    // one client tick is 0.02 seconds, so 10 units a tick is 500 units a second
    private static VelocityTracker moving(int xPerTick, int yPerTick) {
        VelocityTracker velocityTracker = new VelocityTracker();
        for (int tick = 0; tick < 10; tick++) {
            velocityTracker.addPosition(1000 + xPerTick * tick, 1000 + yPerTick * tick);
        }
        return velocityTracker;
    }

    @Test
    public void speedIsDistanceOverTime() {
        assertEquals(500, moving(0, 10).getSpeed(), TOLERANCE);
        assertEquals(250, moving(3, 4).getSpeed(), TOLERANCE);
    }

    @Test
    public void headingIsZeroGoingSouthAndGrowsTowardsWest() {
        assertEquals(0, moving(0, -10).getHeading(), TOLERANCE);
        assertEquals(Math.PI / 2, moving(-10, 0).getHeading(), TOLERANCE);
        assertEquals(-Math.PI / 2, moving(10, 0).getHeading(), TOLERANCE);
        assertEquals(Math.PI, Math.abs(moving(0, 10).getHeading()), TOLERANCE);
    }

    @Test
    public void standingStillIsNotMovingAndKeepsTheLastHeading() {
        // moving(-10, 0) ends at 910, 1000
        VelocityTracker velocityTracker = moving(-10, 0);
        for (int tick = 0; tick < 10; tick++) {
            velocityTracker.addPosition(910, 1000);
        }

        assertFalse(velocityTracker.isMoving());
        assertEquals(0, velocityTracker.getSpeed(), TOLERANCE);
        assertEquals(Math.PI / 2, velocityTracker.getHeading(), TOLERANCE);
    }

    @Test
    public void onePositionIsNotEnoughToMove() {
        VelocityTracker velocityTracker = new VelocityTracker();
        velocityTracker.addPosition(1000, 1000);

        assertFalse(velocityTracker.isMoving());
    }

    @Test
    public void resetForgetsWhereThePlayerWas() {
        VelocityTracker velocityTracker = moving(0, 10);
        assertTrue(velocityTracker.isMoving());

        velocityTracker.reset();
        velocityTracker.addPosition(90000, 90000);

        assertFalse(velocityTracker.isMoving());
        assertEquals(0, velocityTracker.getSpeed(), TOLERANCE);
    }

    @Test
    public void speedIsZeroRightAfterReset() {
        VelocityTracker velocityTracker = moving(0, 10);

        velocityTracker.reset();

        assertEquals(0, velocityTracker.getSpeed(), TOLERANCE);
        assertFalse(velocityTracker.isMoving());
    }

    @Test
    public void teleportIsNotMovement() {
        VelocityTracker velocityTracker = moving(0, 10);

        velocityTracker.addPosition(1000, 9000);

        assertEquals(0, velocityTracker.getSpeed(), TOLERANCE);
        assertFalse(velocityTracker.isMoving());

        velocityTracker.addPosition(1000, 9010);

        assertEquals(500, velocityTracker.getSpeed(), TOLERANCE);
    }

    @Test
    public void accelerationIsZeroAtSteadySpeedAndPositiveWhileSpeedingUp() {
        VelocityTracker velocityTracker = moving(0, 10);
        assertEquals(0, velocityTracker.getAcceleration(), TOLERANCE);

        velocityTracker.addPosition(1000, 1000 + 10 * 9 + 20);
        assertTrue(velocityTracker.getAcceleration() > 0);
    }

    @Test
    public void accelerationIsZeroRightAfterResetAndWhenSpeedComesBack() {
        VelocityTracker velocityTracker = moving(0, 10);

        velocityTracker.reset();
        assertEquals(0, velocityTracker.getAcceleration(), TOLERANCE);

        velocityTracker.addPosition(1000, 1000);
        velocityTracker.addPosition(1000, 1010);
        assertEquals(500, velocityTracker.getSpeed(), TOLERANCE);
        assertEquals(0, velocityTracker.getAcceleration(), TOLERANCE);
    }
}
