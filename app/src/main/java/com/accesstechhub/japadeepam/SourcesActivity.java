package com.accesstechhub.japadeepam;

import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Map;

/**
 * One place to check every text before release: each mantra and each sandhya nama with the
 * verification the data carries, the source it came from, and whether the app counts it or only
 * reads it. Nothing is written here that is not in the data files.
 */
public class SourcesActivity extends SettingsActivity {

    @Override
    void render() {
        column.removeAllViews();
        Button top = Ui.topBack(this, palette, getString(R.string.back_to_settings));
        top.setOnClickListener(v -> finish());
        Clicks.sound(top);
        LinearLayout.LayoutParams topParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topParams.topMargin = Ui.dp(this, 6);
        column.addView(top, topParams);


        TextView title = new TextView(this);
        title.setText(R.string.sources_title);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, 0, 0, Ui.dp(this, 8));
        column.addView(title);

        column.addView(note(getString(R.string.sources_note)));

        final String lang = prefs.lang();   // the entry names follow the app language
        MantraStore store = new MantraStore(this, prefs);

        for (Map.Entry<String, List<MantraStore.Mantra>> group : store.byDeity().entrySet()) {
            column.addView(heading(deityName(group.getKey())));
            for (MantraStore.Mantra m : group.getValue()) {
                addEntry(readingTitle(m, lang), MantraStore.modeLabel(this, m), m.verification,
                        m.source, m.variants, m.note);
            }
        }

        SandhyaStore sandhya = new SandhyaStore(this);
        if (!sandhya.isEmpty()) {
            column.addView(heading(getString(R.string.sandhya_section)));
            column.addView(note(getString(R.string.sandhya_note)));
            for (SandhyaStore.Entry e : sandhya.entries) {
                addEntry(e.rowTitle(lang), getString(R.string.mode_read), e.verification, e.source,
                        e.differences, e.textNote);
                if (e.stepsRef.isEmpty() && !"household_sequence".equals(e.id)) continue;
                for (SandhyaStore.Step s : sandhya.steps) {
                    addEntry("  " + s.n + ". " + s.title(lang), getString(R.string.mode_read),
                            s.verification, s.source, s.variants, s.note);
                }
            }
        }

        applyAnimations();
    }

    /**
     * One entry on the record: what it is, how far it is verified, where it comes from, and any
     * variant reading or note the data carries. This is the screen the release check reads, so
     * everything the data says about an entry is here.
     */
    private void addEntry(String name, String mode, String verification, String source,
                          String variants, String note) {
        TextView n = new TextView(this);
        n.setText(name);
        n.setTextColor(palette.text);
        n.setTextSize(Ui.textSp(n.getContext(), 1.2857f));
        n.setPadding(0, Ui.dp(this, 8), 0, 0);
        column.addView(n);

        StringBuilder line = new StringBuilder(mode);
        if (verification != null && !verification.isEmpty()) {
            line.append(". ").append(getString(SandhyaReaderActivity.verificationRes(verification)));
        }
        if (source != null && !source.trim().isEmpty()) {
            line.append(". ").append(getString(R.string.source_label)).append(": ").append(source);
        }
        if (variants != null && !variants.trim().isEmpty()) {
            line.append("\n").append(variants);
        }
        if (note != null && !note.trim().isEmpty()) {
            line.append("\n").append(note);
        }
        column.addView(note(line.toString()));
    }

    /** The entry's name in the app language. */
    private static String readingTitle(MantraStore.Mantra m, String lang) {
        if ("ml".equals(lang) && !m.titleMl.isEmpty()) return m.titleMl;
        if (!m.titleEn.isEmpty()) return m.titleEn;
        return m.label(lang);
    }

    private String deityName(String key) {
        switch (key == null ? "" : key) {
            case "shiva": return getString(R.string.deity_shiva);
            case "vishnu": return getString(R.string.deity_vishnu);
            case "devi": return getString(R.string.deity_devi);
            case "ganapati": return getString(R.string.deity_ganapati);
            case "murugan": return getString(R.string.deity_murugan);
            case "hanuman": return getString(R.string.deity_hanuman);
            case "surya": return getString(R.string.deity_surya);
            case "kerala": return getString(R.string.deity_kerala);
            default: return getString(R.string.deity_shanti);
        }
    }

    private TextView note(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.muted);
        t.setTextSize(Ui.textSp(t.getContext(), 1.1429f));
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        t.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        return t;
    }

    private TextView heading(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.text);
        t.setTextSize(Ui.textSp(t.getContext(), 1.4286f));
        t.setTypeface(null, Typeface.BOLD);
        t.setAccessibilityHeading(true);
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 4));
        return t;
    }
}
