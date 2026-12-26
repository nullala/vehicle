package com.vehicle.meshkit;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

public class MeshModel {
    private static final int POSE_BOUNDING_BOX_CORNER_COUNT = 2;

    private static final int FLAT_SHADED = -1;

    @Getter
    private final Model model;
    private final Mesh mesh;
    private final FaceSides faceSides;

    private final float[] modelX;
    private final float[] modelY;
    private final float[] modelZ;

    private final int[] faceColors1;
    private final int[] faceColors3;

    private final Set<VertexGroup> hiddenVertexGroups = new HashSet<>();

    private MeshModel(Model model, Mesh mesh, FaceSides faceSides) {
        this.model = model;
        this.mesh = mesh;
        this.faceSides = faceSides;

        this.modelX = model.getVerticesX();
        this.modelY = model.getVerticesY();
        this.modelZ = model.getVerticesZ();

        this.faceColors1 = model.getFaceColors1();
        this.faceColors3 = model.getFaceColors3();
    }

    @Nullable
    public static MeshModel create(Client client, Mesh mesh, BoundingBox poseBoundingBox, FaceSides faceSides) {
        int meshVertexCount = mesh.getVertices().size();
        int modelFaceCount = mesh.getFaces().size() * faceSides.getModelFacesPerMeshFace();

        ModelData modelData = BlankModelData.create(
                client, meshVertexCount + POSE_BOUNDING_BOX_CORNER_COUNT, modelFaceCount, mesh.hasTransparentFace());
        if (modelData == null) {
            return null;
        }

        writeVertices(mesh, modelData);
        stretchModelBoundsToPoseBoundingBox(poseBoundingBox, modelData, meshVertexCount);
        writeFaces(mesh, modelData, faceSides);

        Model model = modelData.light();
        if (model == null) {
            return null;
        }

        MeshModel meshModel = new MeshModel(model, mesh, faceSides);
        meshModel.writeFaceColors();

        return meshModel;
    }

    private static void writeVertices(Mesh mesh, ModelData modelData) {
        for (int vertexIndex = 0; vertexIndex < mesh.getVertices().size(); vertexIndex++) {
            Vector3 vertex = mesh.getVertices().get(vertexIndex);
            writeVertex(modelData, vertexIndex, vertex.getX(), vertex.getY(), vertex.getZ());
        }
    }

    private static void stretchModelBoundsToPoseBoundingBox(BoundingBox boundingBox, ModelData modelData, int firstCornerVertexIndex) {
        writeVertex(modelData, firstCornerVertexIndex, boundingBox.getLowestX(), boundingBox.getLowestY(), boundingBox.getLowestZ());
        writeVertex(modelData, firstCornerVertexIndex + 1, boundingBox.getHighestX(), boundingBox.getHighestY(), boundingBox.getHighestZ());
    }

    private static void writeVertex(ModelData modelData, int vertexIndex, float x, float y, float z) {
        modelData.getVerticesX()[vertexIndex] = x;
        modelData.getVerticesY()[vertexIndex] = toModelY(y);
        modelData.getVerticesZ()[vertexIndex] = z;
    }

    private static float toModelY(float meshY) {
        return -meshY;
    }

    private static float toMeshY(float modelY) {
        return -modelY;
    }

    private static void writeFaces(Mesh mesh, ModelData modelData, FaceSides faceSides) {
        for (int meshFaceIndex = 0; meshFaceIndex < mesh.getFaces().size(); meshFaceIndex++) {
            Face face = mesh.getFaces().get(meshFaceIndex);

            int frontModelFaceIndex = meshFaceIndex * faceSides.getModelFacesPerMeshFace();
            writeFrontFace(modelData, frontModelFaceIndex, face);

            if (faceSides == FaceSides.FRONT_AND_BACK) {
                writeBackFace(modelData, frontModelFaceIndex + 1, face);
            }
        }
    }

    private static void writeFrontFace(ModelData modelData, int modelFaceIndex, Face face) {
        writeFaceCorners(modelData, modelFaceIndex, face.getCornerA(), face.getCornerB(), face.getCornerC());
        writeFaceMaterial(modelData, modelFaceIndex, face.getMaterial());
    }

    private static void writeBackFace(ModelData modelData, int modelFaceIndex, Face face) {
        writeFaceCorners(modelData, modelFaceIndex, face.getCornerA(), face.getCornerC(), face.getCornerB());
        writeFaceMaterial(modelData, modelFaceIndex, face.getMaterial());
    }

