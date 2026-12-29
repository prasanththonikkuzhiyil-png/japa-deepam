package com.accesstechhub.japadeepam;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * The in-app update, the same way the Access Tech Hub Screen Reader does it: ask GitHub for the
 * newest release of this app, compare its build number with the one installed, download the APK,
 * check it really is this app, then hand it to the system installer so it installs over the old
 * one and every count and setting stays.
 *
 * The newest release is read from the small version.json every release carries, because that is a
 * plain file with no rate limit. GitHub's API allows sixty calls an hour per address, and on a
 * carrier's shared address that runs out while nothing is wrong, which is what happened to the
 * owner on build 77. The API is still asked when that file cannot be read, so an older release with
 * no version.json still works.
 *
 * Nothing is published into the repository until the owner says so, so a repository with no
 * releases yet answers "up to date" rather than an error.
 */
final class Update {

    /** The public repository that will hold the releases. */
    static final String REPO = "prasanththonikkuzhiyil-png/japa-deepam";
    /**
     * The file the release carries: {"build":78,"version":"78","apk":"Japa.Deepam.apk","url":"...",
     * "notes":"Build 78"}. The same address for every release, so nothing here changes when a build
     * is published, and no rate limit.
     */
    private static final String VERSION_JSON =
            "https://github.com/" + REPO + "/releases/latest/download/version.json";
    /** The fallback: the API, for a release that carries no version.json. */
    private static final String LATEST = "https://api.github.com/repos/" + REPO + "/releases/latest";
    private static final String APK = "JapaDeepam-update.apk";

    /** What a check found: the build, where to get it, and what the release says changed. */
    static final class Found {
        final int build;
        final String url;
        final String notes;
        final boolean failed;
        /** The APK's SHA-256 as version.json states it, or "" when the file does not carry one. */
        final String sha256;

        Found(int build, String url, String notes, boolean failed) {
            this(build, url, notes, failed, "");
        }

        Found(int build, String url, String notes, boolean failed, String sha256) {
            this.build = build;
            this.url = url == null ? "" : url;
            this.notes = notes == null ? "" : notes;
            this.failed = failed;
            this.sha256 = sha256 == null ? "" : sha256.trim().toLowerCase(java.util.Locale.US);
        }
    }

    /** One download in flight, so it can be called off from the screen. */
    static final class Download {
        private volatile boolean cancelled;

        void cancel() { cancelled = true; }

        boolean cancelled() { return cancelled; }
    }

    interface Checked {
        void on(Found found);
    }

    interface Progress {
        void on(int percent);
    }

    interface Downloaded {
        void on(File apk);
    }

    /** What happened when the downloaded file was given to the installer. */
    static final int INSTALL_STARTED = 1;
    static final int NEEDS_PERMISSION = 2;
    static final int NOT_OUR_BUILD = 3;
    static final int NO_SETTING = 4;

    private Update() { }

