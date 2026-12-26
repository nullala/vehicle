package com.vehicle.meshkit;

import java.util.Map;

public final class ObjParser {
    private static final Material NO_MATERIAL = new Material(Material.DEFAULT_RGB, Material.OPAQUE, "");

    private ObjParser() {
    }

    public static Mesh parse(String objText, String mtlText, float scale) {
        Map<String, Material> materialsByName = MtlParser.parse(mtlText);
        Mesh mesh = new Mesh();

        Material currentMaterial = NO_MATERIAL;
        for (String line : objText.split("\n")) {
            String trimmedLine = removeComment(line).strip();
            String[] words = trimmedLine.split("\\s+");
            switch (words[0]) {
                case "usemtl":
                    String materialName = trimmedLine.substring("usemtl".length()).strip();
                    currentMaterial = materialsByName.get(materialName);
                    if (currentMaterial == null) {
                        throw new IllegalArgumentException("unknown material " + materialName);
                    }
                    break;
                case "o":
                    String groupName = trimmedLine.substring("o".length()).strip();
                    mesh.startVertexGroup(groupName);
                    break;
                case "v":
                    mesh.addVertex(
                            Float.parseFloat(words[1]) * scale,
                            Float.parseFloat(words[2]) * scale,
                            -Float.parseFloat(words[3]) * scale
                    );
                    break;
                case "f":
                    addFaceAsTriangles(mesh, words, currentMaterial);
                    break;
            }
        }
        return mesh;
    }

    private static void addFaceAsTriangles(Mesh mesh, String[] words, Material material) {
        int cornerCount = words.length - 1;
        if (cornerCount < 3) {
            throw new IllegalArgumentException("face needs at least 3 corners: " + String.join(" ", words));
        }

        int[] corners = new int[cornerCount];
        for (int corner = 0; corner < cornerCount; corner++) {
            corners[corner] = parseVertexIndex(words[corner + 1]);
        }

        if (hasDent(mesh, corners)) {
            throw new IllegalArgumentException("face has a dent, split it into triangles first: " + String.join(" ", words));
        }

        for (int corner = 1; corner < cornerCount - 1; corner++) {
            mesh.addFace(corners[0], corners[corner], corners[corner + 1], material);
        }
    }

    private static boolean hasDent(Mesh mesh, int[] corners) {
        Vector3 firstTurn = null;
        for (int corner = 0; corner < corners.length; corner++) {
            Vector3 position = mesh.getVertices().get(corners[corner]);
            Vector3 nextPosition = mesh.getVertices().get(corners[(corner + 1) % corners.length]);
            Vector3 positionAfterNext = mesh.getVertices().get(corners[(corner + 2) % corners.length]);

            Vector3 turn = nextPosition.minus(position).cross(positionAfterNext.minus(nextPosition));
            boolean isStraightOn = turn.length() == 0;
            if (isStraightOn) {
                continue;
            }

            if (firstTurn == null) {
                firstTurn = turn;
            }

            boolean turnsTheOtherWay = turn.dot(firstTurn) < 0;
            if (turnsTheOtherWay) {
                return true;
            }
        }

        return false;
    }

    static String removeComment(String line) {
        int commentStart = line.indexOf('#');
        return commentStart < 0 ? line : line.substring(0, commentStart);
    }

    private static int parseVertexIndex(String cornerText) {
        return Integer.parseInt(cornerText.split("/")[0]) - 1;
    }
}
