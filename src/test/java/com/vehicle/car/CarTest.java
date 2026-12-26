package com.vehicle.car;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.vehicle.meshkit.Face;
import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.ObjParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class CarTest {
    private static final float GAME_UNITS_PER_METER = 78f;

    private static final List<String> REQUIRED_PARTS = List.of(
        "body", "headlight", "steering_wheel", "wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr");

    @Test
    public void bundledCarModelContainsAllRequiredParts() throws IOException {
        Mesh mesh = ObjParser.parse(readResource("ae86.obj"), readResource("ae86.mtl"), GAME_UNITS_PER_METER);

        Map<String, Integer> faceCountByPart = countFacesByPart(mesh);
        for (String part : REQUIRED_PARTS) {
            assertTrue("part without faces: " + part, faceCountByPart.getOrDefault(part, 0) > 0);
        }

        Car car = new Car(mesh);

        assertTrue(car.getPoseBoundingBox().contains(mesh.getBoundingBox()));
    }

    private static Map<String, Integer> countFacesByPart(Mesh mesh) {
        Map<Integer, String> partByVertexIndex = new HashMap<>();
        for (String part : mesh.getVertexGroupNames()) {
            for (int vertexIndex : mesh.getVertexGroup(part).getVertexIndices()) {
                partByVertexIndex.put(vertexIndex, part);
            }
        }

        Map<String, Integer> faceCountByPart = new HashMap<>();
        for (Face face : mesh.getFaces()) {
            String part = partByVertexIndex.get(face.getCornerA());
            assertEquals("face joins two parts", part, partByVertexIndex.get(face.getCornerB()));
            assertEquals("face joins two parts", part, partByVertexIndex.get(face.getCornerC()));

            faceCountByPart.merge(part, 1, Integer::sum);
        }

        return faceCountByPart;
    }

    private static String readResource(String name) throws IOException {
        try (InputStream in = CarTest.class.getResourceAsStream("/com/vehicle/" + name)) {
            assertNotNull(name + " not found", in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
