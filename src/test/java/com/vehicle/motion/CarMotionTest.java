package com.vehicle.motion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CarMotionTest {
    private static final double TOLERANCE = 0.001;
    private static final double FRAME = 0.02;
    private static final double NO_DRIFT = 0;
    private static final double MAX_DRIFT = Math.toRadians(40);
    private static final double MAX_STEER = Math.toRadians(35);

    private static final double SOUTH = 0;
    private static final double WEST = Math.PI / 2;

    // far faster than running, so drift is never held back by speed
    private static VelocityTracker heading(double radians) {
        VelocityTracker velocityTracker = new VelocityTracker();
        for (int tick = 0; tick < 10; tick++) {
            int x = (int) Math.round(-Math.sin(radians) * 100 * tick);
            int y = (int) Math.round(-Math.cos(radians) * 100 * tick);
            velocityTracker.addPosition(x, y);
        }
        return velocityTracker;
    }

    private static VelocityTracker stopped() {
        VelocityTracker velocityTracker = new VelocityTracker();
        for (int tick = 0; tick < 10; tick++) {
            velocityTracker.addPosition(0, 0);
        }
        return velocityTracker;
    }

    private static void run(CarMotion carMotion, VelocityTracker velocityTracker, double drift, double seconds) {
        for (double time = 0; time < seconds; time += FRAME) {
            carMotion.update(FRAME, velocityTracker, drift, MAX_DRIFT);
        }
    }

    @Test
    public void orientationCountsGameAngleUnitsFromSouth() {
        assertEquals(0, settledOrientation(SOUTH));
        assertEquals(512, settledOrientation(WEST));
        assertEquals(1024, settledOrientation(Math.PI));
        assertEquals(1536, settledOrientation(-Math.PI / 2));
    }

    private static int settledOrientation(double radians) {
        CarMotion carMotion = new CarMotion();
        run(carMotion, heading(radians), NO_DRIFT, 10);
        return carMotion.getGameOrientation();
    }

    @Test
    public void withoutDriftTheBodySettlesOnTheHeadingWithStraightWheels() {
        CarMotion carMotion = new CarMotion();
        run(carMotion, heading(WEST), NO_DRIFT, 10);

        assertEquals(WEST, carMotion.getCarHeading(), TOLERANCE);
        assertEquals(WEST, carMotion.getTravelHeading(), TOLERANCE);
        assertEquals(0, carMotion.getSteerAngle(), TOLERANCE);
    }

    @Test
    public void turnsTheShortWayAcrossNorth() {
        CarMotion carMotion = new CarMotion();
        run(carMotion, heading(3.0), NO_DRIFT, 10);
        double before = carMotion.getCarHeading();

        // from just west of north to just east of north: the short way is on through north
        carMotion.update(FRAME, heading(-3.0), NO_DRIFT, MAX_DRIFT);

        assertTrue(carMotion.getCarHeading() > before);
    }

    @Test
    public void sameTurnWhateverTheFrameRate() {
        CarMotion oneLongFrame = new CarMotion();
        oneLongFrame.update(0.1, heading(WEST), NO_DRIFT, MAX_DRIFT);

        CarMotion tenShortFrames = new CarMotion();
        for (int frame = 0; frame < 10; frame++) {
            tenShortFrames.update(0.01, heading(WEST), NO_DRIFT, MAX_DRIFT);
        }

        assertEquals(oneLongFrame.getCarHeading(), tenShortFrames.getCarHeading(), 0.000001);
        assertEquals(oneLongFrame.getTravelHeading(), tenShortFrames.getTravelHeading(), 0.000001);
    }

    @Test
    public void driftSwingsTheBodyPastTheHeadingButNotPastTheLimit() {
        CarMotion carMotion = new CarMotion();
        VelocityTracker west = heading(WEST);

        double furthest = 0;
        double hardestSteer = 0;
        for (double time = 0; time < 3; time += FRAME) {
            carMotion.update(FRAME, west, 1, MAX_DRIFT);
            furthest = Math.max(furthest, carMotion.getCarHeading());
            hardestSteer = Math.max(hardestSteer, Math.abs(carMotion.getSteerAngle()));
        }

        assertTrue(furthest > WEST + Math.toRadians(5));
        assertTrue(furthest <= WEST + MAX_DRIFT + TOLERANCE);
        assertTrue(hardestSteer <= MAX_STEER + TOLERANCE);
    }

    @Test
    public void driftEndsOnceTheCarIsGoingStraight() {
        CarMotion carMotion = new CarMotion();
        run(carMotion, heading(WEST), 1, 20);

        assertEquals(WEST, carMotion.getCarHeading(), TOLERANCE);
        assertEquals(0, carMotion.getSteerAngle(), TOLERANCE);
    }

    @Test
    public void keepsFacingTheSameWayAfterStopping() {
        CarMotion carMotion = new CarMotion();
        run(carMotion, heading(WEST), NO_DRIFT, 10);
        run(carMotion, stopped(), 1, 10);

        assertEquals(WEST, carMotion.getCarHeading(), TOLERANCE);
        assertEquals(512, carMotion.getGameOrientation());
    }

    @Test
    public void startsAgainAfterAFrameThatIsNotANumber() {
        CarMotion carMotion = new CarMotion();
        run(carMotion, heading(WEST), 1, 1);

        carMotion.update(Double.NaN, heading(WEST), 1, MAX_DRIFT);

        assertEquals(0, carMotion.getCarHeading(), TOLERANCE);
        assertEquals(0, carMotion.getTravelHeading(), TOLERANCE);
        assertEquals(0, carMotion.getPitchAngle(), TOLERANCE);

        run(carMotion, heading(WEST), NO_DRIFT, 10);

        assertEquals(WEST, carMotion.getCarHeading(), TOLERANCE);
    }

    @Test
    public void steeringKeepsItsSideAllThroughAFullSpeedUTurn() {
        CarMotion carMotion = new CarMotion();
        run(carMotion, heading(SOUTH), 1, 5);

        VelocityTracker north = heading(Math.PI);
        double firstSide = 0;
        for (double time = 0; time < 5; time += FRAME) {
            carMotion.update(FRAME, north, 1, MAX_DRIFT);

            double steerAngle = carMotion.getSteerAngle();
            if (Math.abs(steerAngle) < Math.toRadians(1)) {
                continue;
            }

            if (firstSide == 0) {
                firstSide = Math.signum(steerAngle);
            }

            assertEquals("steering side at " + time + " seconds", firstSide, Math.signum(steerAngle), 0);
        }

        assertEquals(Math.PI, Math.abs(getShortestAngle(carMotion.getCarHeading())), TOLERANCE);
    }

    private static double getShortestAngle(double angle) {
        return Math.IEEEremainder(angle, 2 * Math.PI);
    }

    @Test
    public void pitchIsPositiveWhileSpeedingUpAndNegativeWhileSlowingDown() {
        CarMotion carMotion = new CarMotion();
        VelocityTracker velocityTracker = new VelocityTracker();
        int[] position = {5000, 5000};
        drive(carMotion, velocityTracker, position, 0, 0, 50);

        drive(carMotion, velocityTracker, position, 0, -8, 3);
        assertTrue(carMotion.getPitchAngle() > 0);

        drive(carMotion, velocityTracker, position, 0, -8, 200);
        drive(carMotion, velocityTracker, position, 0, 0, 3);
        assertTrue(carMotion.getPitchAngle() < 0);
    }

    @Test
    public void carTurnsTheShortWayThroughTurnsThatFollowEachOther() {
        assertCarTurnsTheShortWayAfterAUTurn(-8);
        assertCarTurnsTheShortWayAfterAUTurn(8);
    }

    private static void assertCarTurnsTheShortWayAfterAUTurn(int thirdTurnXPerTick) {
        CarMotion carMotion = new CarMotion();
        VelocityTracker velocityTracker = new VelocityTracker();
        int[] position = {5000, 5000};

        drive(carMotion, velocityTracker, position, 0, -8, 16);
        drive(carMotion, velocityTracker, position, 0, 8, 16);

        assertCarTurnsTheShortWay(carMotion, velocityTracker, position, thirdTurnXPerTick, -8, 16);
    }

    @Test
    public void carTurnsTheShortWayWhenThePlayerTurnsStraightBack() {
        assertCarTurnsTheShortWayWhenTurningStraightBackAfterComingFrom(-8);
        assertCarTurnsTheShortWayWhenTurningStraightBackAfterComingFrom(8);
    }

    private static void assertCarTurnsTheShortWayWhenTurningStraightBackAfterComingFrom(int firstTurnXPerTick) {
        CarMotion carMotion = new CarMotion();
        VelocityTracker velocityTracker = new VelocityTracker();
        int[] position = {5000, 5000};

        drive(carMotion, velocityTracker, position, firstTurnXPerTick, 8, 16);
        drive(carMotion, velocityTracker, position, 0, -8, 16);

        assertCarTurnsTheShortWay(carMotion, velocityTracker, position, 0, 8, 16);
    }

    private static void assertCarTurnsTheShortWay(
        CarMotion carMotion, VelocityTracker velocityTracker, int[] position, int xPerTick, int yPerTick, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            double carHeadingBefore = carMotion.getCarHeading();
            drive(carMotion, velocityTracker, position, xPerTick, yPerTick, 1);

            double shortestTurn = getShortestAngle(velocityTracker.getHeading() - carHeadingBefore);
            double actualTurn = carMotion.getCarHeading() - carHeadingBefore;
            boolean shortWayIsClear = Math.abs(shortestTurn) > Math.toRadians(1) && Math.abs(shortestTurn) < Math.toRadians(170);
            if (velocityTracker.isMoving() && shortWayIsClear) {
                assertEquals("x per tick " + xPerTick + ", turn side at tick " + tick,
                    Math.signum(shortestTurn), Math.signum(actualTurn), 0);
            }
        }
    }

    @Test
    public void teleportIsNotBrakingHoweverManyClientTicksPassBeforeTheNextFrame() {
        for (int clientTicksBeforeNextFrame = 1; clientTicksBeforeNextFrame <= 3; clientTicksBeforeNextFrame++) {
            CarMotion carMotion = new CarMotion();
            VelocityTracker velocityTracker = new VelocityTracker();
            int[] position = {5000, 5000};
            drive(carMotion, velocityTracker, position, 0, -8, 200);

            for (int tick = 0; tick < clientTicksBeforeNextFrame; tick++) {
                velocityTracker.addPosition(90000, 90000);
            }
            carMotion.update(FRAME, velocityTracker, NO_DRIFT, MAX_DRIFT);

            assertEquals(clientTicksBeforeNextFrame + " client ticks", 0, carMotion.getPitchAngle(), TOLERANCE);
        }
    }

    @Test
    public void forgettingWhereThePlayerWasIsNotBraking() {
        CarMotion carMotion = new CarMotion();
        VelocityTracker velocityTracker = new VelocityTracker();
        int[] position = {5000, 5000};
        drive(carMotion, velocityTracker, position, 0, -8, 200);

        velocityTracker.reset();
        carMotion.update(FRAME, velocityTracker, NO_DRIFT, MAX_DRIFT);
        assertEquals(0, carMotion.getPitchAngle(), TOLERANCE);

        drive(carMotion, velocityTracker, position, 0, -8, 3);
        assertEquals(0, carMotion.getPitchAngle(), TOLERANCE);
    }

    private static void drive(CarMotion carMotion, VelocityTracker velocityTracker, int[] position, int xPerTick, int yPerTick, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            position[0] += xPerTick;
            position[1] += yPerTick;
            velocityTracker.addPosition(position[0], position[1]);
            carMotion.updatePitchOnClientTick(velocityTracker.getAcceleration());
            carMotion.update(FRAME, velocityTracker, NO_DRIFT, MAX_DRIFT);
        }
    }

    @Test
    public void nearlyTheSameDriftWhateverTheFrameRate() {
        CarMotion fiftyFramesPerSecond = new CarMotion();
        for (int frame = 0; frame < 25; frame++) {
            fiftyFramesPerSecond.update(0.02, heading(WEST), 1, MAX_DRIFT);
        }

        CarMotion twoHundredFramesPerSecond = new CarMotion();
        for (int frame = 0; frame < 100; frame++) {
            twoHundredFramesPerSecond.update(0.005, heading(WEST), 1, MAX_DRIFT);
        }

        assertEquals(fiftyFramesPerSecond.getCarHeading(), twoHundredFramesPerSecond.getCarHeading(), Math.toRadians(1));
    }

    @Test
    public void carTurnsTheShortWayAfterAShortMoveTheOtherWay() {
        for (int ticksNorth = 1; ticksNorth <= 12; ticksNorth++) {
            for (int xPerTick : new int[]{-8, 8}) {
                CarMotion carMotion = new CarMotion();
                VelocityTracker velocityTracker = new VelocityTracker();
                int[] position = {5000, 5000};

                drive(carMotion, velocityTracker, position, 0, 8, ticksNorth);

                assertCarTurnsTheShortWay(carMotion, velocityTracker, position, xPerTick, -8, 200);
            }
        }
    }

    @Test
    public void carDoesNotGoAlmostAllTheWayRoundAfterTwoTicksNorthThenSouthEast() {
        CarMotion carMotion = new CarMotion();
        VelocityTracker velocityTracker = new VelocityTracker();
        int[] position = {5000, 5000};

        drive(carMotion, velocityTracker, position, 0, 8, 2);
        double carHeadingBefore = carMotion.getCarHeading();
        drive(carMotion, velocityTracker, position, 8, -8, 200);

        double totalTurn = Math.abs(carMotion.getCarHeading() - carHeadingBefore);
        assertTrue("turned " + Math.toDegrees(totalTurn), totalTurn < Math.PI);
    }

    @Test
    public void pitchIsTheSameHoweverManyClientTicksPassBetweenFrames() {
        double pitchWithAFrameEveryTick = getPitchPartWayThroughAUTurn(1);

        assertTrue(Math.abs(pitchWithAFrameEveryTick) > Math.toRadians(0.5));
        assertEquals(pitchWithAFrameEveryTick, getPitchPartWayThroughAUTurn(2), TOLERANCE);
        assertEquals(pitchWithAFrameEveryTick, getPitchPartWayThroughAUTurn(4), TOLERANCE);
    }

    private static double getPitchPartWayThroughAUTurn(int clientTicksPerFrame) {
        CarMotion carMotion = new CarMotion();
        VelocityTracker velocityTracker = new VelocityTracker();
        int y = 5000;

        for (int tick = 0; tick < 208; tick++) {
            y += tick < 200 ? -8 : 8;
            velocityTracker.addPosition(5000, y);
            carMotion.updatePitchOnClientTick(velocityTracker.getAcceleration());

            boolean isFrame = (tick + 1) % clientTicksPerFrame == 0;
            if (isFrame) {
                carMotion.update(FRAME * clientTicksPerFrame, velocityTracker, NO_DRIFT, MAX_DRIFT);
            }
        }

        return carMotion.getPitchAngle();
    }
}