    /** The build number of the app that is installed right now. */
    static int installedBuild(Context c) {
        try {
            return (int) c.getPackageManager().getPackageInfo(c.getPackageName(), 0).getLongVersionCode();
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Asks GitHub, off the main thread, then answers on the main thread. */
    static void check(final Context c, final Checked back) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Found found;
            try {
                found = ask();
            } catch (Throwable t) {
                found = new Found(0, "", "", true);
            }
            final Found answer = found;
            main.post(() -> back.on(answer));
        }, "update-check").start();
    }

    /**
     * version.json first, the API only if that file cannot be read. Only a real answer from the file
     * counts: anything less falls through, and if the API fails too the check is a failure.
     */
    private static Found ask() {
        try {
            Found fromFile = askVersionFile();
            if (fromFile != null) return fromFile;
        } catch (Throwable ignored) {
            // the file is not there, or not readable: the API may still answer
        }
        try {
            return askApi();
        } catch (Throwable t) {
            return new Found(0, "", "", true);
        }
    }

    /**
     * The release's own version.json: build and url are all it needs. Answers null when the file is
     * not there or does not carry a build and an apk address, so the API is asked instead.
     */
    private static Found askVersionFile() throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(VERSION_JSON).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "JapaDeepam");
            conn.setInstanceFollowRedirects(true);
            if (conn.getResponseCode() != 200) return null;
            JSONObject file = new JSONObject(read(conn.getInputStream()));
            int build = file.optInt("build", 0);
            String url = file.optString("url", "").trim();
            if (build <= 0 || url.isEmpty()) return null;
            return new Found(build, url, file.optString("notes", ""), false,
                    file.optString("sha256", ""));
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** The older way: GitHub's API, for a release that carries no version.json. */
    private static Found askApi() throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(LATEST).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "JapaDeepam");
            int code = conn.getResponseCode();
            // a repository with nothing published yet is not an error: there is nothing to get
            if (code == 404) return new Found(0, "", "", false);
            if (code != 200) return new Found(0, "", "", true);
            String body = read(conn.getInputStream());
            JSONObject release = new JSONObject(body);
            int build = buildOf(release);
            String url = "";
            JSONArray assets = release.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) continue;
                    String name = asset.optString("name", "");
                    if (name.toLowerCase(java.util.Locale.US).endsWith(".apk")) {
                        url = asset.optString("browser_download_url", "");
                        break;
                    }
                }
            }
            return new Found(build, url, release.optString("body", ""), false);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** The build number a release stands for: v24, 24, or "Japa Deepam 24". */
    private static int buildOf(JSONObject release) {
        String[] candidates = {
                release.optString("tag_name", ""),
                release.optString("name", ""),
                release.optString("body", "")
        };
        for (String text : candidates) {
            StringBuilder digits = new StringBuilder();
            for (int i = 0; i < text.length(); i++) {
                char ch = text.charAt(i);
                if (ch >= '0' && ch <= '9') {
                    digits.append(ch);
                } else if (digits.length() > 0) {
                    break;
                }
            }
            if (digits.length() > 0) {
                try {
                    return Integer.parseInt(digits.toString());
                } catch (NumberFormatException ignored) {
                    // keep looking in the next field
                }
            }
        }
        return 0;
    }

    private static String read(InputStream in) throws Exception {
        try (InputStream stream = in) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = stream.read(buffer)) != -1) out.write(buffer, 0, n);
            return out.toString("UTF-8");
        }
    }

    /**
     * Downloads the APK into the app's own cache, reporting whole percent steps. When the release
     * states a SHA-256 the file must match it: a download cut short or corrupted is deleted and
     * reported as a failure, never handed to the installer.
     */
    static Download download(final Context c, final String url, final String expectedSha256,
                             final Progress progress, final Downloaded done) {
        final Handler main = new Handler(Looper.getMainLooper());
        final Download task = new Download();
        new Thread(() -> {
            File out = new File(c.getCacheDir(), APK);
            boolean ok = false;
            try {
                // the previous file goes first, so one file is ever kept
                if (out.exists() && !out.delete()) {
                    // a stale file we cannot remove is replaced below anyway
                }
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "JapaDeepam");
                int code = conn.getResponseCode();
                if (code != 200) throw new java.io.IOException("HTTP " + code);
                long total = conn.getContentLengthLong();
                try (InputStream in = conn.getInputStream();
                     OutputStream to = new FileOutputStream(out)) {
                    byte[] buffer = new byte[16384];
                    long got = 0;
                    int lastPercent = -1;
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        if (task.cancelled()) break;
                        to.write(buffer, 0, n);
                        got += n;
                        if (total > 0) {
                            int percent = (int) (got * 100 / total);
                            if (percent != lastPercent) {
                                lastPercent = percent;
                                final int p = percent;
                                main.post(() -> progress.on(p));
                            }
                        }
                    }
                    to.flush();
                }
                conn.disconnect();
                ok = !task.cancelled() && out.length() > 0;
                if (task.cancelled()) out.delete();
                if (ok && expectedSha256 != null && !expectedSha256.trim().isEmpty()) {
                    String got = sha256(out);
                    if (!expectedSha256.trim().equalsIgnoreCase(got)) {
                        ok = false;
                        out.delete();
                    }
                }
            } catch (Throwable t) {
                ok = false;
            }
            final boolean good = ok;
            main.post(() -> done.on(good ? out : null));
        }, "update-download").start();
        return task;
    }

    /** The SHA-256 of a file in lower-case hex, or "" when it cannot be read. */
    static String sha256(File file) {
        try (InputStream in = new FileInputStream(file)) {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest.digest()) sb.append(String.format(java.util.Locale.US, "%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    /** True when this phone lets this app install apps at all. */
    static boolean mayInstall(Context c) {
        try {
            return c.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable t) {
            return true;
        }
    }

    /** The system screen where that permission is given for this app. */
    static boolean askToInstall(Context c) {
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
            intent.setData(android.net.Uri.parse("package:" + c.getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(intent);
            return true;
        } catch (Throwable t) {
            try {
                Intent all = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                all.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(all);
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    /** Checks the file really is this app, signed with this app's key, then installs it. */
    static int install(Context c, File apk) {
        if (!isOurs(c, apk)) return NOT_OUR_BUILD;
        if (!mayInstall(c)) {
            return askToInstall(c) ? NEEDS_PERMISSION : NO_SETTING;
        }
        try {
            PackageInstaller installer = c.getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            int id = installer.createSession(params);
            PackageInstaller.Session session = installer.openSession(id);
            try {
                try (InputStream in = new FileInputStream(apk);
                     OutputStream out = session.openWrite("japa-deepam.apk", 0, apk.length())) {
                    byte[] buffer = new byte[16384];
                    int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                    session.fsync(out);
                }
                Intent result = new Intent(InstallReceiver.ACTION);
                result.setPackage(c.getPackageName());
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (android.os.Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
                PendingIntent pending = PendingIntent.getBroadcast(c, 1, result, flags);
                session.commit(pending.getIntentSender());
            } finally {
                session.close();
            }
            return INSTALL_STARTED;
        } catch (Throwable t) {
            return NOT_OUR_BUILD;
        }
    }

    /** Same package name and the same signing certificate as the app that is installed. */
    private static boolean isOurs(Context c, File apk) {
        try {
            PackageManager pm = c.getPackageManager();
            PackageInfo downloaded = pm.getPackageArchiveInfo(apk.getAbsolutePath(),
                    PackageManager.GET_SIGNING_CERTIFICATES);
            if (downloaded == null || !c.getPackageName().equals(downloaded.packageName)) return false;
            PackageInfo installed = pm.getPackageInfo(c.getPackageName(),
                    PackageManager.GET_SIGNING_CERTIFICATES);
            Signature[] ours = signatures(installed);
            Signature[] theirs = signatures(downloaded);
            if (ours == null || theirs == null || ours.length == 0 || theirs.length == 0) return false;
            for (Signature mine : ours) {
                for (Signature other : theirs) {
                    if (mine.equals(other)) return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Signature[] signatures(PackageInfo info) {
        if (info == null || info.signingInfo == null) return null;
        return info.signingInfo.hasMultipleSigners()
                ? info.signingInfo.getApkContentsSigners()
                : info.signingInfo.getSigningCertificateHistory();
    }
}
