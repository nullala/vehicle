package com.vehicle.meshkit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class Vector3Test {
    private static final float TOLERANCE = 0.0001f;

    private static void assertVector(float x, float y, float z, Vector3 actual) {
        assertEquals(x, actual.getX(), TOLERANCE);
        assertEquals(y, actual.getY(), TOLERANCE);
        assertEquals(z, actual.getZ(), TOLERANCE);
    }

    @Test
    public void rotateXKeepsXAndTurnsYTowardsZ() {
        assertVector(5, 0, 1, new Vector3(5, 1, 0).rotateX(Math.PI / 2));
    }

    @Test
    public void rotateYKeepsYAndTurnsXTowardsZ() {
        assertVector(0, 5, 1, new Vector3(1, 5, 0).rotateY(Math.PI / 2));
    }

    @Test
    public void rotatingKeepsTheLength() {
        Vector3 turned = new Vector3(3, 4, 12).rotateX(0.7).rotateY(-1.9);
        assertEquals(13, turned.length(), TOLERANCE);
    }

    @Test
    public void crossIsAtRightAnglesToBoth() {
        assertVector(0, 0, 1, new Vector3(1, 0, 0).cross(new Vector3(0, 1, 0)));
    }

    @Test
    public void plusMinusMultiplyAndDot() {
        Vector3 a = new Vector3(1, 2, 3);
        Vector3 b = new Vector3(4, 6, 8);

        assertVector(5, 8, 11, a.plus(b));
        assertVector(3, 4, 5, b.minus(a));
        assertVector(2, 4, 6, a.multiply(2));
        assertEquals(40, a.dot(b), TOLERANCE);
    }

    @Test
    public void rotateXByAPositiveAngleLiftsWhatIsAtNegativeZ() {
        assertTrue(new Vector3(0, 0, -1).rotateX(0.1).getY() > 0);
    }
}
