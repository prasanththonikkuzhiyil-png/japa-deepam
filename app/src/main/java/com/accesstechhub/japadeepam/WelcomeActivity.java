package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shown once, the first time the app opens. */
public class WelcomeActivity extends Activity {

    private HomeLamp welcomeLamp;

    /** The flame is lit when the screen opens, and stops the moment the screen goes away. */
    @Override
    protected void onResume() {
        super.onResume();
        if (welcomeLamp == null) return;
        Prefs prefs = new Prefs(this);
        boolean effects = prefs.animations()
                && !Prefs.systemAnimationsOff(this);
        if (effects) welcomeLamp.lightUp();
        else welcomeLamp.setAnimating(false);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (welcomeLamp != null) welcomeLamp.setAnimating(false);
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Prefs prefs = new Prefs(this);
        prefs.migrateNamesOnce(this);
        if (prefs.welcomeShown()) {
            // the bars are set here too, or the window colour shows through for the whole launch
            Palette quick = Palette.of(this);
            getWindow().setStatusBarColor(quick.bg);
            getWindow().setNavigationBarColor(quick.bg);
            android.widget.FrameLayout placeholder = new android.widget.FrameLayout(this);
            placeholder.setBackgroundColor(Palette.of(this).bg);
            setContentView(placeholder);
            startMain();
            return;
        }
        Palette p = Palette.of(this);
        getWindow().setStatusBarColor(p.bg);
        getWindow().setNavigationBarColor(p.bg);
        if (!prefs.animations()) getWindow().setWindowAnimations(0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(p.bg);
        root.setFitsSystemWindows(true);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        MaxWidthLinear column = new MaxWidthLinear(this);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 16), Ui.dp(this, 8));

        TextView title = new TextView(this);
        title.setText(R.string.welcome_title);
        title.setTextColor(p.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.8571f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setGravity(Gravity.CENTER);
        column.addView(title);

        // The picture gives way when the font is large, so "Get started" never gets pushed off.
        float fontScale = getResources().getConfiguration().fontScale;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int contentWidth = Math.min(screenWidth - Ui.dp(this, 32), Ui.dp(this, 360));
        int byHeight = (int) (screenHeight * 0.34f / Math.max(1f, fontScale));
        int imageHeight = Math.max(Ui.dp(this, 72), Math.min(contentWidth, byHeight));

        // the same nilavilakku as Home, in the same drawing, calm and still; it is decoration and
        // never reaches the screen reader
        welcomeLamp = new HomeLamp(this);
        welcomeLamp.setBackgroundLayer(false);
        welcomeLamp.setRich(true);
        welcomeLamp.setAnimating(false);          // already lit and still, unless graphics allows
        HomeLamp art = welcomeLamp;
        LinearLayout.LayoutParams artParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, imageHeight);
        artParams.topMargin = Ui.dp(this, 12);
        artParams.bottomMargin = Ui.dp(this, 4);
        column.addView(art, artParams);

        int[] lines = {R.string.welcome_line_1, R.string.welcome_line_2, R.string.welcome_line_3};
        for (int line : lines) {
            TextView tv = new TextView(this);
            tv.setText(line);
            tv.setTextColor(p.text);
            tv.setTextSize(Ui.textSp(tv.getContext(), 1.3571f));
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, Ui.dp(this, 10), 0, 0);
            column.addView(tv);
        }

        FrameLayout holder = new FrameLayout(this);
        FrameLayout.LayoutParams columnParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        columnParams.gravity = Gravity.CENTER_HORIZONTAL;
        holder.addView(column, columnParams);
        scroll.addView(holder, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button start = Ui.button(this, p, getString(R.string.get_started), 0, false);
        start.setOnClickListener(v -> {
            new Prefs(this).setWelcomeShown(true);
            startMain();
        });
        Clicks.sound(start);
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        startParams.setMargins(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 16));
        root.addView(start, startParams);

        TextView note = new TextView(this);
        note.setText(R.string.internet_note);
        note.setTextColor(p.muted);
        note.setTextSize(Ui.textSp(note.getContext(), 1.0714f));
        note.setLineSpacing(Ui.dp(this, 2), 1f);
        note.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 16));
        root.addView(note, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    private void startMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
