using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Text;
using System.Web.Script.Serialization;

internal static class InstallerTests
{
    private static readonly string Root = Path.GetDirectoryName(Assembly.GetExecutingAssembly().Location);
    private static readonly JavaScriptSerializer Json = new JavaScriptSerializer();
    private static Assembly setup;
    private static byte[] payload;

    private static void Check(bool ok, string message)
    {
        if (!ok) throw new Exception(message);
    }

    internal static VehicleInstall Fixture(string dir, string settings)
    {
        var install = new VehicleInstall(dir);
        Directory.CreateDirectory(Path.Combine(install.Launcher, @"jre\bin"));
        foreach (string file in new[] { "RuneLite.exe", "RuneLite.jar", @"jre\bin\java.exe", @"jre\bin\instrument.dll" })
        {
            string path = Path.Combine(install.Launcher, file);
            if (!File.Exists(path)) File.WriteAllBytes(path, new byte[0]);
        }
        if (settings != null) File.WriteAllText(install.Settings, settings, new UTF8Encoding(true));
        return install;
    }

    private static Dictionary<string, object> Settings(VehicleInstall install)
    {
        return (Dictionary<string, object>)Json.DeserializeObject(File.ReadAllText(install.Settings));
    }

    private static string[] Arguments(Dictionary<string, object> settings)
    {
        return ((object[])settings["jvmArguments"]).Cast<string>().ToArray();
    }

    internal static void ChangeAgentSpelling(VehicleInstall install, bool keepOriginal = false)
    {
        var settings = Settings(install);
        var args = Arguments(settings).ToList();
        if (!keepOriginal) args.Remove(install.AgentArgument);
        args.Add("-javaagent:" + install.Agent.ToUpperInvariant().Replace('\\', '/'));
        settings["jvmArguments"] = args;
        File.WriteAllText(install.Settings, Json.Serialize(settings) + "\r\n");
    }

    internal static void ExpectFailure(Action run)
    {
        try { run(); }
        catch (InvalidDataException) { return; }
        catch (IOException) { return; }
        catch (UnauthorizedAccessException) { return; }
        throw new Exception("Expected setup to refuse the operation");
    }

    private static void VerifyInstalled(VehicleInstall install)
    {
        var settings = Settings(install);
        var args = Arguments(settings);
        Check(install.Installed && (string)settings["launchMode"] == "JVM", "Wrong launch mode");
        Check(args.Count(a => a == install.AgentArgument) == 1, "Missing or duplicate Vehicle argument");
        Check(args.Count(a => a == VehicleInstall.Assertions) == 1, "Missing or duplicate assertion");
        Check(File.ReadAllBytes(install.Agent).SequenceEqual(payload), "Wrong packaged agent");
        Check(File.ReadAllBytes(install.Manager).SequenceEqual(File.ReadAllBytes(setup.Location)), "Wrong setup copy");
    }

    private static void RoundTrip(string dir)
    {
        var install = Fixture(dir, "{ \"launchMode\": \"FORK\", \"jvmArguments\": [\"-Xmx2g\"], \"scale\": 1.5 }\r\n");
        byte[] original = File.ReadAllBytes(install.Settings);
        install.Install(setup);
        VerifyInstalled(install);
        File.Delete(install.Agent);
        install.Install(setup);
        VerifyInstalled(install);
        Check(Arguments(Settings(install)).First() == "-Xmx2g", "Existing argument lost");
        Check(File.ReadAllBytes(install.Backup).SequenceEqual(original), "Repair replaced the original backup");
        install.Remove();
        Check(File.ReadAllBytes(install.Settings).SequenceEqual(original), "Original settings were not restored byte-for-byte");
        Check(!install.Installed && !File.Exists(install.Agent) && !File.Exists(install.Manager), "Incomplete removal");
        File.Delete(install.Settings);
        install.Install(setup);
        VerifyInstalled(install);
        install.Remove();
        Check(!File.Exists(install.Settings), "A fresh launcher should return to having no settings file");
    }

    private static void PreserveEdits(string dir)
    {
        var install = Fixture(dir, "{\"launchMode\":\"AUTO\",\"jvmArguments\":[\"" + VehicleInstall.Assertions + "\"]}");
        install.Install(setup);
        VerifyInstalled(install);
        ChangeAgentSpelling(install);
        var current = Settings(install);
        current["launchMode"] = "REFLECT";
        current["jvmArguments"] = Arguments(current).Concat(new[] { "-Dexample=added" }).ToArray();
        current["added"] = "keep me";
        File.WriteAllText(install.Settings, Json.Serialize(current));
        string extra = Path.Combine(install.Folder, "unrelated.txt");
        File.WriteAllText(extra, "keep");
        install.Remove();
        var restored = Settings(install);
        Check((string)restored["launchMode"] == "REFLECT" && (string)restored["added"] == "keep me", "Lost edited settings");
        Check(Arguments(restored).SequenceEqual(new[] { VehicleInstall.Assertions, "-Dexample=added" }), "Lost user JVM arguments");
        Check(File.ReadAllText(extra) == "keep", "Removal affected another file");
    }

