package com.accesstechhub.japadeepam;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The Bhagavad Gita as the app reads it: a small index naming its eighteen chapters, and one file
 * per chapter, read when that chapter is opened. A verse carries the Sanskrit in Devanagari, the
 * transliteration, the Malayalam script, and the meaning in English and Malayalam.
 *
 * The index also carries the words this text uses for its own levels, so a count reads "18
 * chapters, 701 verses" and "47 verses" in whichever interface language is running.
 */
public class GitaStore {

    public static class Chapter {
        public final int chapter, verses;
        public final String nameEn, nameMl, meaningEn, file;

        Chapter(JSONObject o) {
            chapter = o.optInt("chapter", 0);
            verses = o.optInt("verses", 0);
            nameEn = o.optString("name_en", "");
            nameMl = o.optString("name_ml", "");
            meaningEn = o.optString("meaning_en", "");
            file = o.optString("file", "chapter-" + chapter + ".json");
        }

        /** The chapter name follows the interface language. */
        public String name(String lang) {
            return "ml".equals(lang) && !nameMl.isEmpty() ? nameMl : nameEn;
        }
    }

    public static class Verse {
        public final int v;
        public final String dev, latin, malayalam, meaningEn, meaningMl;

        Verse(JSONObject o) {
            v = o.optInt("v", 0);
            dev = o.optString("dev", "");
            latin = o.optString("latin", "");
            malayalam = o.optString("malayalam", "");
            meaningEn = o.optString("english", "");
            meaningMl = o.optString("meaning_ml", "");
        }
    }

    private final Context context;
    private List<Chapter> chapters;
    private String nameEn = "", nameMl = "";
    private String unitPlEn = "", unitPlMl = "", subPlEn = "", subPlMl = "";
    private int loadedChapter = -1;
    private List<Verse> loadedVerses;

    public GitaStore(Context c) {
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
        if (chapters != null) return;
        List<Chapter> list = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(read("gita/index.json"));
            nameEn = root.optString("name_en", "");
            nameMl = root.optString("name_ml", "");
            unitPlEn = root.optString("unit_plural_en", "chapters");
            unitPlMl = root.optString("unit_plural_ml", unitPlEn);
            subPlEn = root.optString("subunit_plural_en", "verses");
            subPlMl = root.optString("subunit_plural_ml", subPlEn);
            JSONArray cs = root.optJSONArray("chapter_list");
            if (cs != null) for (int i = 0; i < cs.length(); i++) {
                JSONObject o = cs.optJSONObject(i);
                if (o != null) list.add(new Chapter(o));
            }
        } catch (Throwable ignored) {
            // an unreadable index leaves the section empty rather than closing the app
        }
        chapters = list;
    }

    public List<Chapter> chapters() {
        loadIndex();
        return chapters;
    }

    /** The Gita's own name in the interface language. */
    public String name(String lang) {
        loadIndex();
        return "ml".equals(lang) && !nameMl.isEmpty() ? nameMl : nameEn;
    }

    public String unitPlural(String lang) {
        loadIndex();
        return "ml".equals(lang) && !unitPlMl.isEmpty() ? unitPlMl : unitPlEn;
    }

    public String versePlural(String lang) {
        loadIndex();
        return "ml".equals(lang) && !subPlMl.isEmpty() ? subPlMl : subPlEn;
    }

    public int verseTotal() {
        int total = 0;
        for (Chapter c : chapters()) total += c.verses;
        return total;
    }

    /** The verses of one chapter, read from its own file and kept for the screen that uses them. */
    public synchronized List<Verse> chapter(int number) {
        if (loadedChapter == number && loadedVerses != null) return loadedVerses;
        List<Verse> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(read("gita/chapter-" + number + ".json"));
            JSONArray vs = root.optJSONArray("verses");
            if (vs != null) for (int i = 0; i < vs.length(); i++) {
                JSONObject o = vs.optJSONObject(i);
                if (o != null) out.add(new Verse(o));
            }
        } catch (Throwable ignored) {
            // a missing chapter leaves an empty list; the screen says so
        }
        loadedChapter = number;
        loadedVerses = out;
        return out;
    }
}
