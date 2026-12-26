using System;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Reflection;
using System.Security.Cryptography;
using System.Threading;
using System.Threading.Tasks;

internal static class UpdateTests
{
    internal static void Run(string root, Assembly setup)
    {
        CheckTags();
        CheckDownloads();
        CheckSignatures(setup);
        CheckUpdate(root, setup);
        Console.WriteLine("Release verification and local update tests passed.");
    }

    private sealed class GitHubFixture : HttpMessageHandler
    {
        internal string Redirect = "https://release-assets.githubusercontent.com/fake-asset";

        protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken token)
        {
            if (request.RequestUri.Host == "github.com")
            {
                var redirect = new HttpResponseMessage(HttpStatusCode.Found);
                redirect.Headers.Location = new Uri(Redirect);
                return Task.FromResult(redirect);
            }
            Check(request.RequestUri.Host == "release-assets.githubusercontent.com", "Contacted unexpected host");
            return Task.FromResult(new HttpResponseMessage(HttpStatusCode.OK) {
                Content = new ByteArrayContent(new byte[] { 1, 2, 3 })
            });
        }
    }

    private static void CheckDownloads()
    {
        var fixture = new GitHubFixture();
        using (var http = new HttpClient(fixture))
        {
            const string url = "https://github.com/nullala/vehicle/releases/download/v1.2.3/Vehicle-Setup.exe.sig";
            Func<int, byte[]> get = limit => ReleaseUpdate.Download(http, url, limit, CancellationToken.None).GetAwaiter().GetResult();
            Check(get(3).Length == 3, "GitHub asset redirect failed");
            RejectRelease(() => get(2));
            foreach (string destination in new[] { "http://github.com/test", "https://github.com.example.org/test",
                "https://example.org@github.com/test", "https://github.com:8443/test", url })
            {
                fixture.Redirect = destination;
                RejectRelease(() => get(3));
            }
        }
    }

    private static void Check(bool condition, string message)
    {
        if (!condition) throw new Exception(message);
    }

    private static void RejectRelease(Action action)
    {
        try { action(); }
        catch (InvalidDataException) { return; }
        throw new Exception("Invalid release was accepted");
    }

    private static void CheckTags()
    {
        Check(ReleaseUpdate.ParseTag("v0.12.65534") == new Version(0, 12, 65534, 0), "Incorrect release version");
        foreach (string tag in new[] { "", "1.2.3", "v1.2", "v1.2.3.4", "v1.2.3-preview", "v1.2.3\n",
            "v01.2.3", "v1.02.3", "v1.2.03", "v1.-1.2", "v65535.0.0", "v1.999999999999999.0" })
            RejectRelease(() => ReleaseUpdate.ParseTag(tag));
    }

    private static void CheckSignatures(Assembly setup)
    {
        var info = FileVersionInfo.GetVersionInfo(setup.Location);
        var expected = new Version(info.FileMajorPart, info.FileMinorPart, info.FileBuildPart, info.FilePrivatePart);
        var previous = new Version(0, 0, 0, 0);
        var wrong = new Version(expected.Major, expected.Minor, expected.Build == 65534 ? 1 : expected.Build + 1, 0);
        byte[] bytes = File.ReadAllBytes(setup.Location);
        using (var key = new RSACryptoServiceProvider(2048, new CspParameters(24)))
        {
            key.PersistKeyInCsp = false;
            string publicKey = key.ToXmlString(false);
            byte[] signature = key.SignData(bytes, "SHA256");
            ReleaseUpdate.Verify(publicKey, bytes, signature, setup.Location, expected, previous);
            RejectRelease(() => ReleaseUpdate.Verify(publicKey, bytes, signature, setup.Location, expected, expected));
            RejectRelease(() => ReleaseUpdate.Verify(publicKey, bytes, signature, setup.Location, wrong, previous));
            RejectRelease(() => ReleaseUpdate.Verify(publicKey, bytes, new byte[1], setup.Location, expected, previous));
            bytes[bytes.Length / 2] ^= 1;
            RejectRelease(() => ReleaseUpdate.Verify(publicKey, bytes, signature, setup.Location, expected, previous));
        }
    }

    private static void CheckUpdate(string root, Assembly setup)
    {
        var install = InstallerTests.Fixture(root, "{ \"launchMode\": \"AUTO\", \"jvmArguments\": [\"-Xmx2g\"] }");
        install.Install(setup);
        InstallerTests.ChangeAgentSpelling(install);
        var settings = File.ReadAllBytes(install.Settings);
        var backup = File.ReadAllBytes(install.Backup);
        // Keep a valid PE with a distinct payload so the rollback assertion can catch a missing restore.
        File.AppendAllText(install.Manager, "old installer");
        var manager = File.ReadAllBytes(install.Manager);

        File.WriteAllText(install.Agent, "old agent");
        using (File.Open(install.Agent, FileMode.Open, FileAccess.Read, FileShare.Read))
            InstallerTests.ExpectFailure(() => install.ApplyUpdate(setup));
        Check(File.ReadAllText(install.Agent) == "old agent" && File.ReadAllBytes(install.Manager).SequenceEqual(manager),
            "Failed update did not retain the previous installation");

        install.ApplyUpdate(setup);
        Check(File.ReadAllBytes(install.Manager).SequenceEqual(File.ReadAllBytes(setup.Location)), "Update did not install the new manager");
        Check(File.ReadAllBytes(install.Agent).SequenceEqual(VehicleInstall.Payload(setup)), "Update did not install the new agent");
        Check(File.ReadAllBytes(install.Settings).SequenceEqual(settings) && File.ReadAllBytes(install.Backup).SequenceEqual(backup),
            "An update rewrote settings or replaced the original backup");

        File.Delete(install.Backup);
        File.WriteAllText(install.Agent, "keep me");
        InstallerTests.ExpectFailure(() => install.ApplyUpdate(setup));
        Check(File.ReadAllText(install.Agent) == "keep me" && !File.Exists(install.Backup) &&
            File.ReadAllBytes(install.Settings).SequenceEqual(settings), "Update changed a damaged installation");
    }
}
