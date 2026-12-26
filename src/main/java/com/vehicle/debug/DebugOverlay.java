package com.vehicle.debug;

import com.vehicle.VehicleConfig;
import com.vehicle.car.Car;
import com.vehicle.meshkit.BoundingBox;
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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Stroke;

public class DebugOverlay extends Overlay {
    private static final Point VERTEX_GROUP_NAMES_POSITION = new Point(10, 40);

    private static final Stroke THIN_LINE = new BasicStroke(1);
    private static final Stroke MEDIUM_LINE = new BasicStroke(2);
    private static final Stroke THICK_LINE = new BasicStroke(3);

    private static final int PLAYER_HEADING_LINE_LENGTH = 384;
    private static final int TRAVEL_HEADING_LINE_LENGTH = 320;
    private static final int CAR_HEADING_LINE_LENGTH = 256;
    private static final Color PLAYER_HEADING_COLOR = Color.RED;
    private static final Color TRAVEL_HEADING_COLOR = Color.YELLOW;
    private static final Color CAR_HEADING_COLOR = Color.GREEN;

    private static final int AXIS_LENGTH = 300;
    private static final int GRID_HALF_WIDTH = 200;
    private static final int GRID_STEP = 50;
    private static final int GRID_OPACITY = 70;
    private static final Color X_AXIS_COLOR = Color.RED;
    private static final Color Y_AXIS_COLOR = Color.GREEN;
    private static final Color Z_AXIS_COLOR = new Color(80, 140, 255);

    private static final int TILT_LINE_HALF_LENGTH = 100;
    private static final Color ROLL_COLOR = Color.MAGENTA;
    private static final Color PITCH_COLOR = Color.PINK;

    private static final Color POSE_BOUNDING_BOX_COLOR = Color.YELLOW;
    private static final Color INSIDE_POSE_BOUNDING_BOX_COLOR = Color.GREEN;
    private static final Color OUTSIDE_POSE_BOUNDING_BOX_COLOR = Color.RED;

    private final Client client;
    private final CarMotion carMotion;
    private final Car car;
    private final VehicleConfig config;

    private final String vertexGroupNamesLabel;
    private final Vector3 bodyPivot;

    public DebugOverlay(Client client, CarMotion carMotion, Car car, VehicleConfig config) {
        this.client = client;
        this.carMotion = carMotion;
        this.car = car;
        this.config = config;

        this.vertexGroupNamesLabel = "parts: " + String.join(", ", car.getVertexGroupNames());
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

        drawHeadings(graphics, player);
        OverlayUtil.renderTextLocation(graphics, VERTEX_GROUP_NAMES_POSITION, vertexGroupNamesLabel, Color.WHITE);

        if (config.showAxes()) {
            drawGrids(graphics, player);
            drawAxes(graphics, player);
        }

        if (config.showTilt()) {
            drawRoll(graphics, player);
            drawPitch(graphics, player);
        }

        if (config.showPoseBoundingBox()) {
            drawPoseBoundingBox(graphics, player);
        }

        return null;
    }

    private void drawHeadings(Graphics2D graphics, Player player) {
        graphics.setStroke(THICK_LINE);
        drawHeadingLine(graphics, player, carMotion.getPlayerHeading(), PLAYER_HEADING_COLOR, PLAYER_HEADING_LINE_LENGTH);
        drawHeadingLine(graphics, player, carMotion.getTravelHeading(), TRAVEL_HEADING_COLOR, TRAVEL_HEADING_LINE_LENGTH);
        drawHeadingLine(graphics, player, carMotion.getCarHeading(), CAR_HEADING_COLOR, CAR_HEADING_LINE_LENGTH);
    }

