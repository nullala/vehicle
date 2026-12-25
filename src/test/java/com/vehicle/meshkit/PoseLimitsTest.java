package com.vehicle.meshkit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PoseLimitsTest
{
	private static final float TOLERANCE = 0.0001f;

	private static Mesh box()
	{
		Mesh mesh = new Mesh();
		mesh.addVertex(-10, 0, -30);
		mesh.addVertex(10, 20, 30);
		return mesh;
	}

	@Test
	public void wrapsTheMeshWithTheMarginOnEverySide()
	{
		PoseLimits limits = PoseLimits.getPoseLimitsAroundMesh(box(), 2);

		assertEquals(-12, limits.getLowestX(), TOLERANCE);
		assertEquals(12, limits.getHighestX(), TOLERANCE);
		assertEquals(-2, limits.getLowestY(), TOLERANCE);
		assertEquals(22, limits.getHighestY(), TOLERANCE);
		assertEquals(-32, limits.getLowestZ(), TOLERANCE);
		assertEquals(32, limits.getHighestZ(), TOLERANCE);
	}

	@Test
	public void sphereOnlyPushesOutTheSidesItSticksThrough()
	{
		PoseLimits limits = PoseLimits.getPoseLimitsAroundMesh(box(), 0)
			.withRoomForSphere(new Vector3(8, 4, 0), 5);

		assertEquals(-10, limits.getLowestX(), TOLERANCE);
		assertEquals(13, limits.getHighestX(), TOLERANCE);
		assertEquals(-1, limits.getLowestY(), TOLERANCE);
		assertEquals(20, limits.getHighestY(), TOLERANCE);
		assertEquals(-30, limits.getLowestZ(), TOLERANCE);
		assertEquals(30, limits.getHighestZ(), TOLERANCE);
	}

	@Test
	public void containsLimitsThatDoNotStickOutOnAnySide()
	{
		PoseLimits limits = new PoseLimits(-10, 10, 0, 20, -30, 30);

		assertTrue(limits.contains(limits));
		assertTrue(limits.contains(new PoseLimits(-5, 5, 1, 19, -29, 29)));
		assertFalse(limits.contains(new PoseLimits(-5, 5, 1, 21, -29, 29)));
		assertFalse(limits.contains(new PoseLimits(-11, 5, 1, 19, -29, 29)));
	}
}
