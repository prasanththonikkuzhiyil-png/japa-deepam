package com.accesstechhub.japadeepam;

import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One place to check every text before release: each mantra, each sandhya nama, each recitation,
 * each Veda and the Bhagavad Gita, with the verification the data carries and the source it came
 * from. Nothing is written here that is not in the data files. The lamp's own credit line stands at
 * the foot, because this is the app's credits screen as well.
 */
public class SourcesActivity extends SettingsActivity {

    @Override
    void render() {
        column.removeAllViews();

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

        // the three scripture sections read 2.5 MB of data files between them, so they are built
        // off the drawing thread and added when they are ready
        final LinearLayout scriptures = new LinearLayout(this);
        scriptures.setOrientation(LinearLayout.VERTICAL);
        column.addView(scriptures);
        final TextView waiting = note(getString(R.string.sources_loading));
        scriptures.addView(waiting);
        new Thread(() -> {
            final List<Item> items = scriptureItems(lang);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                scriptures.removeAllViews();
                for (Item item : items) {
                    if (item.kind == Item.HEADING) scriptures.addView(heading(item.text));
                    else if (item.kind == Item.NAME) scriptures.addView(entryName(item.text));
                    else scriptures.addView(note(item.text));
                }
            });
        }, "sources-scriptures").start();

        // the one picture in the app that is not the owner's own work
        column.addView(heading(getString(R.string.sources_credit_title)));
        column.addView(note(getString(R.string.sources_credit)));
        column.addView(note(getString(R.string.sources_credit_url)));

        applyAnimations();
    }

    /** One line of the scripture sections: a heading, an entry's name, or the record under it. */
    private static final class Item {
        static final int HEADING = 0, NAME = 1, BODY = 2;
        final int kind;
        final String text;

        Item(int kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    /**
     * The recitations, the four Vedas and the Bhagavad Gita, straight out of the data files: what
     * each text is, how far it is verified, where it comes from and how much of it there is. Runs on
     * a background thread; only the finished lines come back to the screen.
     */
    private List<Item> scriptureItems(String lang) {
        List<Item> out = new ArrayList<>();
        try {
            ParayanamStore parayanam = new ParayanamStore(this);
            if (!parayanam.entries.isEmpty()) {
                out.add(new Item(Item.HEADING, getString(R.string.parayanam_tab)));
                out.add(new Item(Item.BODY, getString(R.string.sources_note_recitations)));
                for (ParayanamStore.Entry e : parayanam.entries) {
                    out.add(new Item(Item.NAME, e.name(lang)));
                    StringBuilder line = new StringBuilder(getString(R.string.mode_read));
                    if (!e.verification.isEmpty()) {
                        line.append(". ")
                                .append(getString(SandhyaReaderActivity.verificationRes(e.verification)));
                    }
                    if (!e.source.trim().isEmpty()) {
                        line.append(". ").append(getString(R.string.source_label)).append(": ")
                                .append(e.source);
                    }
                    if (e.pagesDeclared > 0) {
                        line.append("\n").append(getString(R.string.sources_pages, e.pagesDeclared));
                    }
                    out.add(new Item(Item.BODY, line.toString()));
                    // the Ashtapadi's meanings carry a permission to seek: the credit is printed
                    // under the entry, in the words the researcher set, edition details and all
                    if ("ashtapadi".equals(e.id)) {
                        out.add(new Item(Item.BODY, getString(R.string.sources_ashtapadi_credit)));
                    }
                }
            }
        } catch (Throwable ignored) {
            // a missing file leaves that section out rather than failing the screen
        }
        try {
            VedasStore vedas = new VedasStore(this);
            List<VedasStore.Veda> withData = vedas.vedasWithData();
            if (!withData.isEmpty()) {
                out.add(new Item(Item.HEADING, getString(R.string.vedas_section)));
                out.add(new Item(Item.BODY, getString(R.string.sources_note_vedas)));
                for (VedasStore.Veda v : withData) {
                    out.add(new Item(Item.NAME, v.name(lang)));
                    StringBuilder line = new StringBuilder(vedas.counts(v, lang));
                    String folder = v.folder.isEmpty() ? v.id : v.folder;
                    JSONObject own = assetJson("vedas/" + folder + "/index.json");
                    if (own != null) {
                        String recension = own.optString("recension", "").trim();
                        if (!recension.isEmpty()) {
                            line.append(". ").append(getString(R.string.sources_recension))
                                    .append(": ").append(recension);
                        }
                        String sources = describeSources(own.optJSONObject("sources"));
                        if (!sources.isEmpty()) {
                            line.append("\n").append(getString(R.string.source_label)).append(": ")
                                    .append(sources);
                        }
                    }
                    out.add(new Item(Item.BODY, line.toString()));
                    // the kandas that carry a source of their own, and where the English came from
                    addKandaSources(out, v, folder);
                }
            }
        } catch (Throwable ignored) {
            // same: the section is left out rather than breaking the record
        }
        try {
            GitaStore gita = new GitaStore(this);
            List<GitaStore.Chapter> chapters = gita.chapters();
            if (!chapters.isEmpty()) {
                out.add(new Item(Item.HEADING, getString(R.string.gita_section)));
                out.add(new Item(Item.BODY, getString(R.string.sources_note_gita)));
                JSONObject index = assetJson("gita/index.json");
                String recension = index == null ? "" : index.optString("recension", "").trim();
                if (!recension.isEmpty()) {
                    out.add(new Item(Item.BODY, getString(R.string.sources_recension) + ": " + recension));
                }
                // what each verse carries: the source with its verse reference taken off the front,
                // and the verifications the chapters use
                java.util.LinkedHashSet<String> sources = new java.util.LinkedHashSet<>();
                java.util.LinkedHashSet<String> verifications = new java.util.LinkedHashSet<>();
                for (int i = 1; i <= chapters.size(); i++) {
                    JSONObject chapter = assetJson("gita/chapter-" + i + ".json");
                    if (chapter == null) continue;
                    JSONArray verses = chapter.optJSONArray("verses");
                    if (verses == null) continue;
                    for (int j = 0; j < verses.length(); j++) {
                        JSONObject verse = verses.optJSONObject(j);
                        if (verse == null) continue;
                        String source = verse.optString("source", "").trim();
                        int cut = source.indexOf('\u00b7');
                        if (cut > 0) source = source.substring(cut + 1).trim();
                        if (!source.isEmpty()) sources.add(source);
                        String verification = verse.optString("verification", "").trim();
                        if (!verification.isEmpty()) verifications.add(verification);
                    }
                }
                for (String verification : verifications) {
                    out.add(new Item(Item.BODY,
                            getString(SandhyaReaderActivity.verificationRes(verification))));
                }
                for (String source : sources) {
                    out.add(new Item(Item.BODY,
                            getString(R.string.source_label) + ": " + source));
                }
                for (GitaStore.Chapter c : chapters) {
                    out.add(new Item(Item.NAME, getString(R.string.gita_chapter_row, c.chapter,
                            c.name(lang))));
                    String meaning = c.meaningEn == null ? "" : c.meaningEn.trim();
                    StringBuilder line = new StringBuilder(
                            getString(R.string.sources_verses, c.verses));
                    if (!meaning.isEmpty()) line.append(". ").append(meaning);
                    out.add(new Item(Item.BODY, line.toString()));
                }
            }
        } catch (Throwable ignored) {
            // as above
        }
        return out;
    }

    /**
     * The kandas of one Veda that carry sources of their own (the two Samaveda kandas added in
     * build 83 do), and the count of verses whose English is Griffith's own and whose English was
     * taken from a near-identical verse. One kanda file is read at a time, so the peak is one file.
     */
    private void addKandaSources(List<Item> out, VedasStore.Veda veda, String folder) {
        int own = 0, borrowed = 0;
        for (int i = 1; i <= veda.mandalas; i++) {
            JSONObject kanda = assetJson("vedas/" + folder + "/mandala-" + i + ".json");
            if (kanda == null) continue;
            String name = kanda.optString("name_en", "").trim();
            String sources = describeSources(kanda.optJSONObject("sources"));
            if (!sources.isEmpty()) {
                String label = name.isEmpty() ? String.valueOf(i) : name;
                out.add(new Item(Item.NAME, label));
                out.add(new Item(Item.BODY,
                        getString(R.string.source_label) + ": " + sources));
            }
            JSONArray suktas = kanda.optJSONArray("suktas");
            if (suktas == null) continue;
            for (int s = 0; s < suktas.length(); s++) {
                JSONObject sukta = suktas.optJSONObject(s);
                JSONArray verses = sukta == null ? null : sukta.optJSONArray("verses");
                if (verses == null) continue;
                for (int j = 0; j < verses.length(); j++) {
                    JSONObject verse = verses.optJSONObject(j);
                    if (verse == null) continue;
                    String from = verse.optString("english_source", "").trim();
                    if (from.isEmpty()) continue;
                    if (VedasStore.Verse.SAME_VERSE.equals(from)) own++;
                    else borrowed++;
                }
            }
        }
        if (own + borrowed > 0) {
            out.add(new Item(Item.BODY, borrowed == 0
                    ? getString(R.string.sources_english_plain, own)
                    : getString(R.string.sources_english_mixed, own, borrowed)));
        }
    }

    /** One of the data files, read as JSON; null when it is not there. */
    private JSONObject assetJson(String path) {
        try (java.io.InputStream in = getAssets().open(path)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            return new JSONObject(out.toString("UTF-8"));
        } catch (Throwable t) {
            return null;
        }
    }

    /** A Veda's sources, one line each: the Sanskrit text, then the English rendering. */
    private static String describeSources(JSONObject sources) {
        if (sources == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String key : new String[]{"sanskrit", "english"}) {
            JSONObject one = sources.optJSONObject(key);
            if (one == null) continue;
            String name = one.optString("name", "").trim();
            String url = one.optString("url", "").trim();
            if (name.isEmpty() && url.isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(name);
            if (!url.isEmpty()) sb.append(" (").append(url).append(")");
        }
        return sb.toString();
    }

    /** An entry's own name, in the same size as the entries above it. */
    private TextView entryName(String text) {
        TextView n = new TextView(this);
        n.setText(text);
        n.setTextColor(palette.text);
        n.setTextSize(Ui.textSp(n.getContext(), 1.2857f));
        n.setPadding(0, Ui.dp(this, 8), 0, 0);
        return n;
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
