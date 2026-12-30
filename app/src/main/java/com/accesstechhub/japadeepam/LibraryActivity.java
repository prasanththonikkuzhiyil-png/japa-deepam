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

import org.json.JSONArray;
import org.json.JSONObject;

/** Saved dhikr: continue one, or delete it. */
public class LibraryActivity extends Activity {

    private Prefs prefs;
    private Palette palette;
    private MaxWidthLinear column;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Prefs.keepScreenOn(this);
        prefs = new Prefs(this);
        palette = Palette.of(this);
        getWindow().setStatusBarColor(palette.bg);
        getWindow().setNavigationBarColor(palette.bg);

        // the app's name and the Back are fixed at the top; only what the screen holds scrolls
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(palette.bg);
        shell.setFitsSystemWindows(true);
        shell.addView(Ui.header(this, palette, getString(R.string.back_short), v -> finish()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(palette.bg);
        scroll.setFitsSystemWindows(false);
        column = new MaxWidthLinear(this);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(shell);
        render();
    }

    private void render() {
        column.removeAllViews();


        TextView title = new TextView(this);
        title.setText(R.string.library_title);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        JSONArray library = prefs.library();
        if (library.length() == 0) {
            TextView empty = new TextView(this);
            empty.setText(R.string.library_empty);
            empty.setTextColor(palette.text);
            empty.setTextSize(Ui.textSp(empty.getContext(), 1.2857f));
            column.addView(empty);
        }

        for (int i = 0; i < library.length(); i++) {
            JSONObject record = library.optJSONObject(i);
            if (record == null) continue;
            final String id = record.optString("id");
            final String name = record.optString("name");
            final int value = record.optInt("count");
            column.addView(recordCard(id, name, value, record.optString("date"),
                    record.optString("mantra")));
        }

    }

    private LinearLayout recordCard(final String id, final String name, final int value,
                                    final String date, final String mantra) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.buttonBackground(this, palette));
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = Ui.dp(this, 10);
        card.setLayoutParams(cardParams);

        TextView title = new TextView(this);
        title.setText(name);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.3571f));
        title.setTypeface(null, Typeface.BOLD);
        card.addView(title);

        if (mantra != null && !mantra.isEmpty()) {
            TextView mantraLine = new TextView(this);
            mantraLine.setText(mantra);
            mantraLine.setTextColor(palette.text);
            mantraLine.setTextSize(Ui.textSp(mantraLine.getContext(), 1.1429f));
            card.addView(mantraLine);
        }

        TextView info = new TextView(this);
        String infoText = getString(R.string.record_info,
                Numeral.format(value, prefs.numerals()), date);
        info.setText(infoText);
        info.setTextColor(palette.muted);
        info.setTextSize(Ui.textSp(info.getContext(), 1.1429f));
        card.addView(info);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, Ui.dp(this, 8), 0, 0);

        Button cont = Ui.button(this, palette, getString(R.string.continue_label), 0, false);
        cont.setContentDescription(getString(R.string.continue_named, name, Numeral.format(value, prefs.numerals())));
        cont.setOnClickListener(v -> {
            prefs.setActive(id, name);
            prefs.setCount(value);
            // straight to the count: Continue used to close this screen onto More, with nothing
            // visibly changed, and the help promises it goes back to one
            startActivity(new Intent(this, MainActivity.class)
                    .putExtra(MainActivity.EXTRA_OPEN_COUNTER, true)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
        Clicks.sound(cont);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        actions.addView(cont, half);

        Button delete = Ui.button(this, palette, getString(R.string.delete_label), 0, false);
        delete.setContentDescription(getString(R.string.delete_named, name));
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, name))
                .setPositiveButton(R.string.yes, (d, w) -> {
                    prefs.deleteRecord(id);
                    // if this is the japa on the counter, the counter goes with it: an active id
                    // left behind would put the deleted japa back on the next autosave, and a count
                    // left behind would be saved again under a newly generated name
                    if (id.equals(prefs.activeId())) {
                        prefs.clearActive();
                        prefs.setCount(0);
                    }
                    render();
                    getWindow().getDecorView().announceForAccessibility(getString(R.string.deleted, name));
                })
                .setNegativeButton(R.string.no, null)
                .show());
        Clicks.sound(delete);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half2.setMarginStart(Ui.dp(this, 10));
        actions.addView(delete, half2);

        card.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // the card is only a container: Continue and Delete are the targets, each labelled
        card.setFocusable(false);
        card.setClickable(false);
        return card;
    }
}
