package com.vehicle.meshkit;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class ObjParserTest {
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
    public void scalesVerticesAndFlipsZ() {
        Mesh mesh = ObjParser.parse(OBJ, MTL, 10);

        Vector3 first = mesh.getVertices().get(0);
        assertEquals(10, first.getX(), TOLERANCE);
        assertEquals(20, first.getY(), TOLERANCE);
        assertEquals(-30, first.getZ(), TOLERANCE);
    }

    @Test
    public void putsVerticesInTheGroupTheyFollow() {
        Mesh mesh = ObjParser.parse(OBJ, MTL, 1);

        assertEquals(Arrays.asList("body", "wheel"), mesh.getVertexGroupNames());
        assertEquals(Arrays.asList(0, 1, 2), mesh.getVertexGroup("body").getVertexIndices());
        assertEquals(Arrays.asList(3), mesh.getVertexGroup("wheel").getVertexIndices());
    }

    @Test
    public void countsFaceCornersFromZeroAndIgnoresTextureAndNormal() {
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
    public void givesFacesTheMaterialInUse() {
        Mesh mesh = ObjParser.parse(OBJ, MTL, 1);

        Face painted = mesh.getFaces().get(0);
        assertEquals(0xFF0000, painted.getMaterial().getRgb());
        assertEquals(0, painted.getMaterial().getTransparency());
        assertEquals("paint", painted.getMaterial().getName());

        Face glass = mesh.getFaces().get(1);
        assertEquals(0x0000FF, glass.getMaterial().getRgb());
        assertEquals(128, glass.getMaterial().getTransparency());
        assertEquals("glass", glass.getMaterial().getName());
        assertEquals(Arrays.asList(1), mesh.getFaceIndicesWithMaterial("glass"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesMaterialThatIsNotInTheMtl() {
        ObjParser.parse("usemtl chrome", MTL, 1);
    }

    @Test
    public void splitsAFaceWithFourCornersIntoTwoTriangles() {
        String obj = String.join("\n",
            "v 0 0 0",
            "v 1 0 0",
            "v 1 1 0",
            "v 0 1 0",
            "f 1 2 3 4");

        Mesh mesh = ObjParser.parse(obj, "", 1);

        assertEquals(2, mesh.getFaces().size());

        Face first = mesh.getFaces().get(0);
        assertEquals(Arrays.asList(0, 1, 2), Arrays.asList(first.getCornerA(), first.getCornerB(), first.getCornerC()));

        Face second = mesh.getFaces().get(1);
        assertEquals(Arrays.asList(0, 2, 3), Arrays.asList(second.getCornerA(), second.getCornerB(), second.getCornerC()));
    }

    @Test
    public void ignoresACommentAfterAFace() {
        Mesh mesh = ObjParser.parse("v 0 0 0\nv 1 0 0\nv 1 1 0\nf 1 2 3 # roof", "", 1);

        assertEquals(1, mesh.getFaces().size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesAFaceWithTwoCorners() {
        ObjParser.parse("v 0 0 0\nv 1 0 0\nf 1 2", "", 1);
    }

    @Test
    public void ignoresACommentAfterAMaterialName() {
        String mtl = "newmtl paint # red\nKd 1 0 0";
        String obj = "v 0 0 0\nv 1 0 0\nv 1 1 0\nusemtl paint\nf 1 2 3";

        Mesh mesh = ObjParser.parse(obj, mtl, 1);

        assertEquals(0xFF0000, mesh.getFaces().get(0).getMaterial().getRgb());
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesAFaceWithADent() {
        String obj = String.join("\n",
            "v 0 0 0",
            "v 2 0 0",
            "v 0.5 0.5 0",
            "v 0 2 0",
            "f 1 2 3 4");

        ObjParser.parse(obj, "", 1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesAFaceWithADentThatStartsWithThreeCornersInALine() {
        String obj = String.join("\n",
            "v 0 0 0",
            "v 1 0 0",
            "v 2 0 0",
            "v 2 2 0",
            "v 1 0.5 0",
            "v 0 2 0",
            "f 1 2 3 4 5 6");

        ObjParser.parse(obj, "", 1);
    }
}
