package com.accesstechhub.japadeepam;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The Parayanam list: the long recitations, read page by page. The data file carries every page
 * with its scripts and, where the researcher found one, its meaning.
 */
public class ParayanamStore {

    public static class Page {
        public final String ml, latin, dev, meaningEn, meaningMl;

        Page(JSONObject o) {
            ml = o.optString("ml", "");
            latin = o.optString("latin", "");
            dev = o.optString("dev", "");
            meaningEn = o.optString("meaning_en", "");
            meaningMl = o.optString("meaning_ml", "");
        }
    }

    public static class Entry {
        public final String id, nameEn, nameMl;
        /** Where the text comes from and how far it is verified, as the data file states it. */
        public final String source, verification;
        /** The pages the data declares for this text, and what it calls one. */
        public final int pagesDeclared;
        public final String pageUnit;
        public final int order;
        public final List<Page> pages = new ArrayList<>();

        Entry(JSONObject o) {
            id = o.optString("id", "");
            nameEn = o.optString("name_en", "");
            nameMl = o.optString("name_ml", "");
            source = o.optString("source", "");
            verification = o.optString("verification", "");
            pagesDeclared = o.optInt("page_count_declared", 0);
            pageUnit = o.optString("page_unit", "");
            order = o.optInt("order", 0);
            JSONArray list = o.optJSONArray("pages");
            if (list != null) {
                for (int i = 0; i < list.length(); i++) {
                    JSONObject page = list.optJSONObject(i);
                    if (page != null) pages.add(new Page(page));
                }
            }
        }

        /** The entry's name in the reading language. */
        public String name(String lang) {
            return "ml".equals(lang) && !nameMl.isEmpty() ? nameMl : nameEn;
        }
    }

    /**
     * The ids of the recitations, so the Nitya Namam list can leave those entries out before any
     * tab has been opened, without reading the 1.25 MB file on the main thread.
     * tools/check-duplicates.py fails the build if this set and parayanam.json ever disagree.
     */
    public static final java.util.Set<String> IDS =
            java.util.Collections.unmodifiableSet(new java.util.LinkedHashSet<>(
                    java.util.Arrays.asList("harinama_kirtan", "daivadasakam", "harivarasanam",
                            "jnanappana", "ashtapadi", "vishnu_sahasranama", "narayaneeyam")));

    public final List<Entry> entries = new ArrayList<>();

    public ParayanamStore(Context c) {
        try (InputStream in = c.getAssets().open("parayanam.json")) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            JSONObject root = new JSONObject(out.toString("UTF-8"));
            JSONArray list = root.optJSONArray("entries");
            if (list != null) {
                for (int i = 0; i < list.length(); i++) {
                    JSONObject o = list.optJSONObject(i);
                    if (o != null && !o.optString("id", "").isEmpty()) entries.add(new Entry(o));
                }
            }
        } catch (Throwable ignored) {
            // a missing file leaves the section empty rather than crashing
        }
    }

    public Entry byId(String id) {
        for (Entry e : entries) if (e.id.equals(id)) return e;
        return null;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