    private void drawHeadingLine(Graphics2D graphics, Player player, double heading, Color color, int length) {
        LocalPoint start = player.getLocalLocation();
        int plane = player.getWorldView().getPlane();

        int endX = start.getX() + (int) (-length * Math.sin(heading));
        int endY = start.getY() + (int) (-length * Math.cos(heading));
        LocalPoint end = new LocalPoint(endX, endY, player.getWorldView());

        drawLine(graphics, color, Perspective.localToCanvas(client, start, plane), Perspective.localToCanvas(client, end, plane));
    }

    private void drawPoseBoundingBox(Graphics2D graphics, Player player) {
        BoundingBox poseBoundingBox = car.getPoseBoundingBox();
        BoundingBox currentBoundingBox = car.getCurrentBoundingBox();
        if (currentBoundingBox == null) {
            return;
        }

        graphics.setStroke(THIN_LINE);
        drawBoundingBox(graphics, player, poseBoundingBox, POSE_BOUNDING_BOX_COLOR);

        boolean isInside = poseBoundingBox.contains(currentBoundingBox);
        graphics.setStroke(MEDIUM_LINE);
        drawBoundingBox(graphics, player, currentBoundingBox, isInside ? INSIDE_POSE_BOUNDING_BOX_COLOR : OUTSIDE_POSE_BOUNDING_BOX_COLOR);

        if (!isInside) {
            Vector3 top = new Vector3(0, poseBoundingBox.getHighestY(), 0);
            drawTextInCarSpace(graphics, player, OUTSIDE_POSE_BOUNDING_BOX_COLOR, top, "outside pose bounding box");
        }
    }

