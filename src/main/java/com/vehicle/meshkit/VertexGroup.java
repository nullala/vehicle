package com.vehicle.meshkit;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class VertexGroup {
    private final List<Integer> vertexIndices = new ArrayList<>();
    private final List<Integer> readOnlyVertexIndices = Collections.unmodifiableList(vertexIndices);

    @Getter
    private final String name;

    VertexGroup(String name) {
        this.name = name;
    }

    public List<Integer> getVertexIndices() {
        return readOnlyVertexIndices;
    }

    void addVertexIndex(int vertexIndex) {
        vertexIndices.add(vertexIndex);
    }
}
