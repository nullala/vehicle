package net.runelite.launcher;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Run with RuneLite's bundled Java in a test fixture, without starting the game. */
public final class LauncherSettingsProbe {
    public static void main(String[] args) throws Exception {
        Path fixture = Path.of("").toRealPath();
        Path home = Path.of(System.getProperty("user.home")).toRealPath();
        if (args.length != 1 || !home.equals(fixture) || !Files.isRegularFile(fixture.resolve("settings.json"))) {
            throw new IllegalArgumentException("Set user.home and working directory to the fixture and supply one smoke classpath");
        }

        LauncherSettings settings = LauncherSettings.loadSettings();
        if (settings.launchMode != LaunchMode.JVM) {
            throw new AssertionError("Expected JVM launch mode, got " + settings.launchMode);
        }

        // Never execute unrelated flags from a fixture, even if the installer preserved them.
        Path agent = fixture.resolveSibling("Vehicle").resolve("vehicle-agent.jar");
        List<String> vehicleArgs = List.of("-ea:net.runelite.client.externalplugins.ExternalPluginManager",
                "-javaagent:" + agent);
        for (String option : vehicleArgs) {
            if (Collections.frequency(settings.jvmArguments, option) != 1) {
                throw new AssertionError("Expected exactly one launcher option " + option);
            }
        }

        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java.exe").toString());
        command.add("-cp");
        command.add(args[0]);
        command.addAll(vehicleArgs);
        command.add("-Duser.home=" + home);
        command.add("-Djava.awt.headless=true");
        command.add("com.vehicle.AgentSmoke");

        ProcessBuilder builder = new ProcessBuilder(command).directory(fixture.toFile()).inheritIO();
        // Do not pass game credentials or JVM option overrides into the test.
        builder.environment().keySet().removeIf(name -> !name.equalsIgnoreCase("SystemRoot"));
        builder.environment().put("TEMP", fixture.toString());
        builder.environment().put("TMP", fixture.toString());
        Process child = builder.start();
        if (!child.waitFor(45, TimeUnit.SECONDS)) {
            child.destroyForcibly();
            throw new AssertionError("Agent smoke test timed out");
        }
        if (child.exitValue() != 0) {
            throw new AssertionError("Agent smoke test exited with " + child.exitValue());
        }
    }
}
