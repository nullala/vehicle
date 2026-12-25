package com.vehicle.motion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CarMotionTest
{
	private static final double TOLERANCE = 0.001;
	private static final double FRAME = 0.02;
	private static final double NO_DRIFT = 0;
	private static final double MAX_DRIFT = Math.toRadians(40);
	private static final double MAX_STEER = Math.toRadians(35);

	private static final double SOUTH = 0;
	private static final double WEST = Math.PI / 2;

	// far faster than running, so drift is never held back by speed
	private static VelocityTracker heading(double radians)
	{
		VelocityTracker tracker = new VelocityTracker();
		for (int tick = 0; tick < 10; tick++)
		{
			int x = (int) Math.round(-Math.sin(radians) * 1000 * tick);
			int y = (int) Math.round(-Math.cos(radians) * 1000 * tick);
			tracker.addPosition(x, y);
		}
		return tracker;
	}

	private static VelocityTracker stopped()
	{
		VelocityTracker tracker = new VelocityTracker();
		for (int tick = 0; tick < 10; tick++)
		{
			tracker.addPosition(0, 0);
		}
		return tracker;
	}

	private static void run(CarMotion motion, VelocityTracker tracker, double drift, double seconds)
	{
		for (double time = 0; time < seconds; time += FRAME)
		{
			motion.update(FRAME, tracker, drift, MAX_DRIFT);
		}
	}

	@Test
	public void orientationCountsGameAngleUnitsFromSouth()
	{
		assertEquals(0, settledOrientation(SOUTH));
		assertEquals(512, settledOrientation(WEST));
		assertEquals(1024, settledOrientation(Math.PI));
		assertEquals(1536, settledOrientation(-Math.PI / 2));
	}

	private static int settledOrientation(double radians)
	{
		CarMotion motion = new CarMotion();
		run(motion, heading(radians), NO_DRIFT, 10);
		return motion.getOrientation();
	}

	@Test
	public void withoutDriftTheBodySettlesOnTheHeadingWithStraightWheels()
	{
		CarMotion motion = new CarMotion();
		run(motion, heading(WEST), NO_DRIFT, 10);

		assertEquals(WEST, motion.getBodyYaw(), TOLERANCE);
		assertEquals(WEST, motion.getTravelHeading(), TOLERANCE);
		assertEquals(0, motion.getSteerAngle(), TOLERANCE);
	}

	@Test
	public void turnsTheShortWayAcrossNorth()
	{
		CarMotion motion = new CarMotion();
		run(motion, heading(3.0), NO_DRIFT, 10);
		double before = motion.getBodyYaw();

		// from just west of north to just east of north: the short way is on through north
		motion.update(FRAME, heading(-3.0), NO_DRIFT, MAX_DRIFT);

		assertTrue(motion.getBodyYaw() > before);
	}

	@Test
	public void sameTurnWhateverTheFrameRate()
	{
		CarMotion oneLongFrame = new CarMotion();
		oneLongFrame.update(0.1, heading(WEST), NO_DRIFT, MAX_DRIFT);

		CarMotion tenShortFrames = new CarMotion();
		for (int frame = 0; frame < 10; frame++)
		{
			tenShortFrames.update(0.01, heading(WEST), NO_DRIFT, MAX_DRIFT);
		}

		assertEquals(oneLongFrame.getBodyYaw(), tenShortFrames.getBodyYaw(), 0.000001);
		assertEquals(oneLongFrame.getTravelHeading(), tenShortFrames.getTravelHeading(), 0.000001);
	}

	@Test
	public void driftSwingsTheBodyPastTheHeadingButNotPastTheLimit()
	{
		CarMotion motion = new CarMotion();
		VelocityTracker west = heading(WEST);

		double furthest = 0;
		double hardestSteer = 0;
		for (double time = 0; time < 3; time += FRAME)
		{
			motion.update(FRAME, west, 1, MAX_DRIFT);
			furthest = Math.max(furthest, motion.getBodyYaw());
			hardestSteer = Math.max(hardestSteer, Math.abs(motion.getSteerAngle()));
		}

		assertTrue(furthest > WEST + Math.toRadians(5));
		assertTrue(furthest <= WEST + MAX_DRIFT + TOLERANCE);
		assertTrue(hardestSteer <= MAX_STEER + TOLERANCE);
	}

	@Test
	public void driftEndsOnceTheCarIsGoingStraight()
	{
		CarMotion motion = new CarMotion();
		run(motion, heading(WEST), 1, 20);

		assertEquals(WEST, motion.getBodyYaw(), TOLERANCE);
		assertEquals(0, motion.getSteerAngle(), TOLERANCE);
	}

	@Test
	public void keepsFacingTheSameWayAfterStopping()
	{
		CarMotion motion = new CarMotion();
		run(motion, heading(WEST), NO_DRIFT, 10);
		run(motion, stopped(), 1, 10);

		assertEquals(WEST, motion.getBodyYaw(), TOLERANCE);
		assertEquals(512, motion.getOrientation());
	}

	@Test
	public void startsAgainAfterAFrameThatIsNotANumber()
	{
		CarMotion motion = new CarMotion();
		run(motion, heading(WEST), 1, 1);

		motion.update(Double.NaN, heading(WEST), 1, MAX_DRIFT);

		assertEquals(0, motion.getBodyYaw(), TOLERANCE);
		assertEquals(0, motion.getTravelHeading(), TOLERANCE);
		assertEquals(0, motion.getPitchAngle(), TOLERANCE);

		run(motion, heading(WEST), NO_DRIFT, 10);

		assertEquals(WEST, motion.getBodyYaw(), TOLERANCE);
	}
}
