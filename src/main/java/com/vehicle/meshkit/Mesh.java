package com.vehicle.meshkit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Mesh {
    private static final Vector3 LIGHT_DIRECTION = new Vector3(-0.38f, 0.82f, 0.43f);
    private static final float AMBIENT_BRIGHTNESS = 0.64f;
    private static final float DIRECT_LIGHT_BRIGHTNESS = 0.36f;
    private static final float MIN_NORMAL_LENGTH = 0.001f;

    private final List<Vector3> vertices = new ArrayList<>();
    private final List<Vector3> readOnlyVertices = Collections.unmodifiableList(vertices);

    private final List<Face> faces = new ArrayList<>();
    private final List<Face> readOnlyFaces = Collections.unmodifiableList(faces);

    private final Map<String, VertexGroup> vertexGroupsByName = new LinkedHashMap<>();
    private VertexGroup currentVertexGroup;

    public Mesh() {
        startVertexGroup("");
    }

    public List<Vector3> getVertices() {
        return readOnlyVertices;
    }

    public List<Face> getFaces() {
        return readOnlyFaces;
    }

    public void startVertexGroup(String name) {
        currentVertexGroup = vertexGroupsByName.computeIfAbsent(name, VertexGroup::new);
    }

    public VertexGroup getVertexGroup(String name) {
        if (!vertexGroupsByName.containsKey(name)) {
            throw new IllegalArgumentException("no vertex group named " + name);
        }

        return vertexGroupsByName.get(name);
    }

    public List<String> getVertexGroupNames() {
        List<String> vertexGroupNames = new ArrayList<>();
        for (VertexGroup vertexGroup : vertexGroupsByName.values()) {
            if (!vertexGroup.getVertexIndices().isEmpty()) {
                vertexGroupNames.add(vertexGroup.getName());
            }
        }

        return vertexGroupNames;
    }

    public List<Vector3> getVerticesOfVertexGroup(VertexGroup vertexGroup) {
        List<Vector3> verticesOfVertexGroup = new ArrayList<>();
        for (int vertexIndex : vertexGroup.getVertexIndices()) {
            verticesOfVertexGroup.add(vertices.get(vertexIndex));
        }

        return verticesOfVertexGroup;
    }

    public BoundingBox getBoundingBoxOfVertexGroup(VertexGroup vertexGroup) {
        if (vertexGroup.getVertexIndices().isEmpty()) {
            throw new IllegalArgumentException("empty vertex group " + vertexGroup.getName());
        }

        return BoundingBox.getBoundingBoxAroundPoints(getVerticesOfVertexGroup(vertexGroup));
    }

    public BoundingBox getBoundingBox() {
        return BoundingBox.getBoundingBoxAroundPoints(vertices);
    }

    public void addVertex(float x, float y, float z) {
        vertices.add(new Vector3(x, y, z));

        currentVertexGroup.addVertexIndex(vertices.size() - 1);
    }

    public void addFace(int cornerA, int cornerB, int cornerC, Material material) {
        faces.add(
                new Face(
                        cornerA,
                        cornerB,
                        cornerC,
                        material,
                        calculateBrightness(cornerA, cornerB, cornerC)
                )
        );
    }

    private float calculateBrightness(int cornerA, int cornerB, int cornerC) {
        Vector3 cornerAPosition = vertices.get(cornerA);
        Vector3 edgeFromAToB = vertices.get(cornerB).minus(cornerAPosition);
        Vector3 edgeFromAToC = vertices.get(cornerC).minus(cornerAPosition);

        Vector3 normal = edgeFromAToC.cross(edgeFromAToB);
        float normalLength = normal.length();
        if (normalLength < MIN_NORMAL_LENGTH) {
            return 1f;
        }

        float facingLightFactor = normal.dot(LIGHT_DIRECTION) / normalLength;
        return AMBIENT_BRIGHTNESS + DIRECT_LIGHT_BRIGHTNESS * facingLightFactor;
    }

    public List<Integer> getFaceIndicesWithMaterial(String materialName) {
        List<Integer> faceIndices = new ArrayList<>();
        for (int faceIndex = 0; faceIndex < faces.size(); faceIndex++) {
            if (faces.get(faceIndex).getMaterial().getName().equals(materialName)) {
                faceIndices.add(faceIndex);
            }
        }

        return faceIndices;
    }

    public boolean hasTransparentFace() {
        for (Face face : faces) {
            if (face.getMaterial().getTransparency() != Material.OPAQUE) {
                return true;
            }
        }

        return false;
    }
}
