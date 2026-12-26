package com.vehicle;

import com.vehicle.meshkit.SceneObject;
import com.vehicle.skeleton.PlayerCopy;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;

@Slf4j
class PlayerCopyDisplay {
    private PlayerCopy playerCopy;
    private SceneObject sceneObject;
    private boolean buildFailed;

    void update(Client client, Player player) {
        if (!buildIfNeeded(client)) {
            return;
        }

        Model playerModel = player.getModel();
        if (playerModel == null || !playerCopy.tryCopyFrom(playerModel)) {
            sceneObject.hide();
            return;
        }

        LocalPoint position = player.getLocalLocation();
        LocalPoint oneTileEast = new LocalPoint(
                position.getX() + Perspective.LOCAL_TILE_SIZE, position.getY(), player.getWorldView());

        sceneObject.moveTo(
                oneTileEast,
                player.getWorldView().getPlane(),
                player.getCurrentOrientation(),
                player.getAnimationHeightOffset());
        sceneObject.show();
    }

    void addToSceneAgainOnNextMove() {
        if (sceneObject != null) {
            sceneObject.addToSceneAgainOnNextMove();
        }
    }

    void hide() {
        if (sceneObject != null) {
            sceneObject.hide();
        }
    }

    private boolean buildIfNeeded(Client client) {
        if (playerCopy != null) {
            return true;
        }

        if (buildFailed) {
            return false;
        }

        try {
            playerCopy = PlayerCopy.create(client);
        } catch (IllegalStateException e) {
            log.warn("failed to create player copy", e);
            buildFailed = true;
            return false;
        }

        if (playerCopy == null) {
            return false;
        }

        sceneObject = new SceneObject(client, playerCopy.getModel());
        log.debug("player copy: {}", playerCopy.describeCapacity());
        return true;
    }
}
