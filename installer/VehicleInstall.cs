using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Text;
using System.Web.Script.Serialization;
using Json = System.Collections.Generic.Dictionary<string, object>;

internal sealed class VehicleInstall
{
    internal const string SetupName = "Vehicle-Setup.exe";
    internal const string Product = "Vehicle for RuneLite";
    internal const string Assertions = "-ea:net.runelite.client.externalplugins.ExternalPluginManager";
    private const string AgentPrefix = "-javaagent:";
    internal readonly string Launcher, Settings, Folder, Agent, Backup, Manager;
    internal string AgentArgument { get { return AgentPrefix + Agent; } }

    private static readonly UTF8Encoding Utf8 = new UTF8Encoding(false, true);
    private static readonly JavaScriptSerializer Serializer = new JavaScriptSerializer();

    internal VehicleInstall(string localAppData)
    {
        Launcher = Path.Combine(localAppData, "RuneLite");
        Settings = Path.Combine(Launcher, "settings.json");
        Folder = Path.Combine(localAppData, "Vehicle");
        Agent = Path.Combine(Folder, "vehicle-agent.jar");
        Backup = Path.Combine(Folder, "settings-backup.json");
        Manager = Path.Combine(Folder, SetupName);
    }

    internal bool Installed
    {
        get { return File.Exists(Backup) || Arguments(ReadSettings()).Any(IsVehicle); }
    }

    private bool IsVehicle(string argument)
    {
        if (!argument.StartsWith(AgentPrefix, StringComparison.OrdinalIgnoreCase)) return false;
        var path = argument.Substring(AgentPrefix.Length).Split('=')[0].Trim('"');
        return String.Equals(Path.GetFullPath(Path.Combine(Launcher, path)), Agent, StringComparison.OrdinalIgnoreCase);
    }

    private void CheckOwnership(List<string> args)
    {
        if (Directory.Exists(Folder) && (File.GetAttributes(Folder) & FileAttributes.ReparsePoint) != 0)
            throw new IOException("Vehicle's installation folder cannot be a link.");
        bool manager = File.Exists(Manager);
        if ((manager && FileVersionInfo.GetVersionInfo(Manager).ProductName != Product) ||
            (!manager && File.Exists(Backup) && !args.Any(IsVehicle)))
            throw new IOException("Unrecognized files already exist in " + Folder + ". Check them before continuing.");
    }

    internal static void RequireClosed()
    {
        foreach (var name in new[] { "RuneLite", "java", "javaw" })
        {
            foreach (var process in Process.GetProcessesByName(name))
            using (process)
            {
                if (name == "RuneLite" || process.MainWindowTitle.StartsWith("RuneLite", StringComparison.OrdinalIgnoreCase))
                    throw new IOException("Please close RuneLite, then try again. You can leave the Jagex Launcher open.");
            }
        }
    }

    private void CheckLauncher()
    {
        foreach (var file in new[] { "RuneLite.exe", "RuneLite.jar", @"jre\bin\java.exe", @"jre\bin\instrument.dll" })
        {
            if (!File.Exists(Path.Combine(Launcher, file)))
                throw new IOException("Could not find " + file + " in " + Launcher +
                    ". This preview requires the standard per-user RuneLite installation for Windows.");
        }
        if (Agent.Contains("=") || Encoding.Default.GetString(Encoding.Default.GetBytes(Agent)) != Agent)
            throw new IOException("The bundled Java runtime may not support this installer path. No changes were made.");
    }

    private static Json Parse(byte[] bytes)
    {
        try
        {
            var json = Serializer.DeserializeObject(Utf8.GetString(bytes).TrimStart('\uFEFF')) as Json;
            if (json != null) return json;
        }
        catch (ArgumentException) { }
        catch (InvalidOperationException) { }
        throw new InvalidDataException("Cannot read the launcher settings or their backup. Check the JSON before continuing.");
    }

