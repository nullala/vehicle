using System;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Reflection;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using System.Threading;
using System.Threading.Tasks;

// An update is always for one exact, user-selected release of this repository.
// No executable paths or download URLs are accepted from the GitHub API or command line.
internal static class ReleaseUpdate
{
    private const string Releases = "https://github.com/nullala/vehicle/releases/download/";
    internal const string FinishOption = "--finish-update";
    private const int MaxInstallerBytes = 8 * 1024 * 1024;
    private const int MaxSignatureBytes = 1024;
    private static readonly string[] Hosts = { "github.com", "release-assets.githubusercontent.com",
        "objects.githubusercontent.com", "github-releases.githubusercontent.com" };

    internal static Version ParseTag(string tag)
    {
        if (tag == null || !Regex.IsMatch(tag, @"\Av(?:0|[1-9][0-9]{0,4})(?:\.(?:0|[1-9][0-9]{0,4})){2}\z"))
            throw new InvalidDataException("Expected a stable release tag such as v1.2.3.");
        var v = new Version(tag.Substring(1) + ".0");
        if (v.Major > 65534 || v.Minor > 65534 || v.Build > 65534)
            throw new InvalidDataException("Unsupported release version.");
        return v;
    }

    internal static Version FileVersion(string path)
    {
        var info = FileVersionInfo.GetVersionInfo(path);
        if (info.ProductName != VehicleInstall.Product)
            throw new InvalidDataException("This file is not a Vehicle installer.");
        return new Version(info.FileMajorPart, info.FileMinorPart, info.FileBuildPart, info.FilePrivatePart);
    }

    private static string SigningKey()
    {
        using (var input = Assembly.GetExecutingAssembly().GetManifestResourceStream("release-public.xml"))
        using (var reader = new StreamReader(input))
            return reader.ReadToEnd();
    }

    private static void VerifySignature(string publicXml, byte[] binary, byte[] signature)
    {
        using (var key = new RSACryptoServiceProvider(new CspParameters(24) { Flags = CspProviderFlags.CreateEphemeralKey }))
        {
            key.FromXmlString(publicXml);
            if (signature.Length != key.KeySize / 8 || !key.VerifyData(binary, "SHA256", signature))
                throw new InvalidDataException("Vehicle rejected the release signature. The installed version was kept.");
        }
    }

    internal static void Verify(string publicXml, byte[] binary, byte[] signature, string path,
        Version expected, Version installed)
    {
        if (expected <= installed) throw new InvalidDataException("This update is not newer than the installed version.");
        VerifySignature(publicXml, binary, signature);
        CheckStagedFile(path, binary, expected);
    }

    private static void CheckStagedFile(string path, byte[] verifiedBytes, Version expected)
    {
        if (FileVersion(path) != expected || !verifiedBytes.SequenceEqual(File.ReadAllBytes(path)))
            throw new InvalidDataException("The downloaded installer does not match the selected release.");
    }

    internal static async Task<byte[]> Download(HttpClient client, string url, int limit, CancellationToken cancel)
    {
        var uri = new Uri(url);
        for (int redirects = 0; redirects < 4; redirects++)
        {
            if (uri.Scheme != Uri.UriSchemeHttps || !uri.IsDefaultPort || uri.UserInfo != "" || !Hosts.Contains(uri.Host))
                throw new InvalidDataException("Unexpected release download location.");
            using (var response = await client.GetAsync(uri, HttpCompletionOption.ResponseHeadersRead, cancel))
            {
                if ((int)response.StatusCode >= 300 && (int)response.StatusCode < 400 && response.Headers.Location != null)
                {
                    uri = new Uri(uri, response.Headers.Location);
                    continue;
                }
                response.EnsureSuccessStatusCode();
                return await ReadLimited(response.Content, limit, cancel);
            }
        }
        throw new InvalidDataException("Too many redirects downloading Vehicle.");
    }

