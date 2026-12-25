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
import net.runelite.api.GameState;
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

	private boolean isCarShown = false;
	private long nanosAtLastFrame;
	private int ticksSinceLog;
	private String hiddenPartsText = "";

	@Override
	protected void startUp() throws IOException
	{
		Mesh mesh = ObjParser.parse(readResource("ae86.obj"), readResource("ae86.mtl"), GAME_UNITS_PER_METRE);

		car = new Car(mesh);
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
