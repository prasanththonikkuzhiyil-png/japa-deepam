package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/**
 * The app's own screen: its name, who made it, the version, Check for updates, then what the app
 * does. Contact and community live in Help, not here.
 *
 * Check for updates asks GitHub for the newest release of this app and, when there is one,
 * downloads it and hands it to the system installer, so it installs over the old app and every
 * count, saved japa and setting stays.
 */
public class AboutActivity extends Activity {

    private TextView status;
    private boolean busy;

    // the update screen, shown in place of this page when a check finds a newer build
    private View pageRoot;
    private View updatePanel;
    private TextView updateTitle;
    private TextView updateBuild;
    private TextView updateNotes;
    private TextView updateStatus;
    private Button updateCancel;
    private Button updateDownload;
    private Button updateInstall;
    private String pendingUrl = "";
    /** The APK's SHA-256 as the release states it, checked when the download finishes. */
    private String pendingSha = "";
    private File downloaded;
    private Update.Download running;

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

        // the page scrolls; the check for updates sits in its own row pinned at the foot, so it is
        // always in reach without scrolling
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(p.bg);
        root.setFitsSystemWindows(true);
        root.addView(Ui.header(this, p, getString(R.string.back_short), v -> finish()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(p.bg);
        scroll.setFitsSystemWindows(false);

        MaxWidthLinear column = new MaxWidthLinear(this);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));


