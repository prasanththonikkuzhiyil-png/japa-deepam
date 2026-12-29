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

/** The second level of one Veda: the suktas of a mandala, the dashatis of a kanda, the suktas of
 *  a kanda. A mandala file is a couple of megabytes, so it is read off the drawing thread and the
 *  screen says it is opening until the list is ready. */
public class MandalaActivity extends Activity {

    public static final String EXTRA_VEDA = "veda";
    public static final String EXTRA_MANDALA = "mandala";

    private Prefs prefs;
    private Palette palette;
    private MaxWidthLinear column;
    private VedasStore store;
    private String veda = "rigveda";
    private int mandala = 1;
    private List<VedasStore.Sukta> suktas;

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
        if (sent != null && !sent.isEmpty()) veda = sent;
        mandala = getIntent().getIntExtra(EXTRA_MANDALA, 1);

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
        new Thread(() -> {
            final List<VedasStore.Sukta> loaded = store.mandala(veda, mandala);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                suktas = loaded;
                render();
            });
        }, "vedas-mandala").start();
    }

    private void render() {
        column.removeAllViews();

        TextView title = new TextView(this);
        VedasStore.Veda vedaInfo = store.veda(veda);
        String unit = vedaInfo == null ? "" : vedaInfo.unit(prefs.lang());
        title.setText(unit.isEmpty()
                ? String.valueOf(mandala) : getString(R.string.mandala_title, unit, mandala));
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        if (suktas == null) {
            TextView loading = new TextView(this);
            loading.setText(R.string.vedas_loading);
            loading.setTextColor(palette.muted);
            loading.setTextSize(Ui.textSp(loading.getContext(), 1.1429f));
            loading.setPadding(0, Ui.dp(this, 6), 0, 0);
            column.addView(loading);
            return;
        }

        // the largest list is 398 rows (Samaveda kanda 4): a batch of rows is added now and the
        // rest follow on later frames, so the screen is drawn instead of building 400 buttons at once
        final VedasStore.Veda info = vedaInfo;
        final int batch = 30;
        addRows(0, batch, info);
    }

    /** Adds one batch of rows, then posts the next, until the list is complete. */
    private void addRows(final int from, final int size, final VedasStore.Veda vedaInfo) {
        if (suktas == null) return;
        int to = Math.min(suktas.size(), from + size);
        for (int i = from; i < to; i++) {
            column.addView(suktaRow(suktas.get(i), i, vedaInfo));
        }
        if (to < suktas.size()) {
            column.post(() -> addRows(to, size, vedaInfo));
        }
    }

    private android.view.View suktaRow(final VedasStore.Sukta s, final int position,
                                       final VedasStore.Veda vedaInfo) {
        final String lang = prefs.lang();
        final String sub = vedaInfo == null ? "" : vedaInfo.sub(lang);
        final String number = s.dashati.isEmpty() ? String.valueOf(s.sukta) : s.dashati;
        String label = getString(R.string.sukta_row, sub, number, s.verses.size());
        Button b = Ui.button(this, palette, label, 0, true);
        StringBuilder description = new StringBuilder(label);
        if (!s.rishi.isEmpty()) {
            description.append(", ").append(getString(R.string.anukramani_line,
                    s.rishi, s.chandas, s.devata));
        }
        b.setContentDescription(description.toString());
        b.setOnClickListener(v -> startActivity(new Intent(this, SuktaReaderActivity.class)
                .putExtra(SuktaReaderActivity.EXTRA_VEDA, veda)
                .putExtra(SuktaReaderActivity.EXTRA_MANDALA, mandala)
                .putExtra(SuktaReaderActivity.EXTRA_SUKTA, position)));
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);
        b.setLayoutParams(params);
        return b;
    }
}
