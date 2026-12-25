package com.vehicle.meshkit;

import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

public class MeshModel {
    private static final int LIMIT_VERTEX_COUNT = 2;
    private static final int FLAT_SHADED = -1;

    @Getter
    private final Model model;
    private final Mesh mesh;
    private final FaceSides sides;

    private final float[] gameX;
    private final float[] gameY;
    private final float[] gameZ;

    private final int[] color1;
    private final int[] color3;

    private MeshModel(Model model, Mesh mesh, FaceSides sides) {
        this.model = model;
        this.mesh = mesh;
        this.sides = sides;

        this.gameX = model.getVerticesX();
        this.gameY = model.getVerticesY();
        this.gameZ = model.getVerticesZ();

        this.color1 = model.getFaceColors1();
        this.color3 = model.getFaceColors3();
    }

    @Nullable
    public static MeshModel create(Client client, Mesh mesh, PoseLimits limits, FaceSides sides) {
        int meshVertexCount = mesh.getVertices().size();
        int modelFaceCount = mesh.getFaces().size() * countModelFacesPerMeshFace(sides);

        ModelData data = BlankModelData.getModelDataWithEnoughRoom(
                client, meshVertexCount + LIMIT_VERTEX_COUNT, modelFaceCount, mesh.hasSeeThroughFace());
        if (data == null) {
            return null;
        }

        writeVertices(mesh, data);
        writeLimits(limits, data, meshVertexCount);
        writeFaces(mesh, data, sides);

        Model model = data.light();
        if (model == null) {
            return null;
        }

        MeshModel meshModel = new MeshModel(model, mesh, sides);
        meshModel.bakeLighting();

        return meshModel;
    }

    private static void writeVertices(Mesh mesh, ModelData data) {
        for (int i = 0; i < mesh.getVertices().size(); i++) {
            Vector3 vertex = mesh.getVertices().get(i);
            writeVertex(data, i, vertex.getX(), vertex.getY(), vertex.getZ());
        }
    }

    private static void writeLimits(PoseLimits limits, ModelData data, int firstFreeVertex) {
        writeVertex(data, firstFreeVertex, limits.getLowestX(), limits.getLowestY(), limits.getLowestZ());
        writeVertex(data, firstFreeVertex + 1, limits.getHighestX(), limits.getHighestY(), limits.getHighestZ());
    }

    private static void writeVertex(ModelData data, int vertex, float x, float y, float z) {
        data.getVerticesX()[vertex] = x;
        data.getVerticesY()[vertex] = -y;
        data.getVerticesZ()[vertex] = z;
    }

    private static void writeFaces(Mesh mesh, ModelData data, FaceSides sides) {
        for (int i = 0; i < mesh.getFaces().size(); i++) {
            Face face = mesh.getFaces().get(i);

            int front = firstModelFace(i, sides);
            writeFace(data, front, face.getCornerA(), face.getCornerB(), face.getCornerC(), face);

            if (sides == FaceSides.FRONT_AND_BACK) {
                writeFace(data, front + 1, face.getCornerA(), face.getCornerC(), face.getCornerB(), face);
            }
        }
    }

    private static void writeFace(ModelData data, int modelFace, int cornerA, int cornerB, int cornerC, Face face) {
        data.getFaceIndices1()[modelFace] = cornerA;
        data.getFaceIndices2()[modelFace] = cornerB;
        data.getFaceIndices3()[modelFace] = cornerC;

        data.getFaceColors()[modelFace] = JagexColor.rgbToHSL(face.getRgb(), 1.0d);

        byte[] transparencies = data.getFaceTransparencies();
        if (transparencies != null) {
            transparencies[modelFace] = (byte) face.getAlpha();
        }
    }

    private void bakeLighting() {
        for (int i = 0; i < mesh.getFaces().size(); i++) {
            writeLitColor(i, mesh.getFaces().get(i).getRgb());
        }
    }

    public void setVertex(int index, Vector3 vec) {
        setVertex(index, vec.getX(), vec.getY(), vec.getZ());
    }

    public void setVertex(int index, float x, float y, float z) {
        gameX[index] = x;
        gameY[index] = -y;
        gameZ[index] = z;
    }

    public PoseLimits getLimitsAroundVerticesNow() {
        float lowestX = Float.MAX_VALUE;
        float lowestY = Float.MAX_VALUE;
        float lowestZ = Float.MAX_VALUE;

        float highestX = -Float.MAX_VALUE;
        float highestY = -Float.MAX_VALUE;
        float highestZ = -Float.MAX_VALUE;

        for (int index = 0; index < mesh.getVertices().size(); index++) {
            float y = -gameY[index];

            lowestX = Math.min(lowestX, gameX[index]);
            highestX = Math.max(highestX, gameX[index]);

            lowestY = Math.min(lowestY, y);
            highestY = Math.max(highestY, y);

            lowestZ = Math.min(lowestZ, gameZ[index]);
            highestZ = Math.max(highestZ, gameZ[index]);
        }

        return new PoseLimits(lowestX, highestX, lowestY, highestY, lowestZ, highestZ);
    }

    public void hideGroup(VertexGroup group) {
        Vector3 middle = mesh.getVertexGroupMiddle(group);
        for (int index : group.getVertexIndices()) {
            setVertex(index, middle);
        }
    }

    public void showGroup(VertexGroup group) {
        for (int index : group.getVertexIndices()) {
            setVertex(index, mesh.getVertices().get(index));
        }
    }

    public void setColorOfFacesWithTag(String tag, int rgb) {
        for (int face : mesh.facesWithTag(tag)) {
            writeLitColor(face, rgb);
        }
    }

    private void writeLitColor(int meshFace, int rgb) {
        float shade = mesh.getFaces().get(meshFace).getShade();
        int red = (int) ((rgb >> 16 & 255) * shade);
        int green = (int) ((rgb >> 8 & 255) * shade);
        int blue = (int) ((rgb & 255) * shade);
        int hsl = JagexColor.rgbToHSL(red << 16 | green << 8 | blue, 1.0d) & 0xFFFF;

        int first = firstModelFace(meshFace, sides);
        for (int modelFace = first; modelFace < first + countModelFacesPerMeshFace(sides); modelFace++) {
            color1[modelFace] = hsl;
            color3[modelFace] = FLAT_SHADED;
        }
    }

    private static int countModelFacesPerMeshFace(FaceSides sides) {
        return sides == FaceSides.FRONT_AND_BACK ? 2 : 1;
    }

    private static int firstModelFace(int meshFace, FaceSides sides) {
        return meshFace * countModelFacesPerMeshFace(sides);
    }
}