    private static async Task<byte[]> ReadLimited(HttpContent content, int limit, CancellationToken cancel)
    {
        if (content.Headers.ContentLength > limit) throw new InvalidDataException("Update too large.");
        using (var source = await content.ReadAsStreamAsync())
        using (var buffer = new MemoryStream())
        {
            byte[] block = new byte[16384];
            int count;
            while ((count = await source.ReadAsync(block, 0, block.Length, cancel)) != 0)
            {
                if (buffer.Length + count > limit) throw new InvalidDataException("Update too large.");
                buffer.Write(block, 0, count);
            }
            return buffer.ToArray();
        }
    }

    private static string StagedInstaller(VehicleInstall install)
    {
        string folder = Path.Combine(install.Folder, "pending-update");
        foreach (string directory in new[] { install.Folder, folder })
            if (Directory.Exists(directory) && (File.GetAttributes(directory) & FileAttributes.ReparsePoint) != 0)
                throw new IOException("Cannot use a linked directory for Vehicle updates.");
        return Path.Combine(folder, VehicleInstall.SetupName);
    }

    internal static void ClearStaging(VehicleInstall install)
    {
        var path = StagedInstaller(install);
        var folder = Path.GetDirectoryName(path);
        if (!Directory.Exists(folder)) return;
        File.Delete(path);
        File.Delete(path + ".sig");
        if (!Directory.EnumerateFileSystemEntries(folder).Any()) Directory.Delete(folder);
    }

    internal static async Task DownloadAndStart(VehicleInstall install, string tag, CancellationToken cancel)
    {
        var expected = ParseTag(tag);
        var installed = FileVersion(install.Manager);
        if (expected <= installed || !install.Installed || !File.Exists(install.Backup))
            throw new IOException("Vehicle is already up to date or needs repair.");
        string url = Releases + tag + "/" + VehicleInstall.SetupName;
        ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12;
        using (var client = new HttpClient(new HttpClientHandler { AllowAutoRedirect = false, UseCookies = false }))
        {
            client.DefaultRequestHeaders.UserAgent.ParseAdd("Vehicle-Setup/" + installed.ToString(3));
            var signature = await Download(client, url + ".sig", MaxSignatureBytes, cancel);
            var binary = await Download(client, url, MaxInstallerBytes, cancel);
            cancel.ThrowIfCancellationRequested();
            VehicleInstall.RequireClosed();
            VerifySignature(SigningKey(), binary, signature);
            StageAndStart(install, tag, expected, binary, signature);
        }
    }

    private static void StageAndStart(VehicleInstall install, string tag, Version expected, byte[] binary, byte[] signature)
    {
        string path = StagedInstaller(install);
        ClearStaging(install);
        Directory.CreateDirectory(Path.GetDirectoryName(path));
        try
        {
            WriteNew(path, binary);
            WriteNew(path + ".sig", signature);
            // Keep the authenticated bytes locked until Windows opens the executable.
            using (File.Open(path, FileMode.Open, FileAccess.Read, FileShare.Read))
            using (var self = Process.GetCurrentProcess())
            {
                CheckStagedFile(path, binary, expected);
                var start = new ProcessStartInfo(path, FinishOption + " " + self.Id + " " + tag) {
                    UseShellExecute = false,
                    WorkingDirectory = Path.GetDirectoryName(path)
                };
                using (var child = Process.Start(start))
                    if (child == null) throw new IOException("Could not start the verified update.");
            }
        }
        catch
        {
            ClearStaging(install);
            throw;
        }
    }

    private static void WriteNew(string path, byte[] data)
    {
        using (var output = new FileStream(path, FileMode.CreateNew, FileAccess.Write))
            output.Write(data, 0, data.Length);
    }

    internal static void Finish(VehicleInstall install, string tag)
    {
        var setup = Assembly.GetExecutingAssembly();
        if (!String.Equals(setup.Location, StagedInstaller(install), StringComparison.OrdinalIgnoreCase))
            throw new IOException("Updates must be started from the installed Vehicle manager.");
        Verify(SigningKey(), File.ReadAllBytes(setup.Location), File.ReadAllBytes(setup.Location + ".sig"),
            setup.Location, ParseTag(tag), FileVersion(install.Manager));
        VehicleInstall.RequireClosed();
        install.ApplyUpdate(setup);
    }
}
