package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.app.AlertDialog;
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
import android.widget.Toast;

/** How to use the app, written as guidance rather than description. Scrollable, Back at the end. */
public class HelpActivity extends Activity {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Palette p = Palette.of(this);
        getWindow().setStatusBarColor(p.bg);
        getWindow().setNavigationBarColor(p.bg);

        // the app's name and the Back are fixed at the top; only what the screen holds scrolls
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(p.bg);
        shell.setFitsSystemWindows(true);
        shell.addView(Ui.header(this, p, getString(R.string.help_back), v -> finish()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(p.bg);
        scroll.setFitsSystemWindows(false);

        MaxWidthLinear column = new MaxWidthLinear(this);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));


        TextView title = new TextView(this);
        title.setText(R.string.help_title);
        title.setTextColor(p.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        int[][] sections = {
                {R.string.help_s1_title, R.string.help_s1_body},
                {R.string.help_s2_title, R.string.help_s2_body},
                {R.string.help_s3_title, R.string.help_s3_body},
                {R.string.help_s4_title, R.string.help_s4_body},
                {R.string.help_s5_title, R.string.help_s5_body},
                {R.string.help_s6_title, R.string.help_s6_body},
                {R.string.help_s7_title, R.string.help_s7_body},
                {R.string.help_gita_title, R.string.help_gita_body},
                {R.string.help_s8_title, R.string.help_s8_body},
                {R.string.help_s9_title, R.string.help_s9_body},
                {R.string.help_s10_title, R.string.help_s10_body},
                {R.string.help_s11_title, R.string.help_s11_body},
                {R.string.help_s12_title, R.string.help_s12_body},
                {R.string.help_s13_title, R.string.help_s13_body},
                {R.string.help_s14_title, R.string.help_s14_body},
                {R.string.help_s15_title, R.string.help_s15_body},
                {R.string.help_s16_title, R.string.help_s16_body},
        };
        for (int[] section : sections) {
            TextView heading = new TextView(this);
            heading.setText(section[0]);
            heading.setTextColor(p.text);
            heading.setTextSize(Ui.textSp(heading.getContext(), 1.4286f));
            heading.setTypeface(null, Typeface.BOLD);
            heading.setAccessibilityHeading(true);
            heading.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 4));
            column.addView(heading);

            TextView body = new TextView(this);
            body.setText(section[1]);
            body.setTextColor(p.text);
            body.setTextSize(Ui.textSp(body.getContext(), 1.3571f));
            body.setLineSpacing(Ui.dp(this, 3), 1f);
            body.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
            column.addView(body);
        }

        // Contact and community live here, and only here
        column.addView(heading(p, R.string.contact_heading));
        column.addView(row(p, R.string.phone_row, null, PHONE));
        column.addView(row(p, R.string.email_row, EMAIL, null));
        column.addView(heading(p, R.string.community));
        column.addView(row(p, R.string.telegram, "https://t.me/access_tech_hub", null));
        column.addView(row(p, R.string.youtube, "https://youtube.com/@accesstechhub?si=8lTHdcNNDigwqF7Z", null));
        column.addView(row(p, R.string.whatsapp_group, "https://chat.whatsapp.com/EVwxYr8Tdx9Ff4UZVJ1ncB?mode=gi_t", null));
        column.addView(row(p, R.string.insta_row, "https://www.instagram.com/access_tech_hub?igsh=OWRoOXQ1NzkyNnh6", null));
        column.addView(row(p, R.string.facebook, "https://www.facebook.com/share/153NK2QnfNV/", null));
        column.addView(heading(p, R.string.feedback_title));
        Button feedback = Ui.button(this, p, getString(R.string.feedback_title), 0, false);
        feedback.setOnClickListener(v -> startActivity(new Intent(this, FeedbackActivity.class)));
        Clicks.sound(feedback);
        LinearLayout.LayoutParams feedbackParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        feedbackParams.topMargin = Ui.dp(this, 8);
        column.addView(feedback, feedbackParams);

        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(shell);
    }

    private static final String PHONE = "+919847123313";
    private static final String EMAIL = "mailto:accesstechhub@gmail.com";

    private TextView heading(Palette p, int labelRes) {
        TextView t = new TextView(this);
        t.setText(labelRes);
        t.setTextColor(p.text);
        t.setTextSize(Ui.textSp(t.getContext(), 1.4286f));
        t.setTypeface(null, Typeface.BOLD);
        t.setAccessibilityHeading(true);
        t.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 6));
        return t;
    }

    /** One row: a plain link, or the phone row that offers Call, WhatsApp or Telegram. */
    private Button row(Palette p, int labelRes, final String url, final String phone) {
        Button b = Ui.button(this, p, getString(labelRes), 0, false);
        b.setOnClickListener(v -> {
            if (phone != null) askPhone();
            else open(url);
        });
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);
        b.setLayoutParams(params);
        return b;
    }

    private void askPhone() {
        String[] items = {getString(R.string.call), getString(R.string.whatsapp),
                getString(R.string.telegram_message)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.phone_row)
                .setItems(items, (d, which) -> {
                    if (which == 0) open("tel:" + PHONE);
                    else if (which == 1) open("https://wa.me/919847123313");
                    else open("https://t.me/+919847123313");
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Web links open with VIEW, email with SENDTO, numbers with DIAL, as each expects. */
    private void open(String url) {
        String action = Intent.ACTION_VIEW;
        if (url.startsWith("mailto:")) action = Intent.ACTION_SENDTO;
        else if (url.startsWith("tel:")) action = Intent.ACTION_DIAL;
        try {
            startActivity(new Intent(action, android.net.Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_LONG).show();
        }
    }
}
