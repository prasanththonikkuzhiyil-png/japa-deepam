package com.accesstechhub.japadeepam;

import android.app.Application;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Writes any crash to Download/Japa Deepam/crash.txt, with the app version, the Android version
 * and the phone model at the top, so a failure on a phone says exactly where it happened.
 * Nothing else happens here: the trace is written first, then the system handles the crash.
 */
public class JapaApp extends Application {

    private static JapaApp instance;
    private static Feedback clicks;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        // the click is loaded now, not on the first tap: SoundPool.load is asynchronous, and a
        // play() on an id that has not finished loading is silent, so the first tap would be quiet
        try {
            clicks = new Feedback(this);
        } catch (Throwable ignored) {
            clicks = null;
        }
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            writeCrash(this, thread, error);
            if (previous != null) previous.uncaughtException(thread, error);
        });
    }

    /**
     * The tap sound for everything that is not the counter. One pool for the whole app, made on
     * the first tap and kept, so a row can play it without carrying a Feedback of its own.
     */
    public static void tap() {
        try {
            if (clicks == null && instance != null) clicks = new Feedback(instance);
            if (clicks != null) clicks.tap();
        } catch (Throwable ignored) {
            // a phone whose sound pool will not start must still take the tap
        }
    }

    /** The whole report: version, Android, model, time, then the stack trace. */
    public static String report(android.content.Context context, Thread thread, Throwable error) {
        StringBuilder sb = new StringBuilder();
        sb.append("Japa Deepam crash report\n");
        sb.append("version: ").append(versionName(context)).append(" (build ").append(versionCode(context)).append(")\n");
        sb.append("android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("phone: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        sb.append("language: ").append(Locale.getDefault()).append("\n");
        sb.append("when: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append("\n");
        sb.append("thread: ").append(thread == null ? "?" : thread.getName()).append("\n\n");
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        if (error != null) error.printStackTrace(pw);
        pw.flush();
        sb.append(sw.toString());
        return sb.toString();
    }

    private static String versionName(android.content.Context context) {
        try {
            return context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    private static long versionCode(android.content.Context context) {
        try {
            android.content.pm.PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return info.getLongVersionCode();
            return info.versionCode;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Writes the report into Download/Japa Deepam/crash.txt, replacing an older one. */
    public static void writeCrash(android.content.Context context, Thread thread, Throwable error) {
        try { ProblemLog.add("crash: " + error); } catch (Throwable ignored) { }
        try {
            String text = report(context, thread, error);
            ContentResolver resolver = context.getContentResolver();
            String relative = Prefs.BACKUP_RELATIVE;   // Download/Japa Deepam
            Uri existing = find(resolver, relative, "crash.txt");
            if (existing != null) {
                try (OutputStream out = resolver.openOutputStream(existing, "wt")) {
                    if (out != null) {
                        out.write(text.getBytes("UTF-8"));
                        out.flush();
                    }
                }
                return;
            }
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, "crash.txt");
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, relative);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return;
            try (OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) return;
                out.write(text.getBytes("UTF-8"));
                out.flush();
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.MediaColumns.IS_PENDING, 0);
            resolver.update(uri, ready, null, null);
        } catch (Throwable ignored) {
            // a crash report that cannot be written must never become a second crash
        }
    }

    private static Uri find(ContentResolver resolver, String relative, String name) {
        try {
            String selection = MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ? AND "
                    + MediaStore.MediaColumns.DISPLAY_NAME + " = ?";
            String[] args = {relative + "%", name};
            try (Cursor cur = resolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.MediaColumns._ID}, selection, args, null)) {
                if (cur != null && cur.moveToFirst()) {
                    long id = cur.getLong(0);
                    return android.content.ContentUris.withAppendedId(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI, id);
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }
}
