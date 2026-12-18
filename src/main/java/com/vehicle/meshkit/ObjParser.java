package com.vehicle.meshkit;

import java.util.Map;

public class ObjParser {
    private static final Material NO_MATERIAL = new Material(0xCCCCCC, 0, "");

    public static Mesh parse(String text, String mtlText, float scale) {
        Map<String, Material> materialByName = MtlParser.parse(mtlText);
        Mesh mesh = new Mesh();

        String[] lines = text.split("\n");
        Material currentMat = NO_MATERIAL;
        for (String line : lines) {
            String stripped = line.strip();
            String[] words = stripped.split("\\s+");
            switch (words[0]) {
                case "usemtl":
                    String materialName = stripped.substring("usemtl".length()).strip();
                    currentMat = materialByName.get(materialName);
                    if (currentMat == null) {
                        throw new IllegalArgumentException("unknown material " + materialName);
                    }
                    break;
                case "o":
                    String groupName = stripped.substring("o".length()).strip();
                    mesh.useGroup(groupName);
                    break;
                case "v":
                    mesh.addVertex(
                            Float.parseFloat(words[1]) * scale,
                            Float.parseFloat(words[2]) * scale,
                            -Float.parseFloat(words[3]) * scale
                    );
                    break;
                case "f":
                    mesh.addFace(
                            parseCorner(words[1]),
                            parseCorner(words[2]),
                            parseCorner(words[3]),
                            currentMat
                    );
                    break;
            }
        }
        return mesh;
    }

    private static int parseCorner(String corner) {
        return Integer.parseInt(corner.split("/")[0]) - 1;
    }
}
