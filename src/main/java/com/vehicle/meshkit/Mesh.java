package com.vehicle.meshkit;

import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Mesh {
    private static final Vector3 LIGHT_DIRECTION = new Vector3(-0.38f, 0.82f, 0.43f);
    private static final float SHADE_WITHOUT_LIGHT = 0.64f;
    private static final float SHADE_FROM_LIGHT = 0.36f;

    @Getter
    private final List<Vector3> vertices = new ArrayList<>();
    @Getter
    private final List<Face> faces = new ArrayList<>();

    private final Map<String, VertexGroup> groupsByName = new LinkedHashMap<>();
    private VertexGroup currentGroup;

    public Mesh() {
        VertexGroup defaultVertexGroup = new VertexGroup("");
        groupsByName.put("", defaultVertexGroup);
        currentGroup = defaultVertexGroup;
    }

    public void useGroup(String name) {
        currentGroup = groupsByName.computeIfAbsent(name, VertexGroup::new);
    }

    public VertexGroup getGroup(String name) {
        if (!groupsByName.containsKey(name)) {
            throw new IllegalArgumentException("no group named " + name);
        }

        return groupsByName.get(name);
    }

    public List<String> getGroupNames() {
        List<String> names = new ArrayList<>();
        for (VertexGroup group : groupsByName.values()) {
            if (!group.getVertexIndices().isEmpty()) {
                names.add(group.getGroupName());
            }
        }

        return names;
    }

    public Vector3 getVertexGroupMiddle(VertexGroup group) {
        return getLowestCorner(group).plus(getHighestCorner(group)).multiply(0.5f);
    }

    public Vector3 getVertexGroupSize(VertexGroup group) {
        return getHighestCorner(group).minus(getLowestCorner(group));
    }

    private Vector3 getLowestCorner(VertexGroup group) {
        requireVertices(group);

        float x = Float.MAX_VALUE;
        float y = Float.MAX_VALUE;
        float z = Float.MAX_VALUE;

        for (int index : group.getVertexIndices()) {
            Vector3 current = vertices.get(index);
            x = Math.min(x, current.getX());
            y = Math.min(y, current.getY());
            z = Math.min(z, current.getZ());
        }

        return new Vector3(x, y, z);
    }

    private Vector3 getHighestCorner(VertexGroup group) {
        requireVertices(group);

        float x = -Float.MAX_VALUE;
        float y = -Float.MAX_VALUE;
        float z = -Float.MAX_VALUE;

        for (int index : group.getVertexIndices()) {
            Vector3 current = vertices.get(index);
            x = Math.max(x, current.getX());
            y = Math.max(y, current.getY());
            z = Math.max(z, current.getZ());
        }

        return new Vector3(x, y, z);
    }

    private static void requireVertices(VertexGroup group) {
        if (group.getVertexIndices().isEmpty()) {
            throw new IllegalArgumentException("empty group " + group.getGroupName());
        }
    }

    public void addVertex(float x, float y, float z) {
        vertices.add(new Vector3(x, y, z));

        currentGroup.getVertexIndices().add(vertices.size() - 1);
    }

    public void addFace(int cornerA, int cornerB, int cornerC, Material material) {
        faces.add(
                new Face(
                        cornerA,
                        cornerB,
                        cornerC,
                        material.getRgb(),
                        material.getAlpha(),
                        material.getName(),
                        calculateShade(cornerA, cornerB, cornerC)
                )
        );
    }

    private float calculateShade(int cornerA, int cornerB, int cornerC) {
        Vector3 a = vertices.get(cornerA);
        Vector3 edgeToB = vertices.get(cornerB).minus(a);
        Vector3 edgeToC = vertices.get(cornerC).minus(a);

        Vector3 normal = edgeToC.cross(edgeToB);
        float length = normal.length();
        if (length < 0.001) {
            return 1f;
        }

        float towardsLight = normal.dot(LIGHT_DIRECTION) / length;
        return SHADE_WITHOUT_LIGHT + SHADE_FROM_LIGHT * towardsLight;
    }

    public List<Integer> facesWithTag(String tag) {
        List<Integer> indexes = new ArrayList<>();
        for (int i = 0; i < faces.size(); i++) {
            if (faces.get(i).getTag().equals(tag)) {
                indexes.add(i);
            }
        }

        return indexes;
    }

    public boolean hasSeeThroughFace() {
        for (Face face : faces) {
            if (face.getAlpha() != 0) {
                return true;
            }
        }

        return false;
    }
}
