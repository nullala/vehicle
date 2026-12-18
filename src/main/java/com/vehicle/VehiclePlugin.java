package com.vehicle;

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
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
	name = "Vehicle",
	description = "turns your character into AE86",
	tags = {"car", "ae86", "drift"}
)
public class VehiclePlugin extends Plugin
{
	private static final float GAME_UNITS_PER_METRE = 78f;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	private Mesh mesh;
	private SceneObject car;
	private boolean failed;

	@Override
	protected void startUp() throws IOException
	{
		failed = false;
		mesh = ObjParser.parse(readResource("ae86.obj"), readResource("ae86.mtl"), GAME_UNITS_PER_METRE);
	}

	@Override
	protected void shutDown()
	{
		SceneObject oldCar = car;
		car = null;
		if (oldCar != null) {
			clientThread.invoke(oldCar::hide);
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN && car != null) {
			car.registerAgain();
		}
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		Player player = client.getLocalPlayer();
		if (failed || player == null || client.getGameState() != GameState.LOGGED_IN) {
			return;
		}

		if (car == null && !buildCar()) {
			return;
		}

		car.moveTo(player.getLocalLocation(), player.getWorldView().getPlane(), player.getCurrentOrientation());
		car.show();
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
}
