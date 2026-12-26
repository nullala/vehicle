package com.vehicle.skeleton;

import com.vehicle.meshkit.BlankModelData;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

import javax.annotation.Nullable;
import java.util.Arrays;

public class PlayerCopy {
    private static final int MAX_VERTICES = 3000;
    private static final int MAX_FACES = 4000;

    private static final int NO_TEXTURE = -1;
    private static final byte NO_TEXTURE_FACE = -1;
    private static final int NOT_DRAWN = -2;

    @Getter
    private final Model model;

    @Getter
    private final int vertexCapacity;
    @Getter
    private final int faceCapacity;

    private final float[] gameX;
    private final float[] gameY;
    private final float[] gameZ;

    private final int[] faceCornerA;
    private final int[] faceCornerB;
    private final int[] faceCornerC;

    private final int[] faceColors1;
    private final int[] faceColors2;
    private final int[] faceColors3;

    @Nullable
    private final short[] faceTextures;

    @Nullable
    private final byte[] textureFaces;
    @Nullable
    private final int[] textureCornerA;
    @Nullable
    private final int[] textureCornerB;
    @Nullable
    private final int[] textureCornerC;

    @Nullable
    private final byte[] facePriorities;
    @Nullable
    private final byte[] faceBias;

    private int faceCount;

    private PlayerCopy(Model model) {
        this.model = model;

        this.gameX = model.getVerticesX();
        this.gameY = model.getVerticesY();
        this.gameZ = model.getVerticesZ();

        this.faceCornerA = model.getFaceIndices1();
        this.faceCornerB = model.getFaceIndices2();
        this.faceCornerC = model.getFaceIndices3();

        this.faceColors1 = model.getFaceColors1();
        this.faceColors2 = model.getFaceColors2();
        this.faceColors3 = model.getFaceColors3();

        this.vertexCapacity = model.getVerticesCount();
        this.faceCapacity = model.getFaceCount();

        this.faceTextures = model.getFaceTextures();

        this.textureFaces = model.getTextureFaces();
        this.textureCornerA = model.getTexIndices1();
        this.textureCornerB = model.getTexIndices2();
        this.textureCornerC = model.getTexIndices3();

        this.facePriorities = model.getFaceRenderPriorities();
        this.faceBias = model.getFaceBias();

        Arrays.fill(faceColors3, NOT_DRAWN);
    }

    @Nullable
    public static PlayerCopy create(Client client) {
        ModelData data = BlankModelData.getModelDataWithEnoughRoom(client, MAX_VERTICES, MAX_FACES, true, true);
        if (data == null) {
            return null;
        }

        Model model = data.light();
        if (model == null) {
            return null;
        }

        return new PlayerCopy(model);
    }

    public int getTextureFaceCapacity() {
        return textureCornerA == null ? 0 : textureCornerA.length;
    }

    public void copyFacesOf(Model playerModel) {
        int oldFaceCount = faceCount;
        faceCount = playerModel.getFaceCount();

        System.arraycopy(playerModel.getFaceIndices1(), 0, faceCornerA, 0, faceCount);
        System.arraycopy(playerModel.getFaceIndices2(), 0, faceCornerB, 0, faceCount);
        System.arraycopy(playerModel.getFaceIndices3(), 0, faceCornerC, 0, faceCount);

        System.arraycopy(playerModel.getFaceColors1(), 0, faceColors1, 0, faceCount);
        System.arraycopy(playerModel.getFaceColors2(), 0, faceColors2, 0, faceCount);
        System.arraycopy(playerModel.getFaceColors3(), 0, faceColors3, 0, faceCount);

        if (oldFaceCount > faceCount) {
            Arrays.fill(faceColors3, faceCount, oldFaceCount, NOT_DRAWN);
        }

        copyTexturesOf(playerModel);
        copyTextureMappingOf(playerModel);

        copyOrFill(playerModel.getFaceRenderPriorities(), facePriorities);
        copyOrFill(playerModel.getFaceBias(), faceBias);
    }

    private void copyOrFill(@Nullable byte[] playerValues, @Nullable byte[] copyValues) {
        if (copyValues == null) {
            return;
        }

        if (playerValues == null) {
            Arrays.fill(copyValues, 0, faceCount, (byte) 0);
        } else {
            System.arraycopy(playerValues, 0, copyValues, 0, faceCount);
        }
    }

    public boolean hasFacePriorities() {
        return facePriorities != null;
    }

    public boolean hasFaceBias() {
        return faceBias != null;
    }

    private void copyTexturesOf(Model playerModel) {
        if (faceTextures == null) {
            return;
        }

        short[] playerTextures = playerModel.getFaceTextures();
        if (playerTextures == null) {
            Arrays.fill(faceTextures, 0, faceCount, (short) NO_TEXTURE);
        } else {
            System.arraycopy(playerTextures, 0, faceTextures, 0, faceCount);
        }
    }

    private void copyTextureMappingOf(Model playerModel) {
        if (textureFaces == null || textureCornerA == null) {
            return;
        }

        byte[] playerTextureFaces = playerModel.getTextureFaces();
        int[] playerCornerA = playerModel.getTexIndices1();
        if (playerTextureFaces == null || playerCornerA == null) {
            Arrays.fill(textureFaces, 0, faceCount, NO_TEXTURE_FACE);
            return;
        }

        int room = Math.min(textureCornerA.length, playerCornerA.length);
        System.arraycopy(playerCornerA, 0, textureCornerA, 0, room);
        System.arraycopy(playerModel.getTexIndices2(), 0, textureCornerB, 0, room);
        System.arraycopy(playerModel.getTexIndices3(), 0, textureCornerC, 0, room);

        for (int face = 0; face < faceCount; face++) {
            byte textureFace = playerTextureFaces[face];
            boolean fits = (textureFace & 0xFF) < room;
            textureFaces[face] = fits ? textureFace : NO_TEXTURE_FACE;
        }
    }

    public void copyVerticesOf(Model playerModel) {
        int vertexCount = playerModel.getVerticesCount();

        System.arraycopy(playerModel.getVerticesX(), 0, gameX, 0, vertexCount);
        System.arraycopy(playerModel.getVerticesY(), 0, gameY, 0, vertexCount);
        System.arraycopy(playerModel.getVerticesZ(), 0, gameZ, 0, vertexCount);
    }
}
