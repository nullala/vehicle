package com.vehicle.meshkit;

import java.util.HashMap;
import java.util.Map;

final class MtlParser {
    private MtlParser() {
    }

    static Map<String, Material> parse(String mtlText) {
        Map<String, Material> materialsByName = new HashMap<>();

        String materialName = null;
        int rgb = Material.DEFAULT_RGB;
        int transparency = Material.OPAQUE;

        for (String line : mtlText.split("\n")) {
            String trimmedLine = ObjParser.removeComment(line).strip();
            String[] words = trimmedLine.split("\\s+");
            switch (words[0]) {
                case "newmtl":
                    if (materialName != null) {
                        materialsByName.put(materialName, new Material(rgb, transparency, materialName));
                    }
                    materialName = trimmedLine.substring("newmtl".length()).strip();
                    rgb = Material.DEFAULT_RGB;
                    transparency = Material.OPAQUE;
                    break;
                case "Kd":
                    rgb = parseColor(words);
                    break;
                case "d":
                    float opacity = Float.parseFloat(words[1]);
                    transparency = Math.round((1 - opacity) * 255);
                    break;
            }
        }

        if (materialName != null) {
            materialsByName.put(materialName, new Material(rgb, transparency, materialName));
        }

        return materialsByName;
    }

    private static int parseColor(String[] words) {
        int red = parseColorChannel(words[1]);
        int green = parseColorChannel(words[2]);
        int blue = parseColorChannel(words[3]);

        return red << 16 | green << 8 | blue;
    }

    private static int parseColorChannel(String word) {
        float linearValue = Math.min(1, Math.max(0, Float.parseFloat(word)));
        return Math.round(linearToSrgb(linearValue) * 255);
    }

    private static float linearToSrgb(float linearValue) {
        return linearValue <= 0.0031308f
                ? linearValue * 12.92f
                : (float) (1.055 * Math.pow(linearValue, 1 / 2.4) - 0.055);
    }
}
