package com.vehicle.meshkit;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Material {
    public static final int DEFAULT_RGB = 0xCCCCCC;
    public static final int OPAQUE = 0;

    private final int rgb;
    private final int transparency;
    private final String name;
}
