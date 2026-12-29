package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * One part of the Help, on its own: the section's name as a heading, then that section's text and
 * nothing else. A screen reader hears the heading and then the text, with nothing repeated from the
 * other sections.
 */
public class HelpSectionActivity extends Activity {

    public static final String EXTRA_SECTION = "section";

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

        int which = getIntent().getIntExtra(EXTRA_SECTION, 0);
        if (which < 0 || which >= HelpSectionsActivity.SECTIONS.length) which = 0;
        int[] section = HelpSectionsActivity.SECTIONS[which];

        // the app's name and the Back are fixed at the top; only the text scrolls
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
        title.setText(section[0]);
        title.setTextColor(p.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        TextView body = new TextView(this);
        body.setText(section[1]);
        body.setTextColor(p.text);
        body.setTextSize(Ui.textSp(body.getContext(), 1.3571f));
        body.setLineSpacing(Ui.dp(this, 3), 1f);
        body.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 6));
        column.addView(body);

        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(shell);
    }
}
