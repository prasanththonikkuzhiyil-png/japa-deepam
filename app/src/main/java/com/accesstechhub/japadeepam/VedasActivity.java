package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * The Vedas section. It opens on the Vedas as folders, in the order of the top index: Rigveda,
 * Yajurveda, Samaveda, Atharvaveda. A Veda with no texts is not listed at all, so nothing here
 * is a placeholder. Opening a folder shows that Veda's own first level, under that text's own
 * name for it: mandalas, adhyayas or kandas.
 */
public class VedasActivity extends Activity {

    private Prefs prefs;
    private Palette palette;
    private MaxWidthLinear column;
    private VedasStore store;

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
        store = new VedasStore(this);
        render();
    }

    private void render() {
        column.removeAllViews();

        TextView title = new TextView(this);
        title.setText(R.string.vedas_section);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        final String lang = prefs.lang();
        List<VedasStore.Veda> vedas = store.vedasWithData();
        for (VedasStore.Veda veda : vedas) {
            column.addView(vedaRow(veda, lang));
        }
    }

    private android.view.View vedaRow(final VedasStore.Veda veda, String lang) {
        String label = veda.name(lang);
        String description = store.counts(veda, lang);
        Button b = Ui.button(this, palette, label, 0, true);
        b.setContentDescription(label + ", " + description);
        b.setOnClickListener(v -> startActivity(new Intent(this, VedaActivity.class)
                .putExtra(VedaActivity.EXTRA_VEDA, veda.id)));
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        b.setLayoutParams(params);
        return b;
    }
}
