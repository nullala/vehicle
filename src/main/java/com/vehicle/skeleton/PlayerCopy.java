package com.vehicle.skeleton;

import com.vehicle.meshkit.BlankModelData;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

import javax.annotation.Nullable;
import java.util.Arrays;

public class PlayerCopy {
    private static final int MINIMUM_VERTEX_CAPACITY = 3000;
    private static final int MINIMUM_FACE_CAPACITY = 4000;
    private static final boolean WITH_TRANSPARENCY = true;
    private static final int TEXTURED_DONOR_COUNT = 9;

    private static final short NO_TEXTURE = -1;
    private static final byte NO_TEXTURE_MAPPING = -1;
    private static final byte DEFAULT_PRIORITY = 0;
    private static final byte DEFAULT_BIAS = 0;
    private static final byte OPAQUE = 0;

    private static final int NOT_DRAWN = -2;

    @Getter
    private final Model model;

    private final float[] modelX;
    private final float[] modelY;
    private final float[] modelZ;

    private final int[] faceCornerA;
    private final int[] faceCornerB;
    private final int[] faceCornerC;

    private final int[] faceColors1;
    private final int[] faceColors2;
    private final int[] faceColors3;

    @Nullable
    private final byte[] faceTransparencies;

    @Nullable
    private final short[] faceTextureIds;

    @Nullable
    private final byte[] faceTextureMappings;
    @Nullable
    private final int[] textureMappingCornerA;
    @Nullable
    private final int[] textureMappingCornerB;
    @Nullable
    private final int[] textureMappingCornerC;

    @Nullable
    private final byte[] facePriorities;
    @Nullable
    private final byte[] faceBias;

    private int copiedFaceCount;

    private PlayerCopy(Model model) {
        this.model = model;

        this.modelX = model.getVerticesX();
        this.modelY = model.getVerticesY();
        this.modelZ = model.getVerticesZ();

        this.faceCornerA = model.getFaceIndices1();
        this.faceCornerB = model.getFaceIndices2();
        this.faceCornerC = model.getFaceIndices3();

        this.faceColors1 = model.getFaceColors1();
        this.faceColors2 = model.getFaceColors2();
        this.faceColors3 = model.getFaceColors3();

        this.faceTransparencies = model.getFaceTransparencies();

        this.faceTextureIds = model.getFaceTextures();

        this.faceTextureMappings = model.getTextureFaces();
        this.textureMappingCornerA = model.getTexIndices1();
        this.textureMappingCornerB = model.getTexIndices2();
        this.textureMappingCornerC = model.getTexIndices3();

        this.facePriorities = model.getFaceRenderPriorities();
        this.faceBias = model.getFaceBias();

        Arrays.fill(faceColors3, NOT_DRAWN);
    }

    @Nullable
    public static PlayerCopy create(Client client) {
        ModelData modelData = BlankModelData.createWithTextures(
                client, MINIMUM_VERTEX_CAPACITY, MINIMUM_FACE_CAPACITY, WITH_TRANSPARENCY, TEXTURED_DONOR_COUNT);
        if (modelData == null) {
            return null;
        }

        Model model = modelData.light();
        if (model == null) {
            return null;
        }

        return new PlayerCopy(model);
    }

    public String describeCapacity() {
        return String.format("room for %d vertices, %d faces, %d texture mappings, priorities %b, bias %b, transparency %b",
                model.getVerticesCount(), model.getFaceCount(),
                textureMappingCornerA == null ? 0 : textureMappingCornerA.length,
                facePriorities != null, faceBias != null, faceTransparencies != null);
    }

    public boolean tryCopyFrom(Model playerModel) {
        if (!canHold(playerModel)) {
            return false;
        }

        copyVertices(playerModel);
        copyFaces(playerModel);
        copyTextureMappings(playerModel);
        refreshModelBounds();
        return true;
    }

    private void refreshModelBounds() {
        model.translate(0, 0, 0);
    }

    private boolean canHold(Model playerModel) {
        return playerModel.getVerticesCount() <= model.getVerticesCount()
                && playerModel.getFaceCount() <= model.getFaceCount();
    }

