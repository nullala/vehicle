package com.vehicle.meshkit;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class ObjParserTest
{
	private static final float TOLERANCE = 0.0001f;

	private static final String MTL = String.join("\n",
		"newmtl paint",
		"Kd 1.0 0.0 0.0",
		"newmtl glass",
		"Kd 0.0 0.0 1.0",
		"d 0.5");

	private static final String OBJ = String.join("\n",
		"o body",
		"v 1 2 3",
		"v 4 5 6",
		"v 7 8 9",
		"usemtl paint",
		"f 1/1/1 2/2/2 3/3/3",
		"o wheel",
		"v 0 0 0",
		"usemtl glass",
		"f 2 3 4");

	@Test
	public void scalesVerticesAndFlipsZ()
	{
		Mesh mesh = ObjParser.parse(OBJ, MTL, 10);

		Vector3 first = mesh.getVertices().get(0);
		assertEquals(10, first.getX(), TOLERANCE);
		assertEquals(20, first.getY(), TOLERANCE);
		assertEquals(-30, first.getZ(), TOLERANCE);
	}

	@Test
	public void putsVerticesInTheGroupTheyFollow()
	{
		Mesh mesh = ObjParser.parse(OBJ, MTL, 1);

		assertEquals(Arrays.asList("body", "wheel"), mesh.getGroupNames());
		assertEquals(Arrays.asList(0, 1, 2), mesh.getGroup("body").getVertexIndices());
		assertEquals(Arrays.asList(3), mesh.getGroup("wheel").getVertexIndices());
	}

	@Test
	public void countsFaceCornersFromZeroAndIgnoresTextureAndNormal()
	{
		Mesh mesh = ObjParser.parse(OBJ, MTL, 1);

		Face first = mesh.getFaces().get(0);
		assertEquals(0, first.getCornerA());
		assertEquals(1, first.getCornerB());
		assertEquals(2, first.getCornerC());

		Face second = mesh.getFaces().get(1);
		assertEquals(1, second.getCornerA());
		assertEquals(2, second.getCornerB());
		assertEquals(3, second.getCornerC());
	}

	@Test
	public void givesFacesTheMaterialInUse()
	{
		Mesh mesh = ObjParser.parse(OBJ, MTL, 1);

		Face painted = mesh.getFaces().get(0);
		assertEquals(0xFF0000, painted.getRgb());
		assertEquals(0, painted.getAlpha());
		assertEquals("paint", painted.getTag());

		Face glass = mesh.getFaces().get(1);
		assertEquals(0x0000FF, glass.getRgb());
		assertEquals(128, glass.getAlpha());
		assertEquals("glass", glass.getTag());
		assertEquals(Arrays.asList(1), mesh.facesWithTag("glass"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void refusesMaterialThatIsNotInTheMtl()
	{
		ObjParser.parse("usemtl chrome", MTL, 1);
	}
}