    private Json ReadSettings()
    {
        return File.Exists(Settings) ? Parse(File.ReadAllBytes(Settings)) : new Json();
    }

    private static List<string> Arguments(Json settings)
    {
        object value;
        if (!settings.TryGetValue("jvmArguments", out value)) return new List<string>();
        var items = value as object[];
        if (items == null || !items.All(item => item is string))
            throw new InvalidDataException("RuneLite's jvmArguments must be a list of strings.");
        return items.Cast<string>().ToList();
    }

    private static string Mode(Json settings)
    {
        object value;
        if (!settings.TryGetValue("launchMode", out value)) return null;
        if (value is string && new[] { "AUTO", "JVM", "REFLECT", "FORK" }.Contains((string)value))
            return (string)value;
        throw new InvalidDataException("Unrecognized RuneLite launch mode. Check for an updated Vehicle installer.");
    }

    private static void Write(string path, byte[] data, bool replace)
    {
        // Stage on the destination volume so a failed write cannot truncate a working file.
        string stage = path + "." + Guid.NewGuid().ToString("N") + ".tmp";
        try
        {
            File.WriteAllBytes(stage, data);
            if (replace && File.Exists(path)) File.Replace(stage, path, null);
            else File.Move(stage, path);
        }
        finally { File.Delete(stage); }
    }

    private void SaveSettings(Json edited, byte[] before, byte[] exact = null)
    {
        if ((before == null && File.Exists(Settings)) ||
            (before != null && !before.SequenceEqual(File.ReadAllBytes(Settings))))
            throw new IOException("RuneLite settings changed during setup. Close RuneLite and try again.");
        Write(Settings, exact ?? Utf8.GetBytes(Serializer.Serialize(edited)), before != null);
    }

    internal static byte[] Payload(Assembly setup)
    {
        using (var resource = setup.GetManifestResourceStream("vehicle-agent.jar"))
        using (var buffer = new MemoryStream())
        {
            if (resource == null) throw new InvalidDataException("This setup file has no Vehicle agent.");
            resource.CopyTo(buffer);
            return buffer.ToArray();
        }
    }

    internal void Install(Assembly setup)
    {
        CheckLauncher();
        byte[] before = File.Exists(Settings) ? File.ReadAllBytes(Settings) : null;
        var current = before == null ? new Json() : Parse(before);
        var args = Arguments(current);
        CheckOwnership(args);
        Mode(current);
        bool repair = File.Exists(Backup);
        if (repair) args.RemoveAll(IsVehicle);
        if (args.Any(arg => arg.StartsWith(AgentPrefix, StringComparison.OrdinalIgnoreCase)))
            throw new IOException("A Java agent is already configured. Vehicle will not replace or combine agents. " +
                "If you lost the Vehicle backup, use Uninstall first.");
        if (!repair && File.Exists(Agent))
            throw new IOException("Unmanaged files already exist in " + Folder + ". Check them before installing.");
        if (repair) ValidateBackup();

        if (!args.Contains(Assertions)) args.Add(Assertions);
        args.Add(AgentArgument);
        current["jvmArguments"] = args.ToArray();
        current["launchMode"] = "JVM";

        Directory.CreateDirectory(Folder);
        // A JSON null backup denotes a fresh launcher with no settings.json yet.
        if (!repair) Write(Backup, before ?? Utf8.GetBytes("null"), false);
        try
        {
            // The JVM treats a missing agent as fatal. Publish settings last.
            InstallFiles(setup, repair, () => SaveSettings(current, before));
        }
        catch
        {
            if (!repair) File.Delete(Backup);
            throw;
        }
    }

    // Downloaded releases never create a new installation or rewrite launcher preferences.
    internal void ApplyUpdate(Assembly newer)
    {
        CheckLauncher();
        var args = Arguments(ReadSettings());
        CheckOwnership(args);
        if (!File.Exists(Backup) || !File.Exists(Manager) || !File.Exists(Agent) || !args.Any(IsVehicle))
            throw new IOException("Vehicle is no longer installed correctly. Run setup to repair it first.");
        ValidateBackup();
        InstallFiles(newer, true);
    }

