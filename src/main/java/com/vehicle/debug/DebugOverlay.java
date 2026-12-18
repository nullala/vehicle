package com.vehicle.debug;

import com.vehicle.VehicleConfig;
import com.vehicle.motion.VelocityTracker;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.*;

public class DebugOverlay extends Overlay {

    private final Client client;
    private final VelocityTracker moving;
    private final VehicleConfig config;

    public DebugOverlay(Client client, VelocityTracker moving, VehicleConfig config) {
        this.client = client;
        this.moving = moving;
        this.config = config;

        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D graphics) {
        if (!config.showDebug()) {
            return null;
        }

        Player player = client.getLocalPlayer();
        if (player == null) {
            return null;
        }

        LocalPoint playerPos = player.getLocalLocation();
        int plane = player.getWorldView().getPlane();

        double heading = moving.getHeading();
        int endX = playerPos.getX() + (int) (-256 * Math.sin(heading));
        int endY = playerPos.getY() + (int) (-256 * Math.cos(heading));
        LocalPoint endPos = new LocalPoint(endX, endY, player.getWorldView());

        Point start = Perspective.localToCanvas(client, playerPos, plane);
        Point end = Perspective.localToCanvas(client, endPos, plane);
        if (start == null || end == null) {
           return null;
        }

        graphics.setColor(Color.RED);
        graphics.fillOval(start.getX() - 4, start.getY() - 4, 8, 8);

        graphics.setStroke(new BasicStroke(3));
        graphics.drawLine(start.getX(), start.getY(), end.getX(), end.getY());

        return null;
    }
}
