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
 * The daily recitations of a Kerala home, read from assets/sandhya.json, unchanged.
 *
 * The section is Nitya Namam: the whole day in four groups, morning, noon, evening and night. The
 * evening is the dusk survey the app has always carried and keeps its own sub-headings. These are
 * recitations to read, never japa counts: nothing here is ever chosen as the counting mantra, and
 * no bead count or duration is shown anywhere, because none is verified.
 *
 * Every entry and step keeps its verification tag and its source, and its own 'mode' flag. The flag
 * is read, not assumed: 'recited' opens the reading screen, 'counted' would go through the counter
 * like a mantra. Every entry in the data says 'recited' today.
 */
public class SandhyaStore {

    public static class Group {
        /** title is the combined form the file also carries; the heading comes from the two fields. */
        public final String id, title, titleEn, titleMl, description, descriptionMl, mode;
        public final List<String> entryIds = new ArrayList<>();

        Group(JSONObject o) {
            id = o.optString("id", "");
            mode = o.optString("recitation_mode", "recited_whole");
            title = o.optString("title", "");
            titleEn = o.optString("title_en", "");
            titleMl = o.optString("title_ml", "");
            description = o.optString("description", "");
            descriptionMl = o.optString("description_ml", "");
            JSONArray ids = o.optJSONArray("entry_ids");
            if (ids != null) for (int i = 0; i < ids.length(); i++) entryIds.add(ids.optString(i, ""));
        }

        /** The heading in the interface language, the combined title only when both fields are absent. */
        public String heading(String lang) {
            return headingIn(lang, titleEn, titleMl, title);
        }

        /** What the group holds, in the interface language, the English only when Malayalam is absent. */
        public String about(String lang) {
            return headingIn(lang, description, descriptionMl, description);
        }
    }

    /** One heading in the interface language, falling back to the other language, then to the file's own. */
    static String headingIn(String lang, String en, String ml, String combined) {
        String e = en == null ? "" : en;
        String m = ml == null ? "" : ml;
        if ("ml".equals(lang)) {
            if (!m.isEmpty()) return m;
            if (!e.isEmpty()) return e;
        } else {
            if (!e.isEmpty()) return e;
            if (!m.isEmpty()) return m;
        }
        return combined == null ? "" : combined;
    }

    public static class Entry {
        public final String id, mode, group, deityKey, nameEn, nameMl, titleMl, who, when, form, repetition, textNote,
                firstStanza, dev, ml, transliteration, meaningEn, meaningMl, source, verification,
                stepsRef, versesRef, variantOf, differences, eveningSubgroup;
        /**
         * True where the entry is a pointer into a longer text and carries no meaning of its own by
         * design, so the page does not tell the reader a meaning is missing.
         */
        public final boolean noMeaningExpected;

        Entry(JSONObject o) {
            id = o.optString("id", "");
            // a recitation is read unless its data says otherwise
            mode = o.optString("recitation_mode", "recited_whole");
            group = o.optString("group", "");
            deityKey = o.optString("deity_key", "");
            nameEn = o.optString("name_en", "");
            nameMl = o.optString("name_ml", "");
            titleMl = o.optString("title_ml", "");
            who = o.optString("who", "");
            when = o.optString("when", "");
            form = o.optString("form", "");
            repetition = o.optString("repetition", "");
            textNote = o.optString("text_note", "");
            firstStanza = o.optString("first_stanza_malayalam", "");
            // the Sanskrit verses carry their Devanagari; the Malayalam and Tamil compositions
            // carry none, so the page shows the Malayalam and the Latin line and no empty script
            dev = o.optString("devanagari", "");
            ml = o.optString("malayalam", "");
            transliteration = o.optString("transliteration", "");
            meaningEn = o.optString("meaning_en", "");
            meaningMl = o.optString("meaning_ml", "");
            source = o.optString("source", "");
            verification = o.optString("verification", "");
            stepsRef = o.optString("steps_ref", "");
            versesRef = o.optString("verses_ref", "");
            variantOf = o.optString("variant_of", "");
            differences = o.optString("differences", "");
            eveningSubgroup = o.optString("evening_subgroup", "");
            noMeaningExpected = o.optBoolean("no_meaning_expected", false);
            // deliberately not read: "duration". No time or bead count is shown for these.
        }

        public String name(String lang) {
            return "ml".equals(lang) && !nameMl.isEmpty() ? nameMl : nameEn;
        }

        /** The name a row shows: the Malayalam title in Malayalam, the English name otherwise. */
        public String rowTitle(String lang) {
            if ("ml".equals(lang) && !titleMl.isEmpty()) return titleMl;
            return name(lang);
        }

