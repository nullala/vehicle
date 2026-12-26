package com.vehicle;

import com.vehicle.meshkit.SceneObject;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;

import javax.annotation.Nullable;

final class PlayerCopyDisplay extends SceneObject {
    PlayerCopyDisplay(Client client) {
        super(client, () -> getLocalPlayerModel(client));
    }

    void showBeside(Player player) {
        LocalPoint oneTileEast = player.getLocalLocation().dx(Perspective.LOCAL_TILE_SIZE);
        showAt(
                oneTileEast,
                player.getWorldView().getPlane(),
                player.getCurrentOrientation(),
                player.getAnimationHeightOffset());
    }

    @Nullable
    private static Model getLocalPlayerModel(Client client) {
        Player player = client.getLocalPlayer();
        return player == null ? null : player.getModel();
    }
}
