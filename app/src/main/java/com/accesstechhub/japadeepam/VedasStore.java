package com.accesstechhub.japadeepam;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Vedas as the app reads them: a list of Vedas, inside each Veda a small index of its
 * mandalas, and one file per mandala, read when that mandala is opened. The whole Rigveda is
 * twelve megabytes, so it is never parsed at once: the index names the mandalas, and a mandala
 * file carries its suktas and their verses. A Veda added later is one more folder under
 * assets/vedas and one more line in the top index; no code changes for it.
 */
public class VedasStore {

    public static class Veda {
        public final String id, folder, nameEn, nameMl;
        public final int mandalas, suktas, verses;
        /**
         * What this text calls its own levels, in both languages: the Rigveda mandala then sukta,
         * the Yajurveda adhyaya, the Samaveda kanda then dashati, the Atharvaveda kanda then
         * sukta. A Veda with no subunit is read at one level, straight from its own list.
         */
        public final String structure, unitEn, unitMl, unitPlEn, unitPlMl,
                subEn, subMl, subPlEn, subPlMl;

        Veda(JSONObject o) {
            id = o.optString("id", "");
            folder = o.optString("folder", id);
            nameEn = o.optString("name_en", "");
            nameMl = o.optString("name_ml", "");
            mandalas = o.optInt("mandalas", 0);
            suktas = o.optInt("suktas", 0);
            verses = o.optInt("verses", 0);
            structure = o.optString("structure", "");
            unitEn = o.optString("unit_en", "");
            unitMl = o.optString("unit_ml", "");
            unitPlEn = o.optString("unit_plural_en", unitEn);
            unitPlMl = o.optString("unit_plural_ml", unitMl);
            subEn = o.optString("subunit_en", "");
            subMl = o.optString("subunit_ml", "");
            subPlEn = o.optString("subunit_plural_en", subEn);
            subPlMl = o.optString("subunit_plural_ml", subMl);
        }

        /** The name follows the app language. */
        public String name(String appLang) {
            return pick(appLang, nameMl, nameEn);
        }

        /** One word of a text's own structure, in the app language, falling back to English. */
        private static String pick(String appLang, String ml, String en) {
            return "ml".equals(appLang) && !ml.isEmpty() ? ml : en;
        }

        public String unit(String appLang) {
            return pick(appLang, unitMl, unitEn);
        }

        public String unitPlural(String appLang) {
            return pick(appLang, unitPlMl, unitPlEn);
        }

        public String sub(String appLang) {
            return pick(appLang, subMl, subEn);
        }

        public String subPlural(String appLang) {
            return pick(appLang, subPlMl, subPlEn);
        }

        /** A text read at one level only, such as the Yajurveda's adhyayas, has no subunit. */
        public boolean hasSub() {
            return !subEn.isEmpty() || !subMl.isEmpty();
        }
    }

    public static class MandalaInfo {
        public final int mandala, suktas, verses;

        MandalaInfo(JSONObject o) {
            mandala = o.optInt("mandala", 0);
            suktas = o.optInt("suktas", 0);
            verses = o.optInt("verses", 0);
        }
    }

    /** A JSON string, or an empty string when the field is missing or holds a JSON null. */
    private static String text(JSONObject o, String name) {
        if (o.isNull(name)) return "";
        String v = o.optString(name, "");
        return "null".equals(v) ? "" : v;
    }

    public static class Verse {
        public final int v;
        public final String dev, latin, english, malayalam, mlVerses;
        /**
         * Where this verse's English comes from, when the data says. Most read "Griffith, this
         * verse"; the Samaveda verses Griffith never translated name the Rigveda verse his English
         * was taken from and what differs, and that is shown on the page.
         */
        public final String englishSource;
        /** The plain case, which is not worth printing on every page. */
        public static final String SAME_VERSE = "Griffith, this verse";

        Verse(JSONObject o) {
            v = o.optInt("v", 0);
            // optString answers "null" for a JSON null, so the nulls are checked by hand
            dev = text(o, "dev");
            latin = text(o, "latin");
            english = text(o, "english");
            malayalam = text(o, "malayalam");
            mlVerses = o.optString("ml_verses", "");
            englishSource = text(o, "english_source");
        }

        /** True when the English needs a word of explanation on the page. */
        public boolean englishSourceWorthShowing() {
            return !englishSource.isEmpty() && !SAME_VERSE.equals(englishSource);
        }

        /**
         * Vallathol's stanza often covers two Vedic verses, and the same stanza is written on both
         * of them. It is shown on the first verse it covers and left off the second, so it never
         * appears twice.
         */
        public String malayalamHere() {
            if (malayalam.isEmpty()) return "";
            String first = mlVerses.split("-")[0].trim();
            if (first.isEmpty()) return malayalam;
            try {
                return Integer.parseInt(first) == v ? malayalam : "";
            } catch (NumberFormatException e) {
                return malayalam;
            }
        }
    }

    public static class Sukta {
        public final int mandala, sukta, verseCount;
        public final String id, rishi, chandas, devata, anukramani;
        /** The Samaveda numbers its dashatis 1.1.1.1 rather than counting them, so the data
         *  carries the number it uses; empty where the subunit is a plain count. */
        public final String dashati;
        public final List<String> englishBlocks = new ArrayList<>();
        public final List<Verse> verses = new ArrayList<>();