    private static void Repair(string dir)
    {
        var install = Fixture(dir, "{\"jvmArguments\":[\"-Xmx1g\"]}");
        install.Install(setup);
        ChangeAgentSpelling(install, keepOriginal: true);
        File.AppendAllText(install.Manager, "old installer");
        File.WriteAllText(install.Agent, "old agent");
        byte[] manager = File.ReadAllBytes(install.Manager);
        byte[] backup = File.ReadAllBytes(install.Backup);
        foreach (string locked in new[] { install.Agent, install.Settings })
        {
            using (File.Open(locked, FileMode.Open, FileAccess.Read, FileShare.Read))
                ExpectFailure(() => install.Install(setup));
            Check(File.ReadAllBytes(install.Manager).SequenceEqual(manager) && File.ReadAllText(install.Agent) == "old agent",
                "Failed repair did not restore both installed files");
            Check(File.ReadAllBytes(install.Backup).SequenceEqual(backup), "Failed repair changed the original backup");
        }
        install.Install(setup);
        VerifyInstalled(install);
        Check(Arguments(Settings(install)).SequenceEqual(new[] { "-Xmx1g", VehicleInstall.Assertions, install.AgentArgument }),
            "Repair failed to normalize duplicate references to the same Vehicle agent");
    }

    private static void Recovery(string dir)
    {
        var install = Fixture(dir, "{\"launchMode\":\"AUTO\",\"jvmArguments\":[\"-Xmx1g\"]}");
        install.Install(setup);
        using (File.Open(install.Settings, FileMode.Open, FileAccess.Read, FileShare.Read))
            ExpectFailure(() => install.Remove());
        VerifyInstalled(install);

        // The original download can still detach a missing agent without its backup.
        File.Delete(install.Manager);
        File.Delete(install.Agent);
        File.Delete(install.Backup);
        Directory.Delete(install.Folder);
        Check(install.Installed, "Broken JVM reference is not detectable");
        install.Remove();
        var result = Settings(install);
        Check(!install.Installed && (string)result["launchMode"] == "JVM" &&
            Arguments(result).SequenceEqual(new[] { "-Xmx1g", VehicleInstall.Assertions }),
            "Removal without a backup did not preserve unknown settings or detach the agent");
    }

    private static void Refusals(string dir)
    {
        var install = Fixture(dir, null);
        foreach (string text in new[] { "{", "{\"launchMode\":\"UNKNOWN\"}", "{\"jvmArguments\":true}",
                                        "{\"jvmArguments\":[\"-javaagent:another.jar\"]}" })
        {
            File.WriteAllText(install.Settings, text);
            ExpectFailure(() => install.Install(setup));
            Check(File.ReadAllText(install.Settings) == text && !File.Exists(install.Backup), "Invalid input changed");
        }
        File.WriteAllText(install.Settings, "{}");
        using (File.Open(install.Settings, FileMode.Open, FileAccess.Read, FileShare.Read))
            ExpectFailure(() => install.Install(setup));
        Check(File.ReadAllText(install.Settings) == "{}" && !File.Exists(install.Backup) &&
            !File.Exists(install.Manager) && !File.Exists(install.Agent), "Failed write left a partial installation");
        Directory.CreateDirectory(install.Folder);
        File.WriteAllText(install.Agent, "unmanaged");
        ExpectFailure(() => install.Install(setup));
        Check(File.ReadAllText(install.Agent) == "unmanaged", "An unmanaged agent was overwritten");
        File.Delete(install.Agent);
        File.WriteAllText(install.Backup, "{}");
        ExpectFailure(() => install.Install(setup));
        ExpectFailure(() => install.Remove());
        Check(File.ReadAllText(install.Backup) == "{}", "An unrelated backup was overwritten");
        File.Delete(install.Backup);
        File.Delete(Path.Combine(install.Launcher, "RuneLite.exe"));
        ExpectFailure(() => install.Install(setup));
        Check(!File.Exists(install.Backup), "Installation started without RuneLite");
    }

    [STAThread]
    public static void Main(string[] args)
    {
        setup = Assembly.LoadFile(Path.GetFullPath(args[0]));
        payload = File.ReadAllBytes(args[1]);
        var testRoot = Directory.CreateDirectory(Path.Combine(Root, Guid.NewGuid().ToString("N")));
        try
        {
            RoundTrip(Path.Combine(testRoot.FullName, "Round trip"));
            PreserveEdits(Path.Combine(testRoot.FullName, "Preserve"));
            Repair(Path.Combine(testRoot.FullName, "Repair"));
            Recovery(Path.Combine(testRoot.FullName, "Recovery"));
            Refusals(Path.Combine(testRoot.FullName, "Refusals"));
            UpdateTests.Run(Path.Combine(testRoot.FullName, "Updates"), setup);
        }
        finally
        {
            if (testRoot.Parent.FullName == Root && testRoot.Name.Length == 32) testRoot.Delete(true);
        }

        // Leave this fixture for LauncherSettingsProbe, which runs in a separate JVM.
        string fixture = Path.Combine(Root, "Local AppData");
        var existing = new VehicleInstall(fixture);
        if (existing.Installed) existing.Remove();
        var probe = Fixture(fixture, "{}");
        probe.Install(setup);
        VerifyInstalled(probe);
        Console.WriteLine("Installer tests passed. Isolated launcher fixture ready.");
    }
}
