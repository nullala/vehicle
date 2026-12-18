package com.vehicle.meshkit;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class VertexGroup {
    private List<Integer> vertexIndices = new ArrayList<>();
    private String groupName;

    public VertexGroup(String groupName) {
        this.groupName = groupName;
    }
}
