package com.vehicle;

import com.google.inject.Provides;
import com.vehicle.car.Car;
import com.vehicle.debug.DebugOverlay;
import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.ObjParser;
import com.vehicle.meshkit.SceneObject;
import com.vehicle.motion.CarMotion;
import com.vehicle.motion.VelocityTracker;
import com.vehicle.skeleton.PlayerCopy;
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
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Model;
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
public class VehiclePlugin extends Plugin
{
	private static final float GAME_UNITS_PER_METRE = 78f;
	private static final int CLIENT_TICKS_PER_SEC = 50;
	private static final double LONGEST_FRAME_SECONDS = 0.1;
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

	private final VelocityTracker playerVelocity = new VelocityTracker();
	private final CarMotion carMotion = new CarMotion();

	private final RenderCallback renderCallback = new RenderCallback()
	{
		@Override
		public boolean addEntity(Renderable renderable, boolean drawingUI)
		{
			return shouldDrawPlayer(renderable, drawingUI);
		}
	};

	private Car car;
	private DebugOverlay debugOverlay;

	private PlayerCopy playerCopy;
	private boolean playerCopyFailed;
	private SceneObject playerCopyObject;

	private boolean isCarShown = false;
	private long nanosAtLastFrame;
	private int ticksSinceLog;
	private String hiddenPartsText = "";

	@Override
	protected void startUp() throws IOException
	{
		Mesh mesh = ObjParser.parse(readResource("ae86.obj"), readResource("ae86.mtl"), GAME_UNITS_PER_METRE);

		car = new Car(mesh);
		playerCopy = null;
		playerCopyFailed = false;
		playerCopyObject = null;
		hiddenPartsText = "";
		nanosAtLastFrame = System.nanoTime();

		renderCallbackManager.register(renderCallback);

		debugOverlay = new DebugOverlay(client, carMotion, car, config, mesh.getGroupNames());
		overlayManager.add(debugOverlay);
	}

	@Override
	protected void shutDown()
	{
		renderCallbackManager.unregister(renderCallback);
		overlayManager.remove(debugOverlay);

		isCarShown = false;

		Car oldCar = car;
		clientThread.invoke(oldCar::hide);

		SceneObject oldCopy = playerCopyObject;
		if (oldCopy != null) {
			clientThread.invoke(oldCopy::hide);
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			car.registerAgain();
		}
		else
		{
			playerVelocity.reset();
		}
	}

	@Subscribe
	public void onClientTick(ClientTick tick)
	{
		Player player = getLoggedInPlayer();
		if (player == null)
		{
			return;
		}

		LocalPoint position = player.getLocalLocation();
		playerVelocity.addPosition(position.getX(), position.getY());

		if (++ticksSinceLog >= CLIENT_TICKS_PER_SEC)
		{
			ticksSinceLog = 0;
			log.debug("x {} y {} speed {}", position.getX(), position.getY(), playerVelocity.getSpeed());

			Model model = player.getModel();
			if (model != null) {
				int[] textureCorners = model.getTexIndices1();
				log.debug("player model: {} vertices, {} faces, x array length {}, texture face array length {}, priorities {}, bias {}",
						model.getVerticesCount(), model.getFaceCount(), model.getVerticesX().length,
						textureCorners == null ? 0 : textureCorners.length,
						model.getFaceRenderPriorities() != null, model.getFaceBias() != null);
			}
		}
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		Player player = getLoggedInPlayer();
		if (player == null || !car.build(client))
		{
			isCarShown = false;
			return;
		}

		driveCar(player);
		isCarShown = true;

		buildPlayerCopy();
		showPlayerCopy(player);
	}

	private void buildPlayerCopy()
	{
		if (playerCopy != null || playerCopyFailed)
		{
			return;
		}

		try
		{
			playerCopy = PlayerCopy.create(client);
		}
		catch (IllegalStateException e)
		{
			log.warn("failed to create player copy", e);
			playerCopyFailed = true;
			return;
		}

		if (playerCopy != null)
		{
			playerCopyObject = new SceneObject(client, playerCopy.getModel());

			log.debug("player copy: room for {} vertices, {} faces, {} texture faces, priorities {}, bias {}",
				playerCopy.getVertexCapacity(), playerCopy.getFaceCapacity(), playerCopy.getTextureFaceCapacity(),
				playerCopy.hasFacePriorities(), playerCopy.hasFaceBias());
		}
	}

	private void showPlayerCopy(Player player) {
		Model playerModel = player.getModel();
		if (playerCopy == null || playerModel == null) {
			return;
		}

		playerCopy.copyFacesOf(playerModel);
		playerCopy.copyVerticesOf(playerModel);

		LocalPoint position = player.getLocalLocation();
		LocalPoint beside = new LocalPoint(position.getX() + 128, position.getY(), player.getWorldView());

		playerCopyObject.moveTo(beside, player.getWorldView().getPlane(), player.getCurrentOrientation());

		playerCopyObject.raise(player.getAnimationHeightOffset());
		playerCopyObject.show();
	}

	private void driveCar(Player player)
	{
		long nanos = System.nanoTime();
		double deltaTime = Math.min((nanos - nanosAtLastFrame) / NANOS_PER_SECOND, LONGEST_FRAME_SECONDS);
		nanosAtLastFrame = nanos;

		carMotion.update(
			deltaTime,
			playerVelocity,
			config.driftAmount() / 100.0,
			Math.toRadians(config.maxDriftAngle())
		);

		hideDebugParts();

		car.moveTo(player.getLocalLocation(), player.getWorldView().getPlane(), carMotion.getOrientation());
		car.pose(playerVelocity.getSpeed() * deltaTime, carMotion.getSteerAngle(), carMotion.getRollAngle(), carMotion.getPitchAngle());
		car.show();
	}

	private void hideDebugParts()
	{
		String text = config.showDebug() ? config.hiddenParts() : "";
		if (text.equals(hiddenPartsText))
		{
			return;
		}

		hiddenPartsText = text;

		Set<String> names = new HashSet<>();
		for (String name : text.split(","))
		{
			names.add(name.strip());
		}

		car.setHiddenGroups(names);
	}

	@Nullable
	private Player getLoggedInPlayer()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return null;
		}

		return client.getLocalPlayer();
	}

	private boolean shouldDrawPlayer(Renderable renderable, boolean drawingUI)
	{
		boolean isHiddenPlayer = isCarShown && renderable == client.getLocalPlayer();
		return !isHiddenPlayer || drawingUI;
	}

	private static String readResource(String name) throws IOException
	{
		try (InputStream in = VehiclePlugin.class.getResourceAsStream(name))
		{
			if (in == null)
			{
				throw new FileNotFoundException(name + " not found");
			}

			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	@Provides
	VehicleConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(VehicleConfig.class);
	}
}