    private void drawBoundingBox(Graphics2D graphics, Player player, BoundingBox boundingBox, Color color) {
        float[] xs = {boundingBox.getLowestX(), boundingBox.getHighestX()};
        float[] ys = {boundingBox.getLowestY(), boundingBox.getHighestY()};
        float[] zs = {boundingBox.getLowestZ(), boundingBox.getHighestZ()};

        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                drawLineInCarSpace(graphics, player, color, new Vector3(xs[0], ys[a], zs[b]), new Vector3(xs[1], ys[a], zs[b]));
                drawLineInCarSpace(graphics, player, color, new Vector3(xs[a], ys[0], zs[b]), new Vector3(xs[a], ys[1], zs[b]));
                drawLineInCarSpace(graphics, player, color, new Vector3(xs[a], ys[b], zs[0]), new Vector3(xs[a], ys[b], zs[1]));
            }
        }
    }

    private void drawGrids(Graphics2D graphics, Player player) {
        Vector3 x = new Vector3(1, 0, 0);
        Vector3 y = new Vector3(0, 1, 0);
        Vector3 z = new Vector3(0, 0, 1);

        graphics.setStroke(THIN_LINE);
        drawGrid(graphics, player, y, z, X_AXIS_COLOR);
        drawGrid(graphics, player, x, z, Y_AXIS_COLOR);
        drawGrid(graphics, player, x, y, Z_AXIS_COLOR);
    }

    private void drawGrid(Graphics2D graphics, Player player, Vector3 firstAxis, Vector3 secondAxis, Color axisColor) {
        Color color = new Color(axisColor.getRed(), axisColor.getGreen(), axisColor.getBlue(), GRID_OPACITY);
        Vector3 halfLineAlongFirstAxis = firstAxis.multiply(GRID_HALF_WIDTH);
        Vector3 halfLineAlongSecondAxis = secondAxis.multiply(GRID_HALF_WIDTH);

        for (int offset = -GRID_HALF_WIDTH; offset <= GRID_HALF_WIDTH; offset += GRID_STEP) {
            Vector3 pointOnFirstAxis = bodyPivot.plus(firstAxis.multiply(offset));
            drawLineInCarSpace(graphics, player, color, pointOnFirstAxis.minus(halfLineAlongSecondAxis), pointOnFirstAxis.plus(halfLineAlongSecondAxis));

            Vector3 pointOnSecondAxis = bodyPivot.plus(secondAxis.multiply(offset));
            drawLineInCarSpace(graphics, player, color, pointOnSecondAxis.minus(halfLineAlongFirstAxis), pointOnSecondAxis.plus(halfLineAlongFirstAxis));
        }
    }

    private void drawAxes(Graphics2D graphics, Player player) {
        graphics.setStroke(THICK_LINE);

        drawAxis(graphics, player, new Vector3(AXIS_LENGTH, 0, 0), X_AXIS_COLOR, "x");
        drawAxis(graphics, player, new Vector3(0, AXIS_LENGTH, 0), Y_AXIS_COLOR, "y");
        drawAxis(graphics, player, new Vector3(0, 0, AXIS_LENGTH), Z_AXIS_COLOR, "z");
    }

    private void drawAxis(Graphics2D graphics, Player player, Vector3 direction, Color color, String name) {
        Vector3 end = bodyPivot.plus(direction);
        drawLineInCarSpace(graphics, player, color, bodyPivot, end);
        drawTextInCarSpace(graphics, player, color, end, name);
    }

    private void drawRoll(Graphics2D graphics, Player player) {
        double roll = car.getBodyRollAngle();
        Vector3 halfLine = new Vector3(TILT_LINE_HALF_LENGTH, 0, 0).rotateZ(roll);

        drawTiltLine(graphics, player, halfLine, ROLL_COLOR, String.format("roll %.1f\u00b0", Math.toDegrees(roll)));
    }

    private void drawPitch(Graphics2D graphics, Player player) {
        double pitch = car.getBodyPitchAngle();
        Vector3 halfLine = new Vector3(0, 0, TILT_LINE_HALF_LENGTH).rotateX(pitch);

        drawTiltLine(graphics, player, halfLine, PITCH_COLOR, String.format("pitch %.1f\u00b0", Math.toDegrees(pitch)));
    }

    private void drawTiltLine(Graphics2D graphics, Player player, Vector3 halfLine, Color color, String label) {
        graphics.setStroke(THICK_LINE);
        drawLineInCarSpace(graphics, player, color, bodyPivot.minus(halfLine), bodyPivot.plus(halfLine));
        drawTextInCarSpace(graphics, player, color, bodyPivot.plus(halfLine), label);
    }

    private void drawLineInCarSpace(Graphics2D graphics, Player player, Color color, Vector3 from, Vector3 to) {
        drawLine(graphics, color, carSpaceToCanvas(player, from), carSpaceToCanvas(player, to));
    }

    private void drawTextInCarSpace(Graphics2D graphics, Player player, Color color, Vector3 position, String text) {
        Point point = carSpaceToCanvas(player, position);
        if (point != null) {
            OverlayUtil.renderTextLocation(graphics, point, text, color);
        }
    }

    private static void drawLine(Graphics2D graphics, Color color, Point start, Point end) {
        if (start == null || end == null) {
            return;
        }

        graphics.setColor(color);
        graphics.drawLine(start.getX(), start.getY(), end.getX(), end.getY());
    }

    private Point carSpaceToCanvas(Player player, Vector3 position) {
        double carHeading = carMotion.getCarHeading();
        double cos = Math.cos(carHeading);
        double sin = Math.sin(carHeading);

        LocalPoint carPosition = player.getLocalLocation();
        int x = carPosition.getX() + (int) Math.round(position.getX() * cos + position.getZ() * sin);
        int y = carPosition.getY() + (int) Math.round(position.getZ() * cos - position.getX() * sin);
        LocalPoint ground = new LocalPoint(x, y, player.getWorldView());

        int plane = player.getWorldView().getPlane();
        int groundHeightDifference = getGroundHeight(player, ground, plane) - getGroundHeight(player, carPosition, plane);
        int heightAboveCarGround = Math.round(position.getY());

        return Perspective.localToCanvas(client, ground, plane, heightAboveCarGround + groundHeightDifference);
    }

    private static int getGroundHeight(Player player, LocalPoint point, int plane) {
        return player.getWorldView().getTileHeight(point.getX(), point.getY(), plane);
    }
}
