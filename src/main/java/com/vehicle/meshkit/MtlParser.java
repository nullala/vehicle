package com.vehicle.meshkit;

import java.util.HashMap;
import java.util.Map;

public class MtlParser {
    private static final int DEFAULT_RGB = 0xCCCCCC;
    private static final int OPAQUE = 0;

    public static Map<String, Material> parse(String text) {
        Map<String, Material> materialByName = new HashMap<>();

        String materialName = null;
        int rgb = DEFAULT_RGB;
        int alpha = OPAQUE;

        for (String line : text.split("\n")) {
            String stripped = line.strip();
            String[] words = stripped.split("\\s+");
            switch (words[0]) {
                case "newmtl":
                    if (materialName != null) {
                        materialByName.put(materialName, new Material(rgb, alpha, materialName));
                    }
                    materialName = stripped.substring("newmtl".length()).strip();
                    rgb = DEFAULT_RGB;
                    alpha = OPAQUE;
                    break;
                case "Kd":
                    rgb = parseColor(words);
                    break;
                case "d":
                    alpha = Math.round((1 - Float.parseFloat(words[1])) * 255);
                    break;
            }
        }

        if (materialName != null) {
            materialByName.put(materialName, new Material(rgb, alpha, materialName));
        }

        return materialByName;
    }

    private static int parseColor(String[] words) {
        int red = Math.round(linearToSrgb(clamp(Float.parseFloat(words[1]), 0, 1)) * 255);
        int green = Math.round(linearToSrgb(clamp(Float.parseFloat(words[2]), 0, 1)) * 255);
        int blue = Math.round(linearToSrgb(clamp(Float.parseFloat(words[3]), 0, 1)) * 255);

        return red << 16 | green << 8 | blue;
    }

    public static float clamp(float value, float min, float max) {
        return Math.min(max, Math.max(value, min));
    }

    private static float linearToSrgb(float linear) {
        return linear <= 0.0031308f
                ? linear * 12.92f
                : (float) (1.055 * Math.pow(linear, 1 / 2.4) - 0.055);
    }
}
