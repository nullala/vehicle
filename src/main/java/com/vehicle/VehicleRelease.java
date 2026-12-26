package com.vehicle;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/** GitHub supplies the notice only. Setup independently downloads and verifies the selected version. */
final class VehicleRelease {
    static final String VERSION_PROPERTY = "vehicle.agent.version";
    static final String SETUP = "Vehicle-Setup.exe";
    private static final String LATEST = "https://api.github.com/repos/nullala/vehicle/releases/latest";
    private static final Pattern VERSION = Pattern.compile("(?:0|[1-9][0-9]{0,4})(?:\\.(?:0|[1-9][0-9]{0,4})){2}");
    private static final long MAX_METADATA_BYTES = 256 * 1024;

    @SerializedName("tag_name")
    private String tag;
    private Boolean draft;
    private Boolean prerelease;
    private String body;
    private Asset[] assets;

    private static final class Asset {
        private String name;
        private String state;
    }

    static Call latest(OkHttpClient http) {
        Request request = new Request.Builder()
                .url(LATEST)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Vehicle-Update-Check")
                .build();
        return http.newBuilder().followRedirects(false).callTimeout(10, TimeUnit.SECONDS).build().newCall(request);
    }

    @Nullable
    static VehicleRelease newerRelease(Response response, Gson gson, String installed) throws IOException {
        ResponseBody data = response.body();
        if (response.code() != 200 || data == null || data.source().request(MAX_METADATA_BYTES + 1)) {
            return null;
        }
        VehicleRelease release = gson.fromJson(data.charStream(), VehicleRelease.class);
        if (release == null || !Boolean.FALSE.equals(release.draft) || !Boolean.FALSE.equals(release.prerelease)
                || !isNewer(release.tag, installed) || release.assets == null) {
            return null;
        }
        boolean setup = false;
        boolean signature = false;
        for (Asset asset : release.assets) {
            if (asset != null && "uploaded".equals(asset.state)) {
                setup |= SETUP.equals(asset.name);
                signature |= (SETUP + ".sig").equals(asset.name);
            }
        }
        return setup && signature ? release : null;
    }

    static boolean isNewer(String tag, String installed) {
        if (tag == null || !tag.startsWith("v") || !VERSION.matcher(tag.substring(1)).matches()
                || installed == null || !VERSION.matcher(installed).matches()) {
            return false;
        }
        String[] next = tag.substring(1).split("\\.");
        String[] current = installed.split("\\.");
        int comparison = 0;
        for (int i = 0; i < next.length; i++) {
            int a = Integer.parseInt(next[i]);
            int b = Integer.parseInt(current[i]);
            if (a > 65534 || b > 65534) {
                return false;
            }
            if (comparison == 0) {
                comparison = Integer.compare(a, b);
            }
        }
        return comparison > 0;
    }

    String tag() {
        return tag;
    }

    String notes() {
        String text = body == null ? "" : body.replaceAll("\\s+", " ").strip();
        return text.length() > 240 ? text.substring(0, 237) + "..." : text;
    }
}
