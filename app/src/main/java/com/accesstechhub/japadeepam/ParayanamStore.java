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
        public final int order;
        public final List<Page> pages = new ArrayList<>();

        Entry(JSONObject o) {
            id = o.optString("id", "");
            nameEn = o.optString("name_en", "");
            nameMl = o.optString("name_ml", "");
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
