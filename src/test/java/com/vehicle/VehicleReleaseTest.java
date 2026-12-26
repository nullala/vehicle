package com.vehicle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Test;

public class VehicleReleaseTest {
    private static final String RELEASE = "{\"tag_name\":\"v1.10.0\",\"draft\":false,\"prerelease\":false,"
            + "\"body\":\"Lights\\nand wheels\",\"assets\":["
            + "{\"name\":\"Vehicle-Setup.exe\",\"state\":\"uploaded\"},"
            + "{\"name\":\"Vehicle-Setup.exe.sig\",\"state\":\"uploaded\"}]}";

    // Intercept every call before DNS or a socket. Never contact GitHub from a test.
    private static VehicleRelease check(int status, String json) throws IOException {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            assertEquals("https://api.github.com/repos/nullala/vehicle/releases/latest", chain.request().url().toString());
            assertNull(chain.request().header("Authorization"));
            return new Response.Builder()
                    .request(chain.request()).code(status).protocol(Protocol.HTTP_1_1).message("Fixture")
                    .body(ResponseBody.create(MediaType.get("application/json"), json)).build();
        }).build();
        try (Response response = VehicleRelease.latest(client).execute()) {
            return VehicleRelease.newerRelease(response, new Gson(), "1.9.3");
        }
    }

    @Test
    public void announcesANewerReleaseWithBothUploadedAssets() throws IOException {
        VehicleRelease release = check(200, RELEASE);
        assertNotNull(release);
        assertEquals("v1.10.0", release.tag());
        assertEquals("Lights and wheels", release.notes());
    }

    @Test
    public void skipsDraftsPreviewsMissingAssetsAndUnavailableMetadata() throws IOException {
        assertNull(check(200, RELEASE.replace("draft\":false", "draft\":true")));
        assertNull(check(200, RELEASE.replace("prerelease\":false", "prerelease\":true")));
        assertNull(check(200, RELEASE.replace(".sig", ".txt")));
        assertNull(check(200, RELEASE.replace("uploaded", "new")));
        assertNull(check(200, RELEASE.replace("v1.10.0", "v1.9.3")));
        assertNull(check(200, RELEASE + " ".repeat(256 * 1024)));
        assertNull(check(404, "{}"));
        assertNull(check(403, RELEASE));
    }

    @Test
    public void onlyCanonicalAndStrictlyNewerStableTagsQualify() {
        assertTrue(VehicleRelease.isNewer("v2.0.0", "1.99.9"));
        assertTrue(VehicleRelease.isNewer("v1.9.10", "1.9.9"));
        for (String tag : List.of("v1.9.3", "v1.8.100", "2.0.0", "v02.0.0", "v2.5", "v2.0.0-beta",
                "v2.0.0 --other", "v9.99999.0", "v2.0.1/../file", "v2.1.0\n")) {
            assertFalse(tag, VehicleRelease.isNewer(tag, "1.9.3"));
        }
        assertFalse(VehicleRelease.isNewer("v2.0.0", "unknown"));
        assertFalse(VehicleRelease.isNewer(null, "1.9.3"));
    }

    @Test
    public void handoffUsesTheLocalManagerAndOnlyBasicWindowsPaths() {
        Path manager = Path.of("Local AppData", "Vehicle", "Vehicle-Setup.exe");
        ProcessBuilder handoff = VehicleUpdates.updater(manager, "v1.10.0");
        assertEquals(List.of(manager.toString(), "--update-on-exit", Long.toString(ProcessHandle.current().pid()),
                "v1.10.0"), handoff.command());
        assertEquals(manager.getParent().toFile(), handoff.directory());
        Set<String> allowed = Set.of("SystemRoot", "WINDIR", "LOCALAPPDATA", "APPDATA", "USERPROFILE", "TEMP", "TMP");
        assertTrue(allowed.containsAll(handoff.environment().keySet()));
    }
}
