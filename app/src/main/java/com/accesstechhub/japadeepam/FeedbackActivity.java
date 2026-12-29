package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Send feedback, the way the Access Tech Hub Screen Reader does it: a message box, the app's own
 * details added for you, one button that opens the mail app with all of it, and a test that writes
 * a problem report into Download, inside Japa Deepam, to attach to that message.
 */
public class FeedbackActivity extends Activity {

    private static final String EMAIL = "accesstechhub@gmail.com";
    private static final String FOLDER = "Japa Deepam";

    private EditText message;
    private TextView status;
    private TextView logView;
    private boolean testing;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Prefs.keepScreenOn(this);
        Palette p = Palette.of(this);
        getWindow().setStatusBarColor(p.bg);
        getWindow().setNavigationBarColor(p.bg);

        // the app's name and the Back are fixed at the top; only what the screen holds scrolls
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(p.bg);
        shell.setFitsSystemWindows(true);
        shell.addView(Ui.header(this, p, getString(R.string.back_short), v -> finish()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(p.bg);
        scroll.setFitsSystemWindows(false);

        MaxWidthLinear column = new MaxWidthLinear(this);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));


        TextView title = new TextView(this);
        title.setText(R.string.feedback_title);
        title.setTextColor(p.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        TextView intro = new TextView(this);
        intro.setText(R.string.feedback_intro);
        intro.setTextColor(p.muted);
        intro.setTextSize(Ui.textSp(intro.getContext(), 1.1429f));
        intro.setLineSpacing(Ui.dp(this, 3), 1f);
        intro.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));
        column.addView(intro);

        message = new EditText(this);
        message.setHint(R.string.feedback_hint);
        message.setContentDescription(getString(R.string.feedback_hint));
        message.setTextColor(p.text);
        message.setHintTextColor(p.muted);
        message.setTextSize(Ui.textSp(message.getContext(), 1.3571f));
        message.setMinLines(4);
        message.setGravity(Gravity.TOP | Gravity.START);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        column.addView(message, messageParams);

        Button send = Ui.button(this, p, getString(R.string.feedback_send), 0, false);
        send.setOnClickListener(v -> send());
        Clicks.sound(send);
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sendParams.topMargin = Ui.dp(this, 12);
        column.addView(send, sendParams);

        Button test = Ui.button(this, p, getString(R.string.report_test), 0, false);
        test.setOnClickListener(v -> test());
        Clicks.sound(test);
        LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        testParams.topMargin = Ui.dp(this, 10);
        column.addView(test, testParams);

        status = new TextView(this);
        status.setTextColor(p.muted);
        status.setTextSize(Ui.textSp(status.getContext(), 1.1429f));
        status.setLineSpacing(Ui.dp(this, 3), 1f);
        status.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        column.addView(status);

        TextView logTitle = new TextView(this);
        logTitle.setText(R.string.log_title);
        logTitle.setTextColor(p.text);
        logTitle.setTextSize(Ui.textSp(logTitle.getContext(), 1.4286f));
        logTitle.setTypeface(null, Typeface.BOLD);
        logTitle.setAccessibilityHeading(true);
        logTitle.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        column.addView(logTitle);

        logView = new TextView(this);
        logView.setTextColor(p.muted);
        logView.setTextSize(Ui.textSp(logView.getContext(), 1.1429f));
        logView.setLineSpacing(Ui.dp(this, 2), 1f);
        logView.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        column.addView(logView);

        Button copy = Ui.button(this, p, getString(R.string.log_copy), 0, false);
        copy.setOnClickListener(v -> copyLog());
        Clicks.sound(copy);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        copyParams.topMargin = Ui.dp(this, 8);
        column.addView(copy, copyParams);

        Button clear = Ui.button(this, p, getString(R.string.log_clear), 0, false);
        clear.setOnClickListener(v -> {
            ProblemLog.clear();
            showLog();
        });
        Clicks.sound(clear);
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clearParams.topMargin = Ui.dp(this, 8);
        column.addView(clear, clearParams);

        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(shell);

        showLog();
    }

    private void showLog() {
        if (logView == null) return;
        logView.setText(ProblemLog.isEmpty() ? getString(R.string.log_empty) : ProblemLog.text());
    }

    private void copyLog() {
        try {
            ClipboardManager clip = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clip.setPrimaryClip(ClipData.newPlainText(getString(R.string.log_title),
                    ProblemLog.isEmpty() ? getString(R.string.log_empty) : ProblemLog.text()));
            say(R.string.log_copied);
        } catch (Throwable t) {
            say(R.string.log_empty);
        }
    }

    private void say(int res) {
        if (status == null) return;
        status.setText(res);
        // the status line is the answer to the button, so it is said out loud as well as drawn
        status.announceForAccessibility(getString(res));
    }

    private void say(String text) {
        if (status == null) return;
        status.setText(text);
        status.announceForAccessibility(text);
    }

    /** The app and phone details that go into every message and every report. */
    private String details() {
        StringBuilder sb = new StringBuilder();
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            sb.append(getString(R.string.rep_app_version, info.versionName, info.getLongVersionCode())).append('\n');
            sb.append(getString(R.string.rep_package, getPackageName())).append('\n');
        } catch (Throwable t) {
            sb.append(getString(R.string.rep_app_unknown)).append('\n');
        }
        sb.append(getString(R.string.rep_android, android.os.Build.VERSION.RELEASE,
                android.os.Build.VERSION.SDK_INT)).append('\n');
        sb.append(getString(R.string.rep_phone, android.os.Build.MANUFACTURER, android.os.Build.MODEL)).append('\n');
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        sb.append(getString(R.string.rep_screen, dm.widthPixels, dm.heightPixels,
                String.valueOf(dm.density),
                String.valueOf(getResources().getConfiguration().fontScale))).append('\n');
        Prefs prefs = new Prefs(this);
        sb.append(getString(R.string.rep_langs, prefs.lang(), prefs.readingLang(), prefs.numerals())).append('\n');
        sb.append(getString(R.string.rep_install,
                getString(Update.mayInstall(this) ? R.string.rep_yes : R.string.rep_no))).append('\n');
        return sb.toString();
    }

    private void send() {
        String text = message.getText().toString().trim();
        String body = text + "\n\n----\n" + details();
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + EMAIL));
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.report_subject));
        intent.putExtra(Intent.EXTRA_TEXT, body);
        try {
            startActivity(intent);
            ProblemLog.add("feedback message composed");
        } catch (ActivityNotFoundException e) {
            say(R.string.feedback_no_mail);
        }
    }

    /**
     * Runs the checks off the drawing thread, then writes one report file into Download, inside
     * Japa Deepam. The three data files are 1.5 MB between them and the string already promises
     * "a few seconds": doing that on the UI thread froze the screen before the status line was even
     * drawn. The speech engine stays on the UI thread, which is where it must be built.
     */
    private void test() {
        if (testing) return;
        testing = true;
        say(R.string.report_testing);
        new Thread(this::runChecks, "problem-report").start();
    }

    /** The data checks, on a background thread; the engine check and the report come back to the UI. */
    private void runChecks() {
        final StringBuilder report = new StringBuilder();
        report.append(getString(R.string.rep_title)).append('\n');
        report.append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append("\n\n");
        report.append(details()).append('\n');
        report.append(getString(R.string.rep_checks)).append('\n');

        check(report, "mantras.json", () -> getString(R.string.rep_entries, new MantraStore(this, new Prefs(this)).all().size()));
        check(report, "sandhya.json", () -> getString(R.string.rep_entries, new SandhyaStore(this).entries.size()));
        check(report, "parayanam.json", () -> {
            ParayanamStore store = new ParayanamStore(this);
            int pages = 0;
            for (ParayanamStore.Entry e : store.entries) pages += e.pages.size();
            return getString(R.string.rep_entries_pages, store.entries.size(), pages);
        });
        check(report, "free space", () -> {
            long free = getCacheDir().getFreeSpace();
            return getString(R.string.rep_cache, (int) (free / (1024 * 1024)));
        });

        // the engine is built on the UI thread, where a TextToSpeech belongs
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            check(report, "speech engines", () -> {
                android.speech.tts.TextToSpeech engine =
                        new android.speech.tts.TextToSpeech(this, status -> { });
                int count = 0;
                try {
                    count = engine.getEngines().size();
                } catch (Throwable ignored) { }
                engine.shutdown();
                return getString(R.string.rep_engines, count);
            });
            report.append('\n').append(getString(R.string.rep_log)).append('\n')
                    .append(ProblemLog.isEmpty() ? getString(R.string.rep_empty) : ProblemLog.text());
            String path = save(report.toString());
            if (path == null) {
                say(R.string.report_failed);
                ProblemLog.add("problem report could not be saved");
            } else {
                say(getString(R.string.report_saved, path));
                ProblemLog.add("problem report saved: " + path);
            }
            showLog();
            testing = false;
        });
    }

    private interface Step {
        String run() throws Throwable;
    }

    private void check(StringBuilder report, String name, Step step) {
        try {
            report.append("  ").append(name).append(": ").append(step.run()).append('\n');
            ProblemLog.add("check " + name + " ok");
        } catch (Throwable t) {
            report.append("  ").append(name).append(": ").append(getString(R.string.rep_failed)).append(t).append('\n');
            ProblemLog.add("check " + name + " failed: " + t);
        }
    }

    /** Writes the report into Download/Japa Deepam and answers the folder name, or null. */
    private String save(String text) {
        String name = "japa-deepam-report-"
                + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".txt";
        try {
            ContentResolver resolver = getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER);
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return null;
            try (OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) return null;
                out.write(text.getBytes("UTF-8"));
                out.flush();
            }
            return "Download/" + FOLDER;
        } catch (Throwable t) {
            return null;
        }
    }
}
