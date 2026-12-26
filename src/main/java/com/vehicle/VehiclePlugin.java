package com.vehicle;

import com.google.inject.Provides;
import com.vehicle.car.Car;
import com.vehicle.debug.DebugOverlay;
import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.ObjParser;
import com.vehicle.motion.CarMotion;
import com.vehicle.motion.VelocityTracker;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameState;
import net.runelite.api.Model;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
        name = "Vehicle",
        description = "turns your character into AE86",
        tags = {"car", "ae86", "drift"}
)
public class VehiclePlugin extends Plugin {
    private static final float GAME_UNITS_PER_METER = 78f;
    private static final int CLIENT_TICKS_PER_SECOND = 1000 / Constants.CLIENT_TICK_LENGTH;
    private static final double MAX_DELTA_TIME = 0.1;
    private static final double NANOS_PER_SECOND = 1_000_000_000;

    @Inject
    private Client client;

    @Inject
    private ClientThread clientThread;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private RenderCallbackManager renderCallbackManager;

    @Inject
    private VehicleConfig config;

    private final VelocityTracker playerVelocityTracker = new VelocityTracker();
    private final CarMotion carMotion = new CarMotion();

    private final RenderCallback renderCallback = new RenderCallback() {
        @Override
        public boolean addEntity(Renderable renderable, boolean drawingUI) {
            return shouldDrawRenderable(renderable, drawingUI);
        }
    };

    private Car car;
    private PlayerCopyDisplay playerCopyDisplay;
    private DebugOverlay debugOverlay;

    private boolean isCarReplacingPlayer;
    private long nanosAtLastFrame;
    private String lastHiddenPartsText;
    private int ticksSinceDebugLog;

    @Override
    protected void startUp() throws IOException {
        Mesh mesh = ObjParser.parse(readResource("ae86.obj"), readResource("ae86.mtl"), GAME_UNITS_PER_METER);

        car = new Car(mesh);
        playerCopyDisplay = new PlayerCopyDisplay();

        playerVelocityTracker.reset();
        carMotion.reset();

        isCarReplacingPlayer = false;
        nanosAtLastFrame = System.nanoTime();
        lastHiddenPartsText = "";
        ticksSinceDebugLog = 0;

        renderCallbackManager.register(renderCallback);

        debugOverlay = new DebugOverlay(client, carMotion, car, config);
        overlayManager.add(debugOverlay);
    }

    @Override
    protected void shutDown() {
        renderCallbackManager.unregister(renderCallback);
        overlayManager.remove(debugOverlay);

        isCarReplacingPlayer = false;

        Car oldCar = car;
        PlayerCopyDisplay oldPlayerCopyDisplay = playerCopyDisplay;
        clientThread.invoke(() -> {
            if (oldCar != null) {
                oldCar.hide();
            }
            if (oldPlayerCopyDisplay != null) {
                oldPlayerCopyDisplay.hide();
            }
        });
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event) {
        if (event.getGameState() == GameState.LOGGED_IN) {
            car.addToSceneAgainOnNextMove();
            playerCopyDisplay.addToSceneAgainOnNextMove();
        } else {
            playerVelocityTracker.reset();
        }
    }

    @Subscribe
    public void onClientTick(ClientTick tick) {
        Player player = getLoggedInPlayer();
        if (player == null) {
            return;
        }

        LocalPoint position = player.getLocalLocation();
        playerVelocityTracker.addPosition(position.getX(), position.getY());
        carMotion.updatePitchOnClientTick(playerVelocityTracker.getAcceleration());

        if (log.isDebugEnabled() && ++ticksSinceDebugLog >= CLIENT_TICKS_PER_SECOND) {
            ticksSinceDebugLog = 0;
            logPlayerDebugInfo(player);
        }
    }

    private void logPlayerDebugInfo(Player player) {
        LocalPoint position = player.getLocalLocation();
        log.debug("x {} y {} speed {}", position.getX(), position.getY(), playerVelocityTracker.getSpeed());

        Model model = player.getModel();
        if (model != null) {
            int[] textureMappingCorners = model.getTexIndices1();
            log.debug("player model: {} vertices, {} faces, x array length {}, {} texture mappings, priorities {}, bias {}",
                    model.getVerticesCount(), model.getFaceCount(), model.getVerticesX().length,
                    textureMappingCorners == null ? 0 : textureMappingCorners.length,
                    model.getFaceRenderPriorities() != null, model.getFaceBias() != null);
        }
    }

    @Subscribe
    public void onBeforeRender(BeforeRender event) {
        Player player = getLoggedInPlayer();
        isCarReplacingPlayer = player != null && car.buildIfNeeded(client);
        if (!isCarReplacingPlayer) {
            return;
        }

        double deltaTime = measureDeltaTime();
        updateCarMotion(deltaTime);
        applyHiddenPartsSetting();
        poseCar(deltaTime);
        showCarAtPlayer(player);

        if (config.showPlayerCopy()) {
            playerCopyDisplay.update(client, player);
        } else {
            playerCopyDisplay.hide();
        }
    }

    private void updateCarMotion(double deltaTime) {
        carMotion.update(
                deltaTime,
                playerVelocityTracker,
                config.driftAmount() / 100.0,
                Math.toRadians(config.maxDriftDegrees())
        );
    }

    private void poseCar(double deltaTime) {
        double distanceMoved = playerVelocityTracker.getSpeed() * deltaTime;
        car.pose(distanceMoved, carMotion.getSteerAngle(), carMotion.getRollAngle(), carMotion.getPitchAngle());
    }

    private void showCarAtPlayer(Player player) {
        car.moveTo(player.getLocalLocation(), player.getWorldView().getPlane(), carMotion.getGameOrientation());
        car.show();
    }

    private double measureDeltaTime() {
        long now = System.nanoTime();
        double deltaTime = Math.min((now - nanosAtLastFrame) / NANOS_PER_SECOND, MAX_DELTA_TIME);
        nanosAtLastFrame = now;

        return deltaTime;
    }

    private void applyHiddenPartsSetting() {
        String text = config.showDebug() ? config.hiddenParts() : "";
        if (text.equals(lastHiddenPartsText)) {
            return;
        }

        lastHiddenPartsText = text;

        Set<String> vertexGroupNames = new HashSet<>();
        for (String name : text.split(",")) {
            vertexGroupNames.add(name.strip());
        }

        car.setHiddenVertexGroups(vertexGroupNames);
    }

    @Nullable
    private Player getLoggedInPlayer() {
        if (client.getGameState() != GameState.LOGGED_IN) {
            return null;
        }

        return client.getLocalPlayer();
    }

    private boolean shouldDrawRenderable(Renderable renderable, boolean drawingUI) {
        boolean isReplacedPlayer = isCarReplacingPlayer && renderable == client.getLocalPlayer();
        return !isReplacedPlayer || drawingUI;
    }

    private static String readResource(String name) throws IOException {
        try (InputStream in = VehiclePlugin.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new FileNotFoundException(name + " not found");
            }

            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Provides
    VehicleConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(VehicleConfig.class);
    }
}