        TextView title = new TextView(this);
        title.setText(R.string.about_and_updates);
        title.setTextColor(p.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        // 1. the app name
        TextView name = new TextView(this);
        name.setText(R.string.app_name);
        name.setTextColor(p.text);
        name.setTextSize(Ui.textSp(name.getContext(), 1.4286f));
        name.setTypeface(null, Typeface.BOLD);
        name.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 2));
        column.addView(name);

        // 2. who made it
        TextView made = new TextView(this);
        made.setText(R.string.made_by);
        made.setTextColor(p.text);
        made.setTextSize(Ui.textSp(made.getContext(), 1.1429f));
        made.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 2));
        column.addView(made);

        // 3. the version, read from the installed package so it always matches the build
        String versionName = "";
        try {
            versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) { }
        TextView version = new TextView(this);
        version.setText(getString(R.string.version, versionName));
        version.setTextColor(p.muted);
        version.setTextSize(Ui.textSp(version.getContext(), 1.2143f));
        version.setPadding(0, 0, 0, Ui.dp(this, 12));
        column.addView(version);

        // 5. what the app does
        // the body in short labelled parts, the same text as before, so it reads in pieces instead
        // of one long block that has to be scrolled; each part's label is a real heading
        int[][] parts = {
                {R.string.about_p1_title, R.string.about_p1_body},
                {R.string.about_p2_title, R.string.about_p2_body},
                {R.string.about_p3_title, R.string.about_p3_body},
                {R.string.about_p4_title, R.string.about_p4_body},
                {R.string.about_p5_title, R.string.about_p5_body},
        };
        for (int[] part : parts) {
            TextView heading = new TextView(this);
            heading.setText(part[0]);
            heading.setTextColor(p.text);
            heading.setTextSize(Ui.textSp(heading.getContext(), 1.2857f));
            heading.setTypeface(null, Typeface.BOLD);
            heading.setAccessibilityHeading(true);
            heading.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
            column.addView(heading);

            TextView body = new TextView(this);
            body.setText(part[1]);
            body.setTextColor(p.text);
            body.setTextSize(Ui.textSp(body.getContext(), 1.2857f));
            body.setLineSpacing(Ui.dp(this, 4), 1f);
            body.setPadding(0, 0, 0, Ui.dp(this, 2));
            column.addView(body);
        }

        // the sources and verification, as one row, and only here
        Button sources = Ui.button(this, p, getString(R.string.sources_title), 0, false);
        sources.setOnClickListener(v -> startActivity(
                new android.content.Intent(this, SourcesActivity.class)));
        Clicks.sound(sources);
        LinearLayout.LayoutParams sourcesParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sourcesParams.topMargin = Ui.dp(this, 12);
        column.addView(sources, sourcesParams);

        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // the pinned row: a hairline, what the check found, then the check itself, centred
        View hairline = new View(this);
        hairline.setBackgroundColor(p.brass);
        hairline.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(hairline, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1)));

        LinearLayout pinned = new LinearLayout(this);
        pinned.setOrientation(LinearLayout.VERTICAL);
        pinned.setGravity(Gravity.CENTER_HORIZONTAL);
        pinned.setBackgroundColor(p.bg);
        pinned.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 10));

        status = new TextView(this);
        status.setTextColor(p.muted);
        status.setTextSize(Ui.textSp(status.getContext(), 1.1429f));
        status.setLineSpacing(Ui.dp(this, 3), 1f);
        status.setGravity(Gravity.CENTER);
        pinned.addView(status, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button check = Ui.button(this, p, getString(R.string.update_check), 0, false);
        check.setOnClickListener(v -> checkForUpdates());
        Clicks.sound(check);
        check.setMinWidth(Ui.dp(this, 200));
        LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        checkParams.topMargin = Ui.dp(this, 6);
        pinned.addView(check, checkParams);

        root.addView(pinned, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pageRoot = root;

        updatePanel = buildUpdatePanel(p);
        updatePanel.setVisibility(View.GONE);

        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        frame.setBackgroundColor(p.bg);
        frame.addView(root, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        frame.addView(updatePanel, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);
    }

    /**
     * The update screen: what the release says changed, in its own scrolling area so the two
     * buttons under it stay reachable, then Cancel on the left and Download on the right. After a
     * download the right hand button becomes Install.
     */
    private View buildUpdatePanel(Palette p) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(p.bg);
        panel.setFitsSystemWindows(true);
        panel.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 10));

        panel.addView(Ui.header(this, p, getString(R.string.back_short), v -> closeUpdate()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        updateTitle = new TextView(this);
        updateTitle.setText(R.string.update_available_title);
        updateTitle.setTextColor(p.text);
        updateTitle.setTextSize(Ui.textSp(updateTitle.getContext(), 1.7143f));
        updateTitle.setTypeface(null, Typeface.BOLD);
        updateTitle.setAccessibilityHeading(true);
        panel.addView(updateTitle);

        updateBuild = new TextView(this);
        updateBuild.setTextColor(p.muted);
        updateBuild.setTextSize(Ui.textSp(updateBuild.getContext(), 1.2143f));
        updateBuild.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 10));
        panel.addView(updateBuild);

        TextView notesHeading = new TextView(this);
        notesHeading.setText(R.string.update_notes_title);
        notesHeading.setTextColor(p.text);
        notesHeading.setTextSize(Ui.textSp(notesHeading.getContext(), 1.2857f));
        notesHeading.setTypeface(null, Typeface.BOLD);
        notesHeading.setAccessibilityHeading(true);
        notesHeading.setPadding(0, 0, 0, Ui.dp(this, 4));
        panel.addView(notesHeading);

        updateNotes = new TextView(this);
        updateNotes.setTextColor(p.text);
        updateNotes.setTextSize(Ui.textSp(updateNotes.getContext(), 1.2143f));
        updateNotes.setLineSpacing(Ui.dp(this, 4), 1f);
        updateNotes.setTextIsSelectable(true);
        ScrollView notesBox = new ScrollView(this);
        notesBox.setBackground(Ui.panelBackground(this, p));
        notesBox.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        notesBox.addView(updateNotes, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(notesBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        updateStatus = new TextView(this);
        updateStatus.setTextColor(p.muted);
        updateStatus.setTextSize(Ui.textSp(updateStatus.getContext(), 1.1429f));
        updateStatus.setGravity(Gravity.CENTER);
        updateStatus.setLineSpacing(Ui.dp(this, 3), 1f);
        updateStatus.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 2));
        panel.addView(updateStatus);

        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.HORIZONTAL);

        updateCancel = Ui.button(this, p, getString(R.string.cancel), 0, false);
        updateCancel.setOnClickListener(v -> closeUpdate());
        Clicks.sound(updateCancel);

        updateDownload = Ui.button(this, p, getString(R.string.update_download), 0, false);
        updateDownload.setOnClickListener(v -> startDownload());
        Clicks.sound(updateDownload);

        updateInstall = Ui.button(this, p, getString(R.string.update_install), 0, false);
        updateInstall.setOnClickListener(v -> startInstall());
        Clicks.sound(updateInstall);
        updateInstall.setVisibility(View.GONE);

        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        right.leftMargin = Ui.dp(this, 8);
        foot.addView(updateCancel, left);
        foot.addView(updateDownload, right);
        foot.addView(updateInstall, right);
        LinearLayout.LayoutParams footParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footParams.topMargin = Ui.dp(this, 6);
        panel.addView(foot, footParams);
        return panel;
    }

    private void say(int res) {
        if (status == null) return;
        status.setText(res);
        // the line is the only answer Check for updates gives, so it is said, not just drawn
        status.announceForAccessibility(getString(res));
    }

    private void say(String text) {
        if (status == null) return;
        status.setText(text);
        status.announceForAccessibility(text);
    }

    /** Asks GitHub; a repository with nothing published yet simply reads as up to date. */
    private void checkForUpdates() {
        if (busy) return;
        busy = true;
        say(R.string.update_checking);
        Update.check(this, found -> {
            busy = false;
            if (found.failed) {
                say(R.string.update_check_failed);
                return;
            }
            if (found.build <= Update.installedBuild(this) || found.url.isEmpty()) {
                say(getString(R.string.update_up_to_date, getString(R.string.app_name)));
                return;
            }
            showUpdate(found);
        });
    }

    /** The update screen, in place of the About page: what changed, then Download or Cancel. */
    private void showUpdate(Update.Found found) {
        pendingUrl = found.url;
        pendingSha = found.sha256;
        downloaded = null;
        running = null;
        updateBuild.setText(getString(R.string.update_build, found.build));
        String notes = found.notes.trim();
        updateNotes.setText(notes.isEmpty() ? getString(R.string.update_notes_none) : notes);
        updateStatus.setText(R.string.update_hint);
        updateCancel.setText(R.string.cancel);
        updateDownload.setVisibility(View.VISIBLE);
        updateInstall.setVisibility(View.GONE);
        pageRoot.setVisibility(View.GONE);
        updatePanel.setVisibility(View.VISIBLE);
        updateTitle.announceForAccessibility(getString(R.string.update_available_title)
                + ", " + getString(R.string.update_build, found.build));
    }

    private void closeUpdate() {
        if (running != null) {
            running.cancel();
            running = null;
        }
        downloaded = null;
        updatePanel.setVisibility(View.GONE);
        pageRoot.setVisibility(View.VISIBLE);
    }

    private void startDownload() {
        if (pendingUrl.isEmpty() || running != null) return;
        updateDownload.setVisibility(View.GONE);
        updateInstall.setVisibility(View.GONE);
        updateStatus.setText(getString(R.string.update_progress, 0));
        running = Update.download(this, pendingUrl, pendingSha, this::showPercent, this::downloaded);
    }

    /**
     * The text says every percent as it comes. The screen reader hears the start, every tenth
     * percent and the end, so a download does not talk over itself a hundred times.
     */
    private void showPercent(int percent) {
        updateStatus.setText(getString(R.string.update_progress, percent));
        if (percent == 0 || percent == 100 || percent % 10 == 0) {
            updateStatus.announceForAccessibility(updateStatus.getText());
        }
    }

    private void downloaded(File apk) {
        running = null;
        if (apk == null) {
            // the file was cut short or did not match the release's own SHA-256: nothing is installed
            updateStatus.setText(R.string.update_download_damaged);
            updateStatus.announceForAccessibility(getString(R.string.update_download_damaged));
            updateDownload.setVisibility(View.VISIBLE);
            return;
        }
        downloaded = apk;
        updateStatus.setText(R.string.update_download_complete);
        updateStatus.announceForAccessibility(getString(R.string.update_download_complete));
        updateInstall.setVisibility(View.VISIBLE);
    }

    private void startInstall() {
        if (downloaded == null) return;
        install(downloaded);
    }

    private void install(File apk) {
        int result = Update.install(this, apk);
        int message;
        if (result == Update.NEEDS_PERMISSION) {
            message = R.string.update_allow_install;
        } else if (result == Update.NO_SETTING) {
            message = R.string.update_no_setting;
        } else if (result == Update.NOT_OUR_BUILD) {
            message = R.string.update_not_our_build;
        } else {
            message = R.string.update_installing;
        }
        if (updatePanel.getVisibility() == View.VISIBLE) {
            updateStatus.setText(message == R.string.update_allow_install
                    ? getString(message, getString(R.string.app_name)) : getString(message));
            updateStatus.announceForAccessibility(updateStatus.getText());
        } else {
            say(message);
        }
    }

    @Override
    public void onBackPressed() {
        if (updatePanel != null && updatePanel.getVisibility() == View.VISIBLE) {
            closeUpdate();
            return;
        }
        super.onBackPressed();
    }
}
