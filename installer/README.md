# Vehicle for Windows

Vehicle runs as a Java agent in the game process, outside the Plugin Hub review process. This experimental installer is unsigned. Account safety remains unverified. Review [RuneLite’s feature policy](https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features) and [Jagex’s client guidelines](https://secure.runescape.com/m=news/third-party-client-guidelines?oldschool=1) before deciding whether to use or distribute it.

## Try the preview

1. Close RuneLite. The Jagex Launcher can stay open.
2. Open `build\distributions\Vehicle-Setup.exe`. Select **View files and launcher changes** to inspect the exact options, then **Install Vehicle** if you want to proceed.
3. Choose RuneLite in the Jagex Launcher and click **Play**. Look for **Vehicle** in the installed plugins list. The car only replaces the local player's appearance on that client.

Setup supports the default per-user installation at `%LOCALAPPDATA%\RuneLite` with its bundled Java runtime. No extra Java installation or administrator access is required. Setup does not handle Jagex credentials. It declines to combine Vehicle with another configured Java agent.

## Repair or remove

Close RuneLite. Run the downloaded installer again or open `%LOCALAPPDATA%\Vehicle\Vehicle-Setup.exe`. Choose **Repair / update** to replace a missing JAR, or **Uninstall** in the bottom left to undo the launcher changes. If you remove Vehicle from the installed copy, that running setup file can be deleted once it closes.

**Do not delete the agent JAR first.** Java can fail to start before RuneLite reaches safe mode if the configured file is missing. The installer can remove the agent option even if the entire Vehicle folder has been deleted. Without a backup it leaves the mode and scoped assertion unchanged. If your launcher settings are damaged, keep a copy of the current settings and inspect the original backup before restoring it, since a full restore also undoes later launcher changes.

## What changes

- `%LOCALAPPDATA%\Vehicle\vehicle-agent.jar` contains the plugin, AE86 model, materials and the registration entry point. It excludes the development client.
- `%LOCALAPPDATA%\Vehicle\Vehicle-Setup.exe` is the offline repair and removal tool.
- `%LOCALAPPDATA%\Vehicle\settings-backup.json` contains the original launcher settings, or JSON `null` if the settings file was absent. Keep the backup private.
- In `%LOCALAPPDATA%\RuneLite\settings.json`, setup selects `JVM` mode and adds an absolute `-javaagent` path and `-ea:net.runelite.client.externalplugins.ExternalPluginManager`. These apply to every launch for this Windows user. JVM mode puts the RuneLite client on Java’s application classpath. The default Windows launcher can otherwise isolate it from the agent. The assertion switch is scoped to RuneLite’s built-in plugin registration class.
- Removal detaches the agent before deleting it, restores the previous mode if still set to JVM and keeps unrelated settings changes. Setup leaves Jagex Launcher, RuneLite binaries and game profiles alone.

## Build and verify

On Windows, from the project root, run `gradlew.bat test testWindowsInstaller`. The build uses the .NET Framework 4.x C# compiler and produces one file in `build\distributions`. The build requires a JDK and the project's Gradle dependencies. Only the installer is needed to use the preview.

`gradlew.bat agentSmoke` checks the packaged plugin without building the installer. The agent JAR includes `src/main` and `src/agent`. The smoke test in `src/agentSmoke` loads Vehicle from that JAR.

With RuneLite installed, `gradlew.bat verifyInstalledLauncher` also uses its launcher settings reader and bundled Java against a disposable installation under `build\installer-test`. It checks that the packaged agent registers Vehicle and loads the AE86 without a game login. These tests do not launch the Jagex Launcher or verify in-game rendering. Recheck compatibility after RuneLite updates.
