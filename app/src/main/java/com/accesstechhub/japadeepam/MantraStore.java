package com.accesstechhub.japadeepam;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The mantra list, read from assets/mantras.json, the app's single data source.
 *
 * Every field the file carries is kept here, even the ones a screen does not show, so the
 * data stays complete: id, title_en, tradition, family, deity, devanagari, malayalam,
 * transliteration, iast, meaning_en, meaning_ml, source, variants, note, verification,
 * also_in, tamil, recitation_mode, traditional_count, count_source and mode_note.
 * The user's own mantras are kept separately in Prefs.
 *
 * 'recitation_mode' is the data's own word for what an entry is for, and the screens ask this
 * class rather than deciding from a section:
 * counted_japa  a short nama, repeated on the mala counter.
 * recited_whole a text read through; no count, no bell, nothing added anywhere.
 * both          genuinely used both ways: the reading screen offers Start japa.
 * chant_repeated a call chanted freely, with no mala count and no fixed text length.
 *
 * 'traditional_count' is shown as information only, with its count_source. It never becomes a
 * mala target and never changes the target the user set.
 */
public class MantraStore {

    /** The deity headings, in the order the list shows them. */
    public static final String[] DEITY_KEYS = {
            "shiva", "vishnu", "devi", "ganapati", "murugan", "hanuman", "surya", "shanti", "kerala"
    };

    /**
     * The order a deity's set is shown in, from the data's own mantra_form list: the primary
     * mantra first, then the shorter namas and seed syllables, the Gayatri, the verses, the
     * stotra openings, the Vedic portions and the chants last.
     */
    public static final String[] FORM_ORDER = {
            "moola", "nama", "bija", "gayatri", "shloka", "stotra_opening", "vedic_text", "chant"
    };

    /** One mantra, with everything the data file says about it. */
    public static class Mantra {
        public final String id, mode, titleEn, titleMl, tradition, family, deity, dev, ml, translit, iast,
                meaningEn, meaningMl, source, variants, note, verification, tamil,
                countSource, modeNote, form;
        public final int traditionalCount;
        public final boolean custom;

        Mantra(JSONObject o, boolean custom) {
            this.custom = custom;
            this.id = o.optString("id", "");
            // a mantra typed by the user is his own japa, so it is counted
            this.mode = o.optString("recitation_mode", "counted_japa");
            this.form = o.optString("mantra_form", "");
            this.titleEn = o.optString("title_en", o.optString("text", ""));
            this.titleMl = o.optString("title_ml", "");
            this.tradition = o.optString("tradition", "");
            this.family = o.optString("family", "");
            this.deity = o.optString("deity", "");
            this.dev = o.optString("devanagari", o.optString("text", ""));
            this.ml = o.optString("malayalam", "");
            this.translit = o.optString("transliteration", "");
            this.iast = o.optString("iast", "");
            this.meaningEn = o.optString("meaning_en", "");
            this.meaningMl = o.optString("meaning_ml", "");
            this.source = o.optString("source", "");
            this.variants = o.optString("variants", "");
            this.note = o.optString("note", "");
            this.verification = o.optString("verification", "");
            this.tamil = o.optString("tamil", "");
            this.traditionalCount = o.optInt("traditional_count", 0);
            this.countSource = o.optString("count_source", "");
            this.modeNote = o.optString("mode_note", "");
        }

        /** True when the entry is counted on the mala, either on its own or by his choice. */
        public boolean countedJapa() {
            return "counted_japa".equals(mode);
        }

        /** True when the entry is used both ways, so the reading screen offers Start japa. */
        public boolean both() {
            return "both".equals(mode);
        }

        /** True when tapping the row goes straight to the counter. */
        public boolean goesToCounter() {
            return countedJapa();
        }

        /** True when the entry carries a number a cited source states, for information only. */
        public boolean hasTraditionalCount() {
            return traditionalCount > 0;
        }

        /** The short label: the mantra itself, in the app's script. A typed one is shown as typed. */
        public String label(String lang) {
            if (custom) return dev;
            if ("ml".equals(lang) && !ml.isEmpty()) return ml;
            if (!dev.isEmpty()) return dev;
            return !ml.isEmpty() ? ml : titleEn;
        }

        /** The line under the label: what it is called in English, and who it is for. */
        public String description() {
            if (custom) return "";
            StringBuilder sb = new StringBuilder(titleEn);
            if (!deity.isEmpty()) sb.append(", ").append(deity);
            return sb.toString();
        }

        /** The text line in the chosen reading language. */
        public String readingText(String readingLang) {
            if (custom) return dev;
            return Reading.text(readingLang, dev, ml, translit);
        }

