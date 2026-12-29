package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Names a dhikr before it goes into the library. */
public class SaveActivity extends Activity {

    public static final String EXTRA_COUNT = "count";
    public static final String EXTRA_NAME = "name";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Prefs.keepScreenOn(this);
        Palette p = Palette.of(this);
        Prefs prefs = new Prefs(this);
        getWindow().setStatusBarColor(p.bg);
        getWindow().setNavigationBarColor(p.bg);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);

        int count = getIntent().getIntExtra(EXTRA_COUNT, 0);
        String name = getIntent().getStringExtra(EXTRA_NAME);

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
        title.setText(R.string.save_title);
        title.setTextColor(p.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        TextView prompt = new TextView(this);
        prompt.setText(getString(R.string.save_prompt, Numeral.format(count, prefs.numerals())));
        prompt.setTextColor(p.text);
        prompt.setTextSize(Ui.textSp(prompt.getContext(), 1.2857f));
        prompt.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        column.addView(prompt);

        EditText input = new EditText(this);
        input.setHint(R.string.name_hint);
        input.setContentDescription(getString(R.string.name_hint));
        input.setText(name != null ? name : "");
        input.setSelectAllOnFocus(true);
        input.setTextSize(Ui.textSp(input.getContext(), 1.4286f));
        input.setTextColor(p.text);
        input.setHintTextColor(p.muted);
        input.setBackground(Ui.buttonBackground(this, p));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        input.setMinHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
        input.setSingleLine(true);
        column.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button save = Ui.button(this, p, getString(R.string.save), R.drawable.ic_save, false);
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        saveParams.topMargin = Ui.dp(this, 16);
        save.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) value = getString(R.string.dhikr_name);
            Intent result = new Intent();
            result.putExtra(EXTRA_NAME, value);
            setResult(RESULT_OK, result);
            finish();
        });
        Clicks.sound(save);
        column.addView(save, saveParams);

        Button cancel = Ui.button(this, p, getString(R.string.cancel), 0, false);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cancelParams.topMargin = Ui.dp(this, 10);
        cancel.setOnClickListener(v -> finish());
        Clicks.sound(cancel);
        column.addView(cancel, cancelParams);

        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(shell);
        input.requestFocus();
    }
}