        Sukta(JSONObject o, int mandalaNumber) {
            // the mandala files do not repeat the mandala number on every sukta, so the number of
            // the file it was read from is the answer; a sukta that carries its own wins
            mandala = o.optInt("mandala", mandalaNumber);
            sukta = o.optInt("sukta", 0);
            verseCount = o.optInt("verse_count", 0);
            id = o.optString("id", "");
            dashati = text(o, "dashati");
            rishi = text(o, "rishi");
            chandas = text(o, "chandas");
            devata = text(o, "devata");
            anukramani = o.optString("anukramani_ml", "");
            JSONArray blocks = o.optJSONArray("english_blocks");
            if (blocks != null) {
                for (int i = 0; i < blocks.length(); i++) {
                    String b = blocks.optString(i, "");
                    if (!b.trim().isEmpty()) englishBlocks.add(b);
                }
            }
            JSONArray vs = o.optJSONArray("verses");
            if (vs != null) {
                for (int i = 0; i < vs.length(); i++) {
                    JSONObject one = vs.optJSONObject(i);
                    if (one != null) verses.add(new Verse(one));
                }
            }
        }

        /**
         * Griffith merged some verses into one stanza, so those verses carry no English of their
         * own. The sukta's own English then stands in, rather than an empty meaning.
         */
        public String englishFor(Verse verse) {
            if (!verse.english.isEmpty()) return verse.english;
            StringBuilder sb = new StringBuilder();
            for (String b : englishBlocks) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(b);
            }
            return sb.toString();
        }
    }

    private final Context context;
    private List<Veda> vedas;
    private final Map<String, List<MandalaInfo>> mandalasByVeda = new HashMap<>();
    private String loadedVeda;
    private int loadedMandala = -1;
    private List<Sukta> loadedSuktas;

    public VedasStore(Context c) {
        context = c.getApplicationContext();
    }

    private String read(String path) throws Exception {
        try (InputStream in = context.getAssets().open(path)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(1024, in.available()));
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            return out.toString("UTF-8");
        }
    }

    private void loadIndex() {
        if (vedas != null) return;
        List<Veda> list = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(read("vedas/index.json"));
            JSONArray vs = root.optJSONArray("vedas");
            if (vs != null) for (int i = 0; i < vs.length(); i++) {
                JSONObject o = vs.optJSONObject(i);
                if (o != null) list.add(new Veda(o));
            }
        } catch (Throwable ignored) {
            // an unreadable index leaves the section empty rather than closing the app
        }
        vedas = list;
    }

    public List<Veda> vedas() {
        loadIndex();
        return vedas;
    }

    /** A Veda whose texts are not in the app yet is not listed, so nothing on the screen is a placeholder. */
    public List<Veda> vedasWithData() {
        List<Veda> out = new ArrayList<>();
        for (Veda v : vedas()) if (v.mandalas > 0) out.add(v);
        return out;
    }

    public Veda veda(String id) {
        if (id == null) return null;
        for (Veda v : vedas()) if (id.equals(v.id)) return v;
        return null;
    }

    /**
     * What one Veda holds, in that text's own words: "10 mandalas, 1028 suktas, 10552 verses" for
     * the Rigveda, "40 adhyayas, 1975 verses" for the Yajurveda.
     */
    public String counts(Veda v, String appLang) {
        if (v == null) return "";
        String units = context.getString(R.string.count_named, v.mandalas, v.unitPlural(appLang));
        String verses = context.getString(R.string.count_verses, v.verses);
        if (v.hasSub()) {
            String subs = context.getString(R.string.count_named, v.suktas, v.subPlural(appLang));
            units = context.getString(R.string.count_pair, units, subs);
        }
        return context.getString(R.string.count_pair, units, verses);
    }

    private String folderOf(String vedaId) {
        Veda v = veda(vedaId);
        if (v == null) return vedaId == null ? "" : vedaId;
        return v.folder.isEmpty() ? v.id : v.folder;
    }

    /** The mandalas of one Veda, from that Veda's own index file. */
    public List<MandalaInfo> mandalas(String vedaId) {
        loadIndex();
        String key = vedaId == null ? "" : vedaId;
        List<MandalaInfo> cached = mandalasByVeda.get(key);
        if (cached != null) return cached;
        List<MandalaInfo> out = new ArrayList<>();
        String folder = folderOf(key);
        if (!folder.isEmpty()) {
            try {
                JSONObject root = new JSONObject(read("vedas/" + folder + "/index.json"));
                JSONArray ms = root.optJSONArray("mandalas");
                if (ms != null) for (int i = 0; i < ms.length(); i++) {
                    JSONObject o = ms.optJSONObject(i);
                    if (o != null) out.add(new MandalaInfo(o));
                }
            } catch (Throwable ignored) {
                // a Veda without an index stays empty; the screen says so
            }
        }
        mandalasByVeda.put(key, out);
        return out;
    }

    /** The suktas of one mandala of one Veda, read from that mandala's own file and kept. */
    public synchronized List<Sukta> mandala(String vedaId, int mandalaNumber) {
        String folder = folderOf(vedaId);
        if (folder.equals(loadedVeda) && loadedMandala == mandalaNumber && loadedSuktas != null) {
            return loadedSuktas;
        }
        List<Sukta> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(read("vedas/" + folder + "/mandala-" + mandalaNumber + ".json"));
            JSONArray ss = root.optJSONArray("suktas");
            if (ss != null) for (int i = 0; i < ss.length(); i++) {
                JSONObject o = ss.optJSONObject(i);
                if (o != null) out.add(new Sukta(o, mandalaNumber));
            }
        } catch (Throwable ignored) {
            // a missing mandala leaves an empty list; the screen says so
        }
        loadedVeda = folder;
        loadedMandala = mandalaNumber;
        loadedSuktas = out;
        return out;
    }
}
