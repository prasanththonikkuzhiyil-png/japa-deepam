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
 * One Veda folder: its name, what it holds, and its first level under that text's own word for it.
 * A text read at one level, such as the Yajurveda's adhyayas, opens straight into the reading;
 * a text with two levels, such as the Samaveda's kandas and dashatis, lists the first here and
 * the second on the next screen.
 */
public class VedaActivity extends Activity {

    public static final String EXTRA_VEDA = "veda";

    private Prefs prefs;
    private Palette palette;
    private MaxWidthLinear column;
    private VedasStore store;
    private String vedaId = "rigveda";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = new Prefs(this);
        palette = Palette.of(this);
        getWindow().setStatusBarColor(palette.bg);
        getWindow().setNavigationBarColor(palette.bg);
        String sent = getIntent().getStringExtra(EXTRA_VEDA);
        if (sent != null && !sent.isEmpty()) vedaId = sent;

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

        VedasStore.Veda veda = store.veda(vedaId);
        TextView title = new TextView(this);
        title.setText(veda == null ? getString(R.string.vedas_section) : veda.name(prefs.lang()));
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        if (veda != null) {
            TextView counts = new TextView(this);
            counts.setText(store.counts(veda, prefs.lang()));
            counts.setTextColor(palette.muted);
            counts.setTextSize(Ui.textSp(counts.getContext(), 1.1429f));
            counts.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
            column.addView(counts);
        }

        List<VedasStore.MandalaInfo> mandalas = store.mandalas(vedaId);
        for (VedasStore.MandalaInfo m : mandalas) {
            column.addView(mandalaRow(m, veda));
        }
    }

    private android.view.View mandalaRow(final VedasStore.MandalaInfo m, final VedasStore.Veda veda) {
        final String lang = prefs.lang();
        final String unit = veda == null ? "" : veda.unit(lang);
        final String label = unit.isEmpty()
                ? String.valueOf(m.mandala) : getString(R.string.mandala_title, unit, m.mandala);
        Button b = Ui.button(this, palette, label, 0, true);
        StringBuilder description = new StringBuilder(label);
        if (veda != null && veda.hasSub()) {
            description.append(", ").append(getString(R.string.count_named, m.suktas,
                    veda.subPlural(lang)));
        }
        description.append(", ").append(getString(R.string.count_verses, m.verses));
        b.setContentDescription(description.toString());
        // a text with one level only opens straight into its reading, with no list of one row
        b.setOnClickListener(v -> {
            if (veda != null && !veda.hasSub()) {
                startActivity(new Intent(this, SuktaReaderActivity.class)
                        .putExtra(SuktaReaderActivity.EXTRA_VEDA, vedaId)
                        .putExtra(SuktaReaderActivity.EXTRA_MANDALA, m.mandala)
                        .putExtra(SuktaReaderActivity.EXTRA_SUKTA, 0));
                return;
            }
            startActivity(new Intent(this, MandalaActivity.class)
                    .putExtra(MandalaActivity.EXTRA_VEDA, vedaId)
                    .putExtra(MandalaActivity.EXTRA_MANDALA, m.mandala));
        });
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        b.setLayoutParams(params);
        return b;
    }
}