    private static void writeFaceCorners(ModelData modelData, int modelFaceIndex, int cornerA, int cornerB, int cornerC) {
        modelData.getFaceIndices1()[modelFaceIndex] = cornerA;
        modelData.getFaceIndices2()[modelFaceIndex] = cornerB;
        modelData.getFaceIndices3()[modelFaceIndex] = cornerC;
    }

    private static void writeFaceMaterial(ModelData modelData, int modelFaceIndex, Material material) {
        modelData.getFaceColors()[modelFaceIndex] = JagexColor.rgbToHSL(material.getRgb(), 1.0d);

        byte[] transparencies = modelData.getFaceTransparencies();
        if (transparencies != null) {
            transparencies[modelFaceIndex] = (byte) material.getTransparency();
        }
    }

    private void writeFaceColors() {
        for (int meshFaceIndex = 0; meshFaceIndex < mesh.getFaces().size(); meshFaceIndex++) {
            writeFaceColor(meshFaceIndex, mesh.getFaces().get(meshFaceIndex).getMaterial().getRgb());
        }
    }

    public void poseVertexGroup(VertexGroup vertexGroup, UnaryOperator<Vector3> poseFunction) {
        if (!hiddenVertexGroups.contains(vertexGroup)) {
            writeVertexGroupPositions(vertexGroup, poseFunction);
        }
    }

    public void setHiddenVertexGroups(Collection<VertexGroup> vertexGroups) {
        for (VertexGroup vertexGroup : hiddenVertexGroups) {
            moveVertexGroupBackToMeshPositions(vertexGroup);
        }

        hiddenVertexGroups.clear();
        hiddenVertexGroups.addAll(vertexGroups);

        for (VertexGroup vertexGroup : hiddenVertexGroups) {
            collapseVertexGroupOntoItsMiddle(vertexGroup);
        }
    }

    private void moveVertexGroupBackToMeshPositions(VertexGroup vertexGroup) {
        writeVertexGroupPositions(vertexGroup, positionInMesh -> positionInMesh);
    }

    private void collapseVertexGroupOntoItsMiddle(VertexGroup vertexGroup) {
        Vector3 middle = mesh.getBoundingBoxOfVertexGroup(vertexGroup).getMiddle();
        writeVertexGroupPositions(vertexGroup, positionInMesh -> middle);
    }

    private void writeVertexGroupPositions(VertexGroup vertexGroup, UnaryOperator<Vector3> poseFunction) {
        for (int vertexIndex : vertexGroup.getVertexIndices()) {
            Vector3 positionInMesh = mesh.getVertices().get(vertexIndex);
            Vector3 posedPosition = poseFunction.apply(positionInMesh);

            modelX[vertexIndex] = posedPosition.getX();
            modelY[vertexIndex] = toModelY(posedPosition.getY());
            modelZ[vertexIndex] = posedPosition.getZ();
        }
    }

    public BoundingBox getCurrentBoundingBox() {
        BoundingBoxBuilder boundingBoxBuilder = new BoundingBoxBuilder();
        for (int vertexIndex = 0; vertexIndex < mesh.getVertices().size(); vertexIndex++) {
            boundingBoxBuilder.includePoint(modelX[vertexIndex], toMeshY(modelY[vertexIndex]), modelZ[vertexIndex]);
        }

        return boundingBoxBuilder.build();
    }

    public void setColorOfMaterial(String materialName, int rgb) {
        for (int meshFaceIndex : mesh.getFaceIndicesWithMaterial(materialName)) {
            writeFaceColor(meshFaceIndex, rgb);
        }
    }

    private void writeFaceColor(int meshFaceIndex, int rgb) {
        float brightness = mesh.getFaces().get(meshFaceIndex).getBrightness();
        int red = (int) ((rgb >> 16 & 255) * brightness);
        int green = (int) ((rgb >> 8 & 255) * brightness);
        int blue = (int) ((rgb & 255) * brightness);
        int hsl = JagexColor.rgbToHSL(red << 16 | green << 8 | blue, 1.0d) & 0xFFFF;

        int firstModelFaceIndex = meshFaceIndex * faceSides.getModelFacesPerMeshFace();
        for (int modelFaceIndex = firstModelFaceIndex; modelFaceIndex < firstModelFaceIndex + faceSides.getModelFacesPerMeshFace(); modelFaceIndex++) {
            faceColors1[modelFaceIndex] = hsl;
            faceColors3[modelFaceIndex] = FLAT_SHADED;
        }
    }
}
