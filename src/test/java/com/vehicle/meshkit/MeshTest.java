package com.vehicle.meshkit;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class MeshTest
{
	private static final float TOLERANCE = 0.0001f;

	private static Mesh meshWithWheel()
	{
		Mesh mesh = new Mesh();
		mesh.useGroup("wheel");
		mesh.addVertex(10, 0, -5);
		mesh.addVertex(14, 40, 5);
		mesh.addVertex(12, 20, 0);
		return mesh;
	}

	@Test
	public void middleIsHalfwayBetweenTheFurthestVertices()
	{
		Mesh mesh = meshWithWheel();

		Vector3 middle = mesh.getVertexGroupMiddle(mesh.getGroup("wheel"));
		assertEquals(12, middle.getX(), TOLERANCE);
		assertEquals(20, middle.getY(), TOLERANCE);
		assertEquals(0, middle.getZ(), TOLERANCE);
	}

	@Test
	public void sizeIsTheDistanceBetweenTheFurthestVertices()
	{
		Mesh mesh = meshWithWheel();

		Vector3 size = mesh.getVertexGroupSize(mesh.getGroup("wheel"));
		assertEquals(4, size.getX(), TOLERANCE);
		assertEquals(40, size.getY(), TOLERANCE);
		assertEquals(10, size.getZ(), TOLERANCE);
	}

	@Test
	public void sizeDoesNotDependOnHowHighTheGroupSits()
	{
		Mesh mesh = new Mesh();
		mesh.useGroup("wheel");
		mesh.addVertex(0, 100, 0);
		mesh.addVertex(0, 140, 0);

		assertEquals(40, mesh.getVertexGroupSize(mesh.getGroup("wheel")).getY(), TOLERANCE);
	}

	@Test
	public void namesGroupsInTheOrderTheyWereAddedAndSkipsEmptyOnes()
	{
		Mesh mesh = new Mesh();
		mesh.useGroup("wheel");
		mesh.addVertex(0, 0, 0);
		mesh.useGroup("empty");
		mesh.useGroup("body");
		mesh.addVertex(1, 1, 1);

		assertEquals(Arrays.asList("wheel", "body"), mesh.getGroupNames());
	}

	@Test(expected = IllegalArgumentException.class)
	public void refusesGroupThatDoesNotExist()
	{
		new Mesh().getGroup("spoiler");
	}

	@Test(expected = IllegalArgumentException.class)
	public void refusesMiddleOfEmptyGroup()
	{
		Mesh mesh = new Mesh();
		mesh.useGroup("empty");
		mesh.getVertexGroupMiddle(mesh.getGroup("empty"));
	}
}
