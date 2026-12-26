package com.vehicle.meshkit;

import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ModelData;
import net.runelite.api.gameval.ItemID;

import javax.annotation.Nullable;
import java.util.Arrays;

@Slf4j
public class BlankModelData {

    private static final int TEXTURED_ITEM = ItemID.INFERNAL_CAPE;
    private static final int TEXTURED_DONORS = 9;

    private static final int ONE_TRIANGLE_MODEL = 823;
    private static final int DISTANCE_BETWEEN_COPIES = 4096;

    private BlankModelData() {

    }

    @Nullable
    public static ModelData getModelDataWithEnoughRoom(Client client, int vertexCount, int faceCount,boolean withTransparency) {
        return getModelDataWithEnoughRoom(client, vertexCount, faceCount, withTransparency, false);
    }

    @Nullable
    public static ModelData getModelDataWithEnoughRoom(Client client, int vertexCount, int faceCount, boolean withTransparency, boolean withTextures) {
        ModelData donor = client.loadModelData(ONE_TRIANGLE_MODEL);
        if (donor == null) {
            return null;
        }

        int points = Math.max(vertexCount, 3);
        int copies = Math.max(faceCount, (points + 2) / 3);

        int texturedDonors = withTextures ? TEXTURED_DONORS : 0;
        ModelData[] donors = new ModelData[copies + texturedDonors];
        for (int i = 0; i < copies; i++) {
            ModelData data = donor.shallowCopy().cloneVertices();
            for (int corner = 0; corner < 3; corner++) {
                int point = (i * 3 + corner) % points;
                data.getVerticesX()[corner] = 0;
                data.getVerticesY()[corner] = -DISTANCE_BETWEEN_COPIES * (point + 1);
                data.getVerticesZ()[corner] = 0;
            }
            donors[i] = data;
        }

        for (int i = 0; i < texturedDonors; i++) {
            ModelData textured = loadTexturedDonor(client);
            if (textured == null) {
                return null;
            }

            donors[copies + i] = textured;
        }

        ModelData merged = client.mergeModels(donors);

        log.debug("one donor: {} vertices {} faces", donor.getVerticesCount(), donor.getFaceCount());
        log.debug("merged: {} vertices {} faces (wanted {} and {})", merged.getVerticesCount(), merged.getFaceCount(), vertexCount, faceCount);

        if (merged.getVerticesCount() < vertexCount || merged.getFaceCount() < faceCount) {
            throw new IllegalStateException("not enough room in merged model");
        }

        wipe(merged, withTransparency);
        return merged;
    }

    @Nullable
    private static ModelData loadTexturedDonor(Client client) {
        int modelId = client.getItemDefinition(TEXTURED_ITEM).getInventoryModel();
        ModelData donor = client.loadModelData(modelId);
        if (donor == null) {
            return null;
        }

        ModelData data = donor.shallowCopy().cloneVertices();
        Arrays.fill(data.getVerticesX(), 0);
        Arrays.fill(data.getVerticesY(), -DISTANCE_BETWEEN_COPIES);
        Arrays.fill(data.getVerticesZ(), 0);

        return data;
    }

    private static void wipe(ModelData data, boolean withTransparency) {
        data.cloneTransparencies(withTransparency);
        if (data.getFaceTransparencies() != null) {
            Arrays.fill(data.getFaceTransparencies(), (byte)0);
        }
        Arrays.fill(data.getVerticesX(), 0);
        Arrays.fill(data.getVerticesY(), 0);
        Arrays.fill(data.getVerticesZ(), 0);

        Arrays.fill(data.getFaceIndices1(), 0);
        Arrays.fill(data.getFaceIndices2(), 0);
        Arrays.fill(data.getFaceIndices3(), 0);

        if (data.getFaceTextures() != null) {
            Arrays.fill(data.getFaceTextures(), (short) -1);
        }
    }

}
