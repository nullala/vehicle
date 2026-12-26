package com.vehicle.meshkit;

import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ModelData;
import net.runelite.api.gameval.ItemID;

import javax.annotation.Nullable;
import java.util.Arrays;

@Slf4j
public final class BlankModelData {
    private static final int ONE_TRIANGLE_MODEL_ID = 823;
    private static final int TEXTURED_ITEM = ItemID.INFERNAL_CAPE;

    private static final int CORNERS_PER_TRIANGLE = 3;

    private static final int DISTANCE_BETWEEN_VERTICES = 4096;

    private BlankModelData() {
    }

    @Nullable
    public static ModelData create(Client client, int vertexCount, int faceCount, boolean withTransparency) {
        return createWithTextures(client, vertexCount, faceCount, withTransparency, 0);
    }

    @Nullable
    public static ModelData createWithTextures(
            Client client, int vertexCount, int faceCount, boolean withTransparency, int texturedDonorCount) {

        ModelData triangleDonor = client.loadModelData(ONE_TRIANGLE_MODEL_ID);
        if (triangleDonor == null) {
            return null;
        }

        ModelData texturedDonor = null;
        if (texturedDonorCount > 0) {
            int texturedModelId = client.getItemDefinition(TEXTURED_ITEM).getInventoryModel();
            texturedDonor = client.loadModelData(texturedModelId);

            if (texturedDonor == null) {
                return null;
            }
        }

        ModelData[] modelsToMerge = createModelsToMerge(triangleDonor, texturedDonor, vertexCount, faceCount, texturedDonorCount);
        ModelData mergedModelData = client.mergeModels(modelsToMerge);

        log.debug("one donor: {} vertices {} faces", triangleDonor.getVerticesCount(), triangleDonor.getFaceCount());
        log.debug("merged: {} vertices {} faces (wanted {} and {})",
                mergedModelData.getVerticesCount(), mergedModelData.getFaceCount(), vertexCount, faceCount);

        if (mergedModelData.getVerticesCount() < vertexCount || mergedModelData.getFaceCount() < faceCount) {
            throw new IllegalStateException("not enough room in merged model");
        }

        mergedModelData.cloneTransparencies(withTransparency);
        clear(mergedModelData);
        return mergedModelData;
    }

    private static ModelData[] createModelsToMerge(
            ModelData triangleDonor, ModelData texturedDonor, int vertexCount, int faceCount, int texturedDonorCount) {

        int neededVertexCount = Math.max(vertexCount, CORNERS_PER_TRIANGLE);
        int trianglesNeededForVertices = (neededVertexCount + CORNERS_PER_TRIANGLE - 1) / CORNERS_PER_TRIANGLE;
        int triangleCount = Math.max(faceCount, trianglesNeededForVertices);

        ModelData[] modelsToMerge = new ModelData[triangleCount + texturedDonorCount];
        for (int i = 0; i < triangleCount; i++) {
            modelsToMerge[i] = copyTriangleDonor(triangleDonor, i * CORNERS_PER_TRIANGLE, neededVertexCount);
        }

        for (int i = 0; i < texturedDonorCount; i++) {
            modelsToMerge[triangleCount + i] = copyTexturedDonor(texturedDonor);
        }

        return modelsToMerge;
    }

    private static ModelData copyTriangleDonor(ModelData triangleDonor, int firstVertexIndex, int neededVertexCount) {
        ModelData donorCopy = triangleDonor.shallowCopy().cloneVertices();

        for (int corner = 0; corner < CORNERS_PER_TRIANGLE; corner++) {
            int vertexIndex = (firstVertexIndex + corner) % neededVertexCount;
            donorCopy.getVerticesX()[corner] = 0;
            donorCopy.getVerticesY()[corner] = getUniqueYForVertex(vertexIndex);
            donorCopy.getVerticesZ()[corner] = 0;
        }

        return donorCopy;
    }

    private static ModelData copyTexturedDonor(ModelData texturedDonor) {
        ModelData donorCopy = texturedDonor.shallowCopy().cloneVertices();
        Arrays.fill(donorCopy.getVerticesX(), 0);
        Arrays.fill(donorCopy.getVerticesY(), getUniqueYForVertex(0));
        Arrays.fill(donorCopy.getVerticesZ(), 0);

        return donorCopy;
    }

    private static int getUniqueYForVertex(int vertexIndex) {
        return -DISTANCE_BETWEEN_VERTICES * (vertexIndex + 1);
    }

    private static void clear(ModelData modelData) {
        if (modelData.getFaceTransparencies() != null) {
            Arrays.fill(modelData.getFaceTransparencies(), (byte) 0);
        }

        Arrays.fill(modelData.getVerticesX(), 0);
        Arrays.fill(modelData.getVerticesY(), 0);
        Arrays.fill(modelData.getVerticesZ(), 0);

        Arrays.fill(modelData.getFaceIndices1(), 0);
        Arrays.fill(modelData.getFaceIndices2(), 0);
        Arrays.fill(modelData.getFaceIndices3(), 0);

        if (modelData.getFaceTextures() != null) {
            Arrays.fill(modelData.getFaceTextures(), (short) -1);
        }
    }
}
