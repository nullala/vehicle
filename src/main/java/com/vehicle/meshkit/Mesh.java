package com.vehicle.meshkit;

import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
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

    private final Map<String, VertexGroup> groupsByName = new HashMap<>();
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

    public Vector3 getVertexGroupMiddle(VertexGroup group) {
        if (group.getVertexIndices().isEmpty()) {
            throw new IllegalArgumentException("empty group " + group.getGroupName());
        }

        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;

        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        float minZ = Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;

        for (int index : group.getVertexIndices())  {
            Vector3 current = vertices.get(index);

            minX = Math.min(minX, current.getX());
            maxX = Math.max(maxX, current.getX());

            minY = Math.min(minY, current.getY());
            maxY = Math.max(maxY, current.getY());

            minZ = Math.min(minZ, current.getZ());
            maxZ = Math.max(maxZ, current.getZ());
        }

        return new Vector3((minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2);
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
