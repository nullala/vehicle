package com.vehicle.meshkit;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum FaceSides {
    FRONT(1),
    FRONT_AND_BACK(2);

    private final int modelFacesPerMeshFace;
}
