package com.vehicle.debug;

import com.vehicle.VehicleConfig;
import com.vehicle.motion.CarMotion;
import com.vehicle.motion.VelocityTracker;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

import java.awt.*;
import java.util.List;

public class DebugOverlay extends Overlay {
    private static final Point PART_NAMES_POSITION = new Point(10, 40);

    private final Client client;
    private final CarMotion carMotion;
    private final VehicleConfig config;
    private final String partNames;

    public DebugOverlay(Client client, CarMotion carMotion, VehicleConfig config, List<String> partNames) {
        this.client = client;
        this.carMotion = carMotion;
        this.config = config;
        this.partNames = "parts: " + String.join(", ", partNames);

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

        graphics.setStroke(new BasicStroke(3));
        drawDirection(graphics, player, carMotion.getTarget(), Color.RED, 384);
        drawDirection(graphics, player, carMotion.getTravelHeading(), Color.YELLOW, 320);
        drawDirection(graphics, player, carMotion.getBodyYaw(), Color.GREEN, 256);

        OverlayUtil.renderTextLocation(graphics, PART_NAMES_POSITION, partNames, Color.WHITE);

        return null;
    }

    private void drawDirection(Graphics2D graphics, Player player, double angle, Color color, int length) {
        LocalPoint pos = player.getLocalLocation();
        int plane = player.getWorldView().getPlane();

        int endX = pos.getX() + (int) (-length * Math.sin(angle));
        int endY = pos.getY() + (int) (-length * Math.cos(angle));
        LocalPoint endPos = new LocalPoint(endX, endY, player.getWorldView());

        Point start = Perspective.localToCanvas(client, pos, plane);
        Point end = Perspective.localToCanvas(client, endPos, plane);
        if (start == null || end == null) {
            return;
        }

        graphics.setColor(color);
        graphics.drawLine(start.getX(), start.getY(), end.getX(), end.getY());
    }
}
