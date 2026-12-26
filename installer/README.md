# Vehicle for Windows

Vehicle runs as a Java agent in the game process, outside the Plugin Hub review process. This is an experimental Windows installer. Its update signature verifies the publisher’s key. It does not provide Windows Authenticode signing or establish approval from RuneLite or Jagex. Account safety remains unverified. Review [RuneLite’s feature policy](https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features) and [Jagex’s client guidelines](https://secure.runescape.com/m=news/third-party-client-guidelines?oldschool=1) before deciding whether to use or distribute it.

## Try the preview

1. Close RuneLite. The Jagex Launcher can stay open.
2. Open `build\distributions\Vehicle-Setup.exe`. Select **View files and launcher changes** to inspect the exact options, then **Install Vehicle** if you want to proceed.
3. Choose RuneLite in the Jagex Launcher and click **Play**. Look for **Vehicle** in the installed plugins list. The car only replaces the local player's appearance on that client.

Setup supports the default per-user installation at `%LOCALAPPDATA%\RuneLite` with its bundled Java runtime. No extra Java installation or administrator access is required. Setup does not handle Jagex credentials. It declines to combine Vehicle with another configured Java agent.

## GitHub updates

If you installed v1.0, close RuneLite and open the new v1.1 installer once. Click **Repair / update**. The old installer cannot check GitHub.

Vehicle checks [public GitHub releases](https://github.com/nullala/vehicle/releases) when the plugin starts. GitHub receives a normal web request, including your IP address. Turn off **Check for updates** in Vehicle’s settings to disable it. If GitHub is unavailable, the plugin keeps working offline.

- **Remind me later** pauses checks for 24 hours.
- **Update on exit** opens the installed setup program. Keep its window open or minimize it. Close RuneLite normally when you are done playing. You can cancel the pending update before installation.
- Setup downloads the chosen release and its detached signature after RuneLite closes. It verifies the signed installer, product name and exact version before starting it. The new release updates both the JAR and the repair tool while preserving launcher settings and the original backup. If the JAR is locked, setup restores the previous manager.
- Setup uses `%LOCALAPPDATA%\Vehicle\pending-update` for the verified files. The next update or uninstall clears those files. No Windows service or scheduled task is installed.

## Repair or remove

Close RuneLite. Run the downloaded installer again or open `%LOCALAPPDATA%\Vehicle\Vehicle-Setup.exe`. Choose **Repair / update** to replace a missing JAR, or **Uninstall** in the bottom left to undo the launcher changes. In v1.0 this button is called **Remove**. If you remove Vehicle from the installed copy, that running setup file can be deleted once it closes.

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

## Publish a release

The release workflow runs in `nullala/vehicle` on a pushed stable tag like `v1.1.1`. Include the workflow, installer, public key, Gradle configuration and Java sources in the tagged commit. Each numeric component must be below 65535. Use increasing version numbers. A build at the same version will not trigger an update.

GitHub Actions runs the tests on Windows. A separate job signs the EXE with the repository’s `VEHICLE_RELEASE_KEY` Actions secret and checks it against `installer/release-public.xml`. It publishes `Vehicle-Setup.exe` and `Vehicle-Setup.exe.sig` together. Release assets are public. Anyone allowed to change workflows or push release tags needs to be trusted. Restrict that access.

Keep the signing secret private. It is a base64-encoded PKCS#8 RSA private key. The repository contains only the verification key. Replacing the key without a transition plan breaks updates for existing installations, which trust the old key.