        /** True only when the data flags this entry as counted; the app then counts it. */
        public boolean counted() {
            return "counted_japa".equals(mode) || "both".equals(mode);
        }
    }

    /** One sub-heading of the evening group: the dusk namas, the household order, the rest. */
    public static class Subgroup {
        public final String id, title, titleEn, titleMl, description, descriptionMl;
        public final List<String> entryIds = new ArrayList<>();

        Subgroup(JSONObject o) {
            id = o.optString("id", "");
            title = o.optString("title", "");
            titleEn = o.optString("title_en", "");
            titleMl = o.optString("title_ml", "");
            description = o.optString("description", "");
            descriptionMl = o.optString("description_ml", "");
            JSONArray ids = o.optJSONArray("entry_ids");
            if (ids != null) for (int i = 0; i < ids.length(); i++) entryIds.add(ids.optString(i, ""));
        }

        /** The sub-heading in the interface language, the combined title only when both fields are absent. */
        public String heading(String lang) {
            return headingIn(lang, titleEn, titleMl, title);
        }

        /** What the sub-heading holds, in the interface language. */
        public String about(String lang) {
            return headingIn(lang, description, descriptionMl, description);
        }
    }

    public static class Step {
        public final int n;
        public final String mode, section, titleEn, titleMl, dev, ml, translit, repetition,
                meaningEn, meaningMl, source, verification, variants, note;

        Step(JSONObject o) {
            n = o.optInt("n", 0);
            mode = o.optString("recitation_mode", "recited_whole");
            section = o.optString("section", "");
            titleEn = o.optString("title_en", "");
            titleMl = o.optString("title_ml", "");
            dev = o.optString("devanagari", "");
            ml = o.optString("malayalam", "");
            translit = o.optString("transliteration", "");
            repetition = o.optString("repetition", "");
            meaningEn = o.optString("meaning_en", "");
            meaningMl = o.optString("meaning_ml", "");
            source = o.optString("source", "");
            verification = o.optString("verification", "");
            variants = o.optString("variants", "");
            note = o.optString("note", "");
        }

        public String title(String lang) {
            return "ml".equals(lang) && !titleMl.isEmpty() ? titleMl : titleEn;
        }

        public boolean counted() {
            return "counted_japa".equals(mode) || "both".equals(mode);
        }

        public boolean unverified() {
            return "unverified-text".equals(verification) || verification.isEmpty();
        }
    }

    public static class Verse {
        public final int n;
        public final String ml, translit, meaningEn, meaningMl;

        Verse(JSONObject o) {
            n = o.optInt("n", 0);
            ml = o.optString("malayalam", "");
            translit = o.optString("transliteration", "");
            meaningEn = o.optString("meaning_en", "");
            meaningMl = o.optString("meaning_ml", "");
        }
    }

    public final List<Group> groups = new ArrayList<>();
    public final List<Subgroup> eveningSubgroups = new ArrayList<>();
    public final List<Entry> entries = new ArrayList<>();
    public final Map<String, List<String>> stanzas = new LinkedHashMap<>();
    public final Map<String, List<Verse>> verses = new LinkedHashMap<>();
    public final Map<String, List<String>> blocks = new LinkedHashMap<>();
    public final Map<String, List<String>> closingVerses = new LinkedHashMap<>();
    public final List<Step> steps = new ArrayList<>();
    public String sequenceNote = "";
    public final Map<String, String> textNotes = new LinkedHashMap<>();
    /** One meaning per page, where the data carries them: text key to page number to {en, ml}. */
    public final Map<String, Map<Integer, String[]>> pageMeanings = new LinkedHashMap<>();
    /** The source's own irregularities, kept as printed rather than corrected. */
    public final Map<String, List<String>> textQuirks = new LinkedHashMap<>();

