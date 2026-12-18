package com.vehicle.meshkit;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Face {
    private int cornerA;
    private int cornerB;
    private int cornerC;

    private int rgb;
    private int alpha;

    private String tag;

    private float shade;
}