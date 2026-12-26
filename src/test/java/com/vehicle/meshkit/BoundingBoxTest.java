package com.vehicle.meshkit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class BoundingBoxTest {
    private static final float TOLERANCE = 0.0001f;

    private static Mesh boxShapedMesh() {
        Mesh mesh = new Mesh();
        mesh.addVertex(-10, 0, -30);
        mesh.addVertex(10, 20, 30);
        return mesh;
    }

    @Test
    public void wrapsTheMeshWithTheMarginOnEverySide() {
        BoundingBox boundingBox = boxShapedMesh().getBoundingBox().getBoundingBoxWithMargin(2);

        assertEquals(-12, boundingBox.getLowestX(), TOLERANCE);
        assertEquals(12, boundingBox.getHighestX(), TOLERANCE);
        assertEquals(-2, boundingBox.getLowestY(), TOLERANCE);
        assertEquals(22, boundingBox.getHighestY(), TOLERANCE);
        assertEquals(-32, boundingBox.getLowestZ(), TOLERANCE);
        assertEquals(32, boundingBox.getHighestZ(), TOLERANCE);
    }

    @Test
    public void sphereOnlyPushesOutTheSidesItSticksThrough() {
        BoundingBox boundingBox = boxShapedMesh().getBoundingBox()
            .getBoundingBoxIncludingSphere(new Vector3(8, 4, 0), 5);

        assertEquals(-10, boundingBox.getLowestX(), TOLERANCE);
        assertEquals(13, boundingBox.getHighestX(), TOLERANCE);
        assertEquals(-1, boundingBox.getLowestY(), TOLERANCE);
        assertEquals(20, boundingBox.getHighestY(), TOLERANCE);
        assertEquals(-30, boundingBox.getLowestZ(), TOLERANCE);
        assertEquals(30, boundingBox.getHighestZ(), TOLERANCE);
    }

    @Test
    public void containsBoundingBoxThatDoesNotStickOutOnAnySide() {
        BoundingBox boundingBox = new BoundingBox(-10, 10, 0, 20, -30, 30);

        assertTrue(boundingBox.contains(boundingBox));
        assertTrue(boundingBox.contains(new BoundingBox(-5, 5, 1, 19, -29, 29)));
        assertFalse(boundingBox.contains(new BoundingBox(-5, 5, 1, 21, -29, 29)));
        assertFalse(boundingBox.contains(new BoundingBox(-11, 5, 1, 19, -29, 29)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesToWrapNoPoints() {
        BoundingBox.getBoundingBoxAroundPoints(List.of());
    }
}
