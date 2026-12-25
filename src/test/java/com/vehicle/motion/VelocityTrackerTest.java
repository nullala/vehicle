package com.vehicle.motion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VelocityTrackerTest
{
	private static final double TOLERANCE = 0.0001;

	// one client tick is 0.02 seconds, so 10 units a tick is 500 units a second
	private static VelocityTracker moving(int xPerTick, int yPerTick)
	{
		VelocityTracker tracker = new VelocityTracker();
		for (int tick = 0; tick < 10; tick++)
		{
			tracker.traceMovement(1000 + xPerTick * tick, 1000 + yPerTick * tick);
		}
		return tracker;
	}

	@Test
	public void speedIsDistanceOverTime()
	{
		assertEquals(500, moving(0, 10).getSpeed(), TOLERANCE);
		assertEquals(250, moving(3, 4).getSpeed(), TOLERANCE);
	}

	@Test
	public void headingIsZeroGoingSouthAndGrowsTowardsWest()
	{
		assertEquals(0, moving(0, -10).getHeading(), TOLERANCE);
		assertEquals(Math.PI / 2, moving(-10, 0).getHeading(), TOLERANCE);
		assertEquals(-Math.PI / 2, moving(10, 0).getHeading(), TOLERANCE);
		assertEquals(Math.PI, Math.abs(moving(0, 10).getHeading()), TOLERANCE);
	}

	@Test
	public void standingStillIsNotMovingAndKeepsTheLastHeading()
	{
		// moving(-10, 0) ends at 910, 1000
		VelocityTracker tracker = moving(-10, 0);
		for (int tick = 0; tick < 10; tick++)
		{
			tracker.traceMovement(910, 1000);
		}

		assertFalse(tracker.isMoving());
		assertEquals(0, tracker.getSpeed(), TOLERANCE);
		assertEquals(Math.PI / 2, tracker.getHeading(), TOLERANCE);
	}

	@Test
	public void onePositionIsNotEnoughToMove()
	{
		VelocityTracker tracker = new VelocityTracker();
		tracker.traceMovement(1000, 1000);

		assertFalse(tracker.isMoving());
	}

	@Test
	public void resetForgetsWhereThePlayerWas()
	{
		VelocityTracker tracker = moving(0, 10);
		assertTrue(tracker.isMoving());

		tracker.reset();
		tracker.traceMovement(90000, 90000);

		assertFalse(tracker.isMoving());
		assertEquals(0, tracker.getSpeed(), TOLERANCE);
	}
}