    private void copyVertices(Model playerModel) {
        int vertexCount = playerModel.getVerticesCount();

        System.arraycopy(playerModel.getVerticesX(), 0, modelX, 0, vertexCount);
        System.arraycopy(playerModel.getVerticesY(), 0, modelY, 0, vertexCount);
        System.arraycopy(playerModel.getVerticesZ(), 0, modelZ, 0, vertexCount);
    }

    private void copyFaces(Model playerModel) {
        int previousCopiedFaceCount = copiedFaceCount;
        copiedFaceCount = playerModel.getFaceCount();

        System.arraycopy(playerModel.getFaceIndices1(), 0, faceCornerA, 0, copiedFaceCount);
        System.arraycopy(playerModel.getFaceIndices2(), 0, faceCornerB, 0, copiedFaceCount);
        System.arraycopy(playerModel.getFaceIndices3(), 0, faceCornerC, 0, copiedFaceCount);

        System.arraycopy(playerModel.getFaceColors1(), 0, faceColors1, 0, copiedFaceCount);
        System.arraycopy(playerModel.getFaceColors2(), 0, faceColors2, 0, copiedFaceCount);
        System.arraycopy(playerModel.getFaceColors3(), 0, faceColors3, 0, copiedFaceCount);

        if (previousCopiedFaceCount > copiedFaceCount) {
            Arrays.fill(faceColors3, copiedFaceCount, previousCopiedFaceCount, NOT_DRAWN);
        }

        copyOrFill(playerModel.getFaceTransparencies(), faceTransparencies, OPAQUE);
        copyOrFill(playerModel.getFaceTextures(), faceTextureIds, NO_TEXTURE);
        copyOrFill(playerModel.getFaceRenderPriorities(), facePriorities, DEFAULT_PRIORITY);
        copyOrFill(playerModel.getFaceBias(), faceBias, DEFAULT_BIAS);
    }

    private void copyOrFill(@Nullable byte[] source, @Nullable byte[] target, byte fillValue) {
        if (target == null) {
            return;
        }

        if (source == null) {
            Arrays.fill(target, 0, copiedFaceCount, fillValue);
        } else {
            System.arraycopy(source, 0, target, 0, copiedFaceCount);
        }
    }

    private void copyOrFill(@Nullable short[] source, @Nullable short[] target, short fillValue) {
        if (target == null) {
            return;
        }

        if (source == null) {
            Arrays.fill(target, 0, copiedFaceCount, fillValue);
        } else {
            System.arraycopy(source, 0, target, 0, copiedFaceCount);
        }
    }

    private void copyTextureMappings(Model playerModel) {
        if (faceTextureMappings == null || textureMappingCornerA == null) {
            return;
        }

        byte[] playerFaceTextureMappings = playerModel.getTextureFaces();
        int[] playerTextureMappingCornerA = playerModel.getTexIndices1();
        if (playerFaceTextureMappings == null || playerTextureMappingCornerA == null) {
            Arrays.fill(faceTextureMappings, 0, copiedFaceCount, NO_TEXTURE_MAPPING);
            return;
        }

        int textureMappingCount = Math.min(textureMappingCornerA.length, playerTextureMappingCornerA.length);
        System.arraycopy(playerTextureMappingCornerA, 0, textureMappingCornerA, 0, textureMappingCount);
        System.arraycopy(playerModel.getTexIndices2(), 0, textureMappingCornerB, 0, textureMappingCount);
        System.arraycopy(playerModel.getTexIndices3(), 0, textureMappingCornerC, 0, textureMappingCount);

        for (int faceIndex = 0; faceIndex < copiedFaceCount; faceIndex++) {
            byte textureMapping = playerFaceTextureMappings[faceIndex];
            boolean fitsInCopy = (textureMapping & 0xFF) < textureMappingCount;
            faceTextureMappings[faceIndex] = fitsInCopy ? textureMapping : NO_TEXTURE_MAPPING;
        }
    }
}