        /** Everything worth hearing about this mantra, for the read action. */
        public String reading(String readingLang) {
            if (custom) return dev;
            StringBuilder sb = new StringBuilder(readingText(readingLang));
            String meaning = "ml".equals(readingLang) && !meaningMl.isEmpty()
                    ? meaningMl : meaningEn;
            if (!meaning.isEmpty()) sb.append(sb.length() > 0 ? ". " : "").append(meaning);
            return sb.toString();
        }
    }

    private final Prefs prefs;
    private final List<Mantra> builtIn;

    public MantraStore(Context c, Prefs prefs) {
        this.prefs = prefs;
        this.builtIn = loadBuiltIn(c);
    }

    private List<Mantra> loadBuiltIn(Context c) {
        List<Mantra> list = new ArrayList<>();
        try (InputStream in = c.getAssets().open("mantras.json")) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            JSONObject root = new JSONObject(out.toString("UTF-8"));
            JSONArray array = root.optJSONArray("entries");
            if (array == null) return list;
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.optJSONObject(i);
                if (o == null || o.optString("id", "").isEmpty()) continue;
                list.add(new Mantra(o, false));
            }
        } catch (Throwable ignored) {
            // a missing or broken file is not a crash: the user can still add his own
        }
        return list;
    }

    /**
     * The heading an entry belongs under. The list is grouped by deity, so the family the data
     * carries only decides the heading: a universal entry sits with the sun when it names the
     * sun, and with the contemplative entries otherwise.
     */
    public static String deityKey(Mantra m) {
        String family = m.family == null ? "" : m.family;
        switch (family) {
            case "Shaiva": return "shiva";
            case "Vaishnava": return "vishnu";
            case "Shakta (Devi)": return "devi";
            case "Ganapatya": return "ganapati";
            case "Kaumara (Murugan)": return "murugan";
            case "Hanuman": return "hanuman";
            case "Saura (Sun)": return "surya";
            case "Shanti / Upanishadic": return "shanti";
            case "Kerala devotional": return "kerala";
            default: break;
        }
        String deity = m.deity == null ? "" : m.deity.toLowerCase(java.util.Locale.US);
        if (deity.contains("sun") || deity.contains("savitr") || deity.contains("surya")) {
            return "surya";
        }
        return "shanti";
    }

    /** What the entry is for, in the app's own words, from its data flag. */
    public static String modeLabel(android.content.Context c, Mantra m) {
        if (m.countedJapa()) return c.getString(R.string.mode_counted);
        if (m.both()) return c.getString(R.string.mode_both);
        if ("chant_repeated".equals(m.mode)) return c.getString(R.string.mode_chant);
        return c.getString(R.string.mode_read);
    }

    /** The built-in mantras, grouped by deity, each group in mantra_form order. */
    public Map<String, List<Mantra>> byDeity() {
        Map<String, List<Mantra>> groups = new LinkedHashMap<>();
        for (String key : DEITY_KEYS) groups.put(key, new ArrayList<>());
        for (Mantra m : builtIn) groups.get(deityKey(m)).add(m);
        Map<String, List<Mantra>> kept = new LinkedHashMap<>();
        for (String key : DEITY_KEYS) {
            List<Mantra> bucket = groups.get(key);
            if (bucket == null || bucket.isEmpty()) continue;
            // a stable sort: the data's own order decides within one form
            bucket.sort((a, b) -> Integer.compare(formRank(a.form), formRank(b.form)));
            kept.put(key, bucket);
        }
        return kept;
    }

    /** Where a form sits in the list order; an unknown form goes last. */
    private static int formRank(String form) {
        for (int i = 0; i < FORM_ORDER.length; i++) {
            if (FORM_ORDER[i].equals(form)) return i;
        }
        return FORM_ORDER.length;
    }

    /** The mantras the user added himself, in the order he added them. */
    public List<Mantra> own() {
        List<Mantra> list = new ArrayList<>();
        JSONArray custom = prefs.customMantras();
        for (int i = 0; i < custom.length(); i++) {
            JSONObject o = custom.optJSONObject(i);
            if (o != null) list.add(new Mantra(o, true));
        }
        return list;
    }

    public List<Mantra> all() {
        List<Mantra> list = new ArrayList<>(builtIn);
        list.addAll(own());
        return list;
    }

    public Mantra byId(String id) {
        if (id == null) return null;
        for (Mantra m : all()) if (id.equals(m.id)) return m;
        return null;
    }

    public Mantra chosen() {
        String id = prefs.mantraId();
        if (id == null) return null;
        Mantra found = byId(id);
        if (found != null) return found;
        // A counted entry from another data file: its name was kept when it was chosen.
        String label = prefs.mantraLabel();
        if (label == null || label.isEmpty()) return null;
        try {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("text", label);
            return new Mantra(o, true);
        } catch (Exception e) {
            return null;
        }
    }

    public boolean isEmpty() {
        return builtIn.isEmpty() && own().isEmpty();
    }
}
