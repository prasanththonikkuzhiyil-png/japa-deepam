package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * The Help folder: one row per part of the app, in the order a new user meets them. Each row opens
 * that part's own screen, holding only that part's text, so a screen reader hears the folder, then
 * the section names, then the text of the one it opens, and nothing twice.
 */
public class HelpSectionsActivity extends Activity {

    /** The eleven sections, in the owner's order. */
    static final int[][] SECTIONS = {
            {R.string.hs1_title, R.string.hs1_body},
            {R.string.hs2_title, R.string.hs2_body},
            {R.string.hs3_title, R.string.hs3_body},
            {R.string.hs4_title, R.string.hs4_body},
            {R.string.hs5_title, R.string.hs5_body},
            {R.string.hs6_title, R.string.hs6_body},
            {R.string.hs7_title, R.string.hs7_body},
            {R.string.hs8_title, R.string.hs8_body},
            {R.string.hs9_title, R.string.hs9_body},
            {R.string.hs10_title, R.string.hs10_body},
            {R.string.hs11_title, R.string.hs11_body},
    };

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
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));

        TextView title = new TextView(this);
        title.setText(R.string.help_folder);
        title.setTextColor(p.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        for (int i = 0; i < SECTIONS.length; i++) {
            final int which = i;
            String label = getString(SECTIONS[i][0]);
            Button b = Ui.button(this, p, label, 0, true);
            b.setContentDescription(label);
            b.setOnClickListener(v -> startActivity(new Intent(this, HelpSectionActivity.class)
                    .putExtra(HelpSectionActivity.EXTRA_SECTION, which)));
            Clicks.sound(b);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = Ui.dp(this, 10);
            b.setLayoutParams(params);
            column.addView(b);
        }

        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(shell);
    }
}
