package com.vehicle.meshkit;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Face {
    private final int cornerA;
    private final int cornerB;
    private final int cornerC;
    private final Material material;
    private final float brightness;
}