    private void InstallFiles(Assembly setup, bool replaceAgent, Action publishSettings = null)
    {
        byte[] payload = Payload(setup);
        bool sameManager = String.Equals(setup.Location, Manager, StringComparison.OrdinalIgnoreCase);
        byte[] oldManager = !sameManager && File.Exists(Manager) ? File.ReadAllBytes(Manager) : null;
        byte[] oldAgent = replaceAgent && File.Exists(Agent) ? File.ReadAllBytes(Agent) : null;
        if (!sameManager) Write(Manager, File.ReadAllBytes(setup.Location), oldManager != null);
        // If the JAR or settings are locked, unwind only the writes that succeeded.
        try
        {
            Write(Agent, payload, oldAgent != null);
            if (publishSettings == null) return;
            try { publishSettings(); }
            catch
            {
                Restore(Agent, oldAgent);
                throw;
            }
        }
        catch
        {
            if (!sameManager) Restore(Manager, oldManager);
            throw;
        }
    }

    private static void Restore(string path, byte[] previous)
    {
        if (previous == null) File.Delete(path);
        else Write(path, previous, true);
    }

    private void ValidateBackup()
    {
        byte[] ignored;
        ReadBackup(out ignored);
    }

    private Json ReadBackup(out byte[] data)
    {
        data = File.ReadAllBytes(Backup);
        if (data.SequenceEqual(Utf8.GetBytes("null")))
        {
            data = null;
            return new Json();
        }
        Json settings = Parse(data);
        Mode(settings);
        Arguments(settings);
        return settings;
    }

    // Return true if the running copy of setup must be left in place.
    internal bool Remove()
    {
        bool hasBackup = File.Exists(Backup);
        var before = File.Exists(Settings) ? File.ReadAllBytes(Settings) : null;
        var current = before == null ? new Json() : Parse(before);
        var args = Arguments(current);
        CheckOwnership(args);
        if (!hasBackup && !args.Any(IsVehicle)) return false;
        byte[] originalBytes = null;
        var original = hasBackup ? ReadBackup(out originalBytes) : new Json();
        if (before != null)
        {
            args.RemoveAll(IsVehicle);
            if (hasBackup && !Arguments(original).Contains(Assertions)) args.Remove(Assertions);
            if (args.Count == 0 && !original.ContainsKey("jvmArguments")) current.Remove("jvmArguments");
            else current["jvmArguments"] = args.ToArray();

            // Keep any mode the user chose after installation, and all unrelated settings.
            if (hasBackup && Mode(current) == "JVM")
            {
                if (original.ContainsKey("launchMode")) current["launchMode"] = Mode(original);
                else current.Remove("launchMode");
            }
            if (hasBackup && originalBytes == null && current.Count == 0)
            {
                if (!before.SequenceEqual(File.ReadAllBytes(Settings)))
                    throw new IOException("Settings changed during removal. Close RuneLite and try again.");
                File.Delete(Settings);
            }
            else
            {
                bool unchanged = Serializer.Serialize(current) == Serializer.Serialize(original);
                SaveSettings(current, before, unchanged ? originalBytes : null);
            }
        }
        if (!hasBackup && !File.Exists(Manager)) return false;
        // Stop referencing the agent before deleting it, even if interrupted.
        File.Delete(Agent);
        ReleaseUpdate.ClearStaging(this);
        bool runningHere = String.Equals(Assembly.GetEntryAssembly().Location, Manager, StringComparison.OrdinalIgnoreCase);
        if (!runningHere) File.Delete(Manager);
        File.Delete(Backup);
        if (Directory.Exists(Folder) && !Directory.EnumerateFileSystemEntries(Folder).Any())
            Directory.Delete(Folder);
        return runningHere;
    }
}
