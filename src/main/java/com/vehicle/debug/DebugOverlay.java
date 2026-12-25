package com.vehicle.debug;

import com.vehicle.VehicleConfig;
import com.vehicle.car.Car;
import com.vehicle.meshkit.PoseLimits;
import com.vehicle.meshkit.Vector3;
import com.vehicle.motion.CarMotion;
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

    private static final int AXIS_LENGTH = 300;
    private static final int GRID_HALF_WIDTH = 200;
    private static final int GRID_STEP = 50;
    private static final int TILT_LINE_HALF_LENGTH = 100;

    private static final Color X_AXIS_COLOR = Color.RED;
    private static final Color Y_AXIS_COLOR = Color.GREEN;
    private static final Color Z_AXIS_COLOR = new Color(80, 140, 255);
    private static final int GRID_OPACITY = 70;
    private static final Color TILT_COLOR = Color.MAGENTA;
    private static final Color LIMITS_COLOR = Color.YELLOW;
    private static final Color INSIDE_LIMITS_COLOR = Color.GREEN;
    private static final Color OUTSIDE_LIMITS_COLOR = Color.RED;

    private final Client client;
    private final CarMotion carMotion;
    private final VehicleConfig config;
    private final String partNames;
    private final Car car;
    private final Vector3 bodyPivot;

    public DebugOverlay(Client client, CarMotion carMotion, Car car, VehicleConfig config, List<String> partNames) {
        this.client = client;
        this.carMotion = carMotion;
        this.config = config;
        this.partNames = "parts: " + String.join(", ", partNames);
        this.car = car;
        this.bodyPivot = car.getBodyPivot();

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

        if (config.showAxes()) {
            drawGrids(graphics, player);
            drawAxes(graphics, player);
        }

        if (config.showTilt()) {
            drawTilt(graphics, player);
            drawPitch(graphics, player);
        }

        if (config.showPoseLimits()) {
            drawPoseLimits(graphics, player);
        }

        return null;
    }

    private void drawPoseLimits(Graphics2D graphics, Player player) {
        PoseLimits limits = car.getPoseLimits();
        PoseLimits now = car.getLimitsAroundVerticesNow();
        if (now == null) {
            return;
        }

        graphics.setStroke(new BasicStroke(1));
        drawBox(graphics, player, limits, LIMITS_COLOR);

        boolean inside = limits.contains(now);
        graphics.setStroke(new BasicStroke(2));
        drawBox(graphics, player, now, inside ? INSIDE_LIMITS_COLOR : OUTSIDE_LIMITS_COLOR);

        if (!inside) {
            Vector3 top = new Vector3(0, limits.getHighestY(), 0);
            drawCarText(graphics, player, OUTSIDE_LIMITS_COLOR, top, "outside pose limits");
        }
    }

    private void drawBox(Graphics2D graphics, Player player, PoseLimits box, Color color) {
        float[] xs = {box.getLowestX(), box.getHighestX()};
        float[] ys = {box.getLowestY(), box.getHighestY()};
        float[] zs = {box.getLowestZ(), box.getHighestZ()};

        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                drawCarLine(graphics, player, color, new Vector3(xs[0], ys[a], zs[b]), new Vector3(xs[1], ys[a], zs[b]));
                drawCarLine(graphics, player, color, new Vector3(xs[a], ys[0], zs[b]), new Vector3(xs[a], ys[1], zs[b]));
                drawCarLine(graphics, player, color, new Vector3(xs[a], ys[b], zs[0]), new Vector3(xs[a], ys[b], zs[1]));
            }
        }
    }

    private void drawGrids(Graphics2D graphics, Player player) {
        Vector3 x = new Vector3(1, 0, 0);
        Vector3 y = new Vector3(0, 1, 0);
        Vector3 z = new Vector3(0, 0, 1);

        graphics.setStroke(new BasicStroke(1));
        drawGrid(graphics, player, y, z, X_AXIS_COLOR);
        drawGrid(graphics, player, x, z, Y_AXIS_COLOR);
        drawGrid(graphics, player, x, y, Z_AXIS_COLOR);
    }

    private void drawGrid(Graphics2D graphics, Player player, Vector3 across, Vector3 along, Color axisColor) {
        Color color = new Color(axisColor.getRed(), axisColor.getGreen(), axisColor.getBlue(), GRID_OPACITY);
        Vector3 halfAcross = across.multiply(GRID_HALF_WIDTH);
        Vector3 halfAlong = along.multiply(GRID_HALF_WIDTH);

        for (int offset = -GRID_HALF_WIDTH; offset <= GRID_HALF_WIDTH; offset += GRID_STEP) {
            Vector3 onAcross = bodyPivot.plus(across.multiply(offset));
            drawCarLine(graphics, player, color, onAcross.minus(halfAlong), onAcross.plus(halfAlong));

            Vector3 onAlong = bodyPivot.plus(along.multiply(offset));
            drawCarLine(graphics, player, color, onAlong.minus(halfAcross), onAlong.plus(halfAcross));
        }
    }

    private void drawAxes(Graphics2D graphics, Player player) {
        graphics.setStroke(new BasicStroke(3));

        drawAxis(graphics, player, new Vector3(AXIS_LENGTH, 0, 0), X_AXIS_COLOR, "x");
        drawAxis(graphics, player, new Vector3(0, AXIS_LENGTH, 0), Y_AXIS_COLOR, "y");
        drawAxis(graphics, player, new Vector3(0, 0, AXIS_LENGTH), Z_AXIS_COLOR, "z");
    }

    private void drawAxis(Graphics2D graphics, Player player, Vector3 direction, Color color, String name) {
        Vector3 end = bodyPivot.plus(direction);
        drawCarLine(graphics, player, color, bodyPivot, end);
        drawCarText(graphics, player, color, end, name);
    }

    private void drawTilt(Graphics2D graphics, Player player) {
        double roll = car.getBodyRoll();
        Vector3 tilted = new Vector3(TILT_LINE_HALF_LENGTH, 0, 0).rotateZ(roll);

        graphics.setStroke(new BasicStroke(3));
        drawCarLine(graphics, player, TILT_COLOR, bodyPivot.minus(tilted), bodyPivot.plus(tilted));
        drawCarText(graphics, player, TILT_COLOR, bodyPivot.plus(tilted),
                String.format("roll %.1f\u00b0", Math.toDegrees(roll)));
    }

    private void drawPitch(Graphics2D graphics, Player player) {
        double pitch = car.getBodyPitch();
        Vector3 tilted = new Vector3(0, 0, TILT_LINE_HALF_LENGTH).rotateX(pitch);

        graphics.setStroke(new BasicStroke(3));
        drawCarLine(graphics, player, Color.PINK, bodyPivot.minus(tilted), bodyPivot.plus(tilted));
        drawCarText(graphics, player, Color.PINK, bodyPivot.plus(tilted),
                String.format("pitch %.1f\u00b0", Math.toDegrees(pitch)));
    }

    private void drawCarLine(Graphics2D graphics, Player player, Color color, Vector3 from, Vector3 to) {
        Point start = carToCanvas(player, from);
        Point end = carToCanvas(player, to);
        if (start == null || end == null) {
            return;
        }

        graphics.setColor(color);
        graphics.drawLine(start.getX(), start.getY(), end.getX(), end.getY());
    }

    private void drawCarText(Graphics2D graphics, Player player, Color color, Vector3 position, String text) {
        Point point = carToCanvas(player, position);
        if (point != null) {
            OverlayUtil.renderTextLocation(graphics, point, text, color);
        }
    }

    private Point carToCanvas(Player player, Vector3 position) {
        double yaw = carMotion.getBodyYaw();
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);

        LocalPoint car = player.getLocalLocation();
        int x = car.getX() + (int) Math.round(position.getX() * cos + position.getZ() * sin);
        int y = car.getY() + (int) Math.round(position.getZ() * cos - position.getX() * sin);
        LocalPoint ground = new LocalPoint(x, y, player.getWorldView());

        return Perspective.localToCanvas(client, ground, player.getWorldView().getPlane(), Math.round(position.getY()));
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