    public SandhyaStore(Context c) {
        try (InputStream in = c.getAssets().open("sandhya.json")) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            JSONObject root = new JSONObject(out.toString("UTF-8"));

            JSONArray gs = root.optJSONArray("groups");
            if (gs != null) for (int i = 0; i < gs.length(); i++) {
                JSONObject o = gs.optJSONObject(i);
                if (o != null) groups.add(new Group(o));
            }
            JSONArray es = root.optJSONArray("entries");
            if (es != null) for (int i = 0; i < es.length(); i++) {
                JSONObject o = es.optJSONObject(i);
                if (o != null && !o.optString("id", "").isEmpty()) entries.add(new Entry(o));
            }
            JSONArray sg = root.optJSONArray("evening_subgroups");
            if (sg != null) for (int i = 0; i < sg.length(); i++) {
                JSONObject o = sg.optJSONObject(i);
                if (o != null && !o.optString("id", "").isEmpty()) eveningSubgroups.add(new Subgroup(o));
            }

            JSONObject texts = root.optJSONObject("texts");
            if (texts != null) {
                JSONObject stepsObj = texts.optJSONObject("household_steps");
                if (stepsObj != null) {
                    sequenceNote = stepsObj.optString("note", "");
                    JSONArray ss = stepsObj.optJSONArray("steps");
                    if (ss != null) for (int i = 0; i < ss.length(); i++) {
                        JSONObject o = ss.optJSONObject(i);
                        if (o != null) steps.add(new Step(o));
                    }
                }
                for (java.util.Iterator<String> it = texts.keys(); it.hasNext(); ) {
                    String key = it.next();
                    JSONObject t = texts.optJSONObject(key);
                    if (t == null || "household_steps".equals(key)) continue;
                    textNotes.put(key, t.optString("note", ""));
                    JSONArray qs = t.optJSONArray("source_quirks");
                    if (qs != null) {
                        List<String> quirks = new ArrayList<>();
                        for (int i = 0; i < qs.length(); i++) quirks.add(qs.optString(i, ""));
                        textQuirks.put(key, quirks);
                    }
                    JSONArray bl = t.optJSONArray("blocks");
                    if (bl != null) {
                        List<String> list = new ArrayList<>();
                        for (int i = 0; i < bl.length(); i++) list.add(bl.optString(i, ""));
                        blocks.put(key, list);
                    }
                    JSONArray cv = t.optJSONArray("closing_verses");
                    if (cv != null) {
                        List<String> list = new ArrayList<>();
                        for (int i = 0; i < cv.length(); i++) list.add(cv.optString(i, ""));
                        closingVerses.put(key, list);
                    }
                    JSONObject pm = t.optJSONObject("page_meanings");
                    if (pm != null) {
                        Map<Integer, String[]> pages = new LinkedHashMap<>();
                        for (java.util.Iterator<String> pit = pm.keys(); pit.hasNext(); ) {
                            String num = pit.next();
                            JSONObject one = pm.optJSONObject(num);
                            if (one == null) continue;
                            try {
                                pages.put(Integer.parseInt(num), new String[]{
                                        one.optString("en", ""), one.optString("ml", "")});
                            } catch (NumberFormatException ignored) {
                                // a key that is not a page number is not a page
                            }
                        }
                        pageMeanings.put(key, pages);
                    }
                    JSONArray st = t.optJSONArray("stanzas");
                    if (st != null) {
                        List<String> list = new ArrayList<>();
                        for (int i = 0; i < st.length(); i++) list.add(st.optString(i, ""));
                        stanzas.put(key, list);
                    }
                    JSONArray vs = t.optJSONArray("verses");
                    if (vs != null) {
                        List<Verse> list = new ArrayList<>();
                        for (int i = 0; i < vs.length(); i++) {
                            JSONObject o = vs.optJSONObject(i);
                            if (o != null) list.add(new Verse(o));
                        }
                        verses.put(key, list);
                    }
                }
            }
        } catch (Throwable ignored) {
            // a missing file leaves the section empty rather than crashing
        }
    }

    /**
     * True when there is something to read: printed blocks, stanzas, verses, a household step
     * sequence, or a single stanza. An entry with none of these opens on nothing, so it is not
     * offered in the reading list; it stays in Sources and verification.
     */
    public boolean hasText(Entry e) {
        if (e == null) return false;
        if (!e.stepsRef.isEmpty() && !steps.isEmpty()) return true;
        if (!e.versesRef.isEmpty()) {
            List<String> printedBlocks = this.blocks.get(e.versesRef);
            if (printedBlocks != null && !printedBlocks.isEmpty()) return true;
            List<String> stanzaList = this.stanzas.get(e.versesRef);
            if (stanzaList != null && !stanzaList.isEmpty()) return true;
            List<Verse> verseList = this.verses.get(e.versesRef);
            if (verseList != null && !verseList.isEmpty()) return true;
        }
        return !e.firstStanza.trim().isEmpty() || !e.transliteration.trim().isEmpty()
                || !e.ml.trim().isEmpty() || !e.dev.trim().isEmpty();
    }

    public Entry byId(String id) {
        for (Entry e : entries) if (e.id.equals(id)) return e;
        return null;
    }

    public Subgroup subgroup(String id) {
        if (id == null || id.isEmpty()) return null;
        for (Subgroup s : eveningSubgroups) if (s.id.equals(id)) return s;
        return null;
    }

    public Group groupOf(Entry e) {
        for (Group g : groups) if (g.entryIds.contains(e.id)) return g;
        return null;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
