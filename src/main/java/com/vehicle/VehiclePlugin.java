package com.vehicle;

import com.google.inject.Provides;
import com.vehicle.meshkit.FaceSides;
import com.vehicle.meshkit.Mesh;
import com.vehicle.meshkit.MeshModel;
import com.vehicle.meshkit.ObjParser;
import com.vehicle.meshkit.PoseLimits;
import com.vehicle.meshkit.SceneObject;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	private DebugOverlay debugOverlay;

	@Inject
	private VehicleConfig config;

	@Inject
	private RenderCallbackManager renderCallbackManager;


	private final Moving moving = new Moving();

	private Mesh mesh;
	private SceneObject car;
	private boolean failed;

	private int ticksUntilLog;

	private final RenderCallback renderCallback = new RenderCallback()
	{
		@Override
		public boolean addEntity(Renderable renderable, boolean drawingUI)
		{
			return shouldDrawPlayer(renderable, drawingUI);
		}
	};

	private boolean isCarShown = false;

	@Override
	protected void startUp() throws IOException
	{
		failed = false;
		mesh = ObjParser.parse(readResource("ae86.obj"), readResource("ae86.mtl"), GAME_UNITS_PER_METRE);
		renderCallbackManager.register(renderCallback);

		debugOverlay = new DebugOverlay(client, moving, config);
		overlayManager.add(debugOverlay);
	}

	@Override
	protected void shutDown()
	{
		renderCallbackManager.unregister(renderCallback);
		isCarShown = false;

		SceneObject oldCar = car;
		car = null;
		if (oldCar != null) {
			clientThread.invoke(oldCar::hide);
		}

		overlayManager.remove(debugOverlay);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN && car != null) {
			car.registerAgain();
		}
	}

	@Subscribe
	public void onClientTick(ClientTick tick) {
		Player player = client.getLocalPlayer();
		if (client.getGameState() != GameState.LOGGED_IN || player == null) {
			return;
		}

		LocalPoint currentPos = player.getLocalLocation();
		int x = currentPos.getX();
		int y = currentPos.getY();

		moving.traceMovement(x, y);

		if (++ticksUntilLog >= CLIENT_TICKS_PER_SEC) {
			ticksUntilLog = 0;
			log.debug("x {} y {} speed {}",
					currentPos.getX(),
					currentPos.getY(),
					moving.getSpeed()
					);
		}
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		Player player = client.getLocalPlayer();
		if (failed || player == null || client.getGameState() != GameState.LOGGED_IN) {
			isCarShown = false;
			return;
		}

		if (car == null && !buildCar()) {
			isCarShown = false;
			return;
		}

		car.moveTo(player.getLocalLocation(), player.getWorldView().getPlane(), player.getCurrentOrientation());
		car.show();
		isCarShown = true;
	}

	private boolean shouldDrawPlayer(Renderable renderable, boolean drawingUI) {
		boolean isLocalPlayer = renderable instanceof Player && renderable == client.getLocalPlayer();
		return !isLocalPlayer || !isCarShown || drawingUI;
	}

	private boolean buildCar()
	{
		MeshModel model;
		try {
			model = MeshModel.create(client, mesh, PoseLimits.getPoseLimitsAroundMesh(mesh, 0), FaceSides.FRONT_AND_BACK);
		} catch (IllegalStateException e) {
			log.warn("failed to create car model", e);
			failed = true;
			return false;
		}

		if (model == null) {
			return false;
		}

		car = new SceneObject(client, model.getModel());
		return true;
	}

	private static String readResource(String name) throws IOException
	{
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
