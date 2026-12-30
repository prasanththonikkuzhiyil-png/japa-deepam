package com.accesstechhub.japadeepam;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/** All stored state: settings, the current session, the saved dhikr library and daily totals. */
public final class Prefs {

    private static final String FILE = "japadeepam";

    /** Readable names for installed speech engines, filled whenever they are listed. */
    public static final java.util.Map<String, String> ENGINE_NAMES = new java.util.concurrent.ConcurrentHashMap<>();


    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
        if (!sp.getBoolean("readingLangMlOnce", false)) {
            // the reading language used to start as Sanskrit. It starts as Malayalam now, so an
            // install that never chose one is moved over once, and a chosen language is kept.
            if (!sp.getBoolean("readingLangChosen", false)
                    && "sa".equals(sp.getString("readingLang", "ml"))) {
                // only an install that never chose one is moved; a chosen Sanskrit stays chosen
                sp.edit().putString("readingLang", "ml").apply();
            }
            sp.edit().putBoolean("readingLangMlOnce", true).apply();
        }
        if (!sp.getBoolean("readingModeChosen", false)) {
            // Reading mode started on in the builds before this one, and the switch did not record
            // a choice, so nobody has one: everyone lands on off. From this build on, turning it on
            // is remembered and never overridden.
            if (sp.contains("readingMode") || sp.contains("textToSpeech")) {
                sp.edit().remove("readingMode").remove("textToSpeech").apply();
            }
        }
        if (!sp.getBoolean("animationsMerged1", false)) {
            // Graphics and Animations off were two switches doing one job. One switch now, and it
            // starts off on an install where either of them was off, so nothing changes underfoot.
            boolean wasOn = sp.getBoolean("graphics", true) && !sp.getBoolean("animationsOff", false);
            sp.edit().putBoolean("animations", wasOn)
                    .putBoolean("animationsMerged1", true)
                    .remove("graphics")
                    .remove("animationsOff")
                    .apply();
        }
        if (!sp.getBoolean("readingLangSet", false)) {
            // a fresh install reads in Malayalam, whatever the app's own language is
            sp.edit().putString("lang", sp.getString("lang", "en"))
                    .putString("readingLang", "ml")
                    .putBoolean("readingLangSet", true).apply();
        }
    }

    /** Applies the chosen interface language to a context. */
    public static Context wrap(Context base) {
        String lang = base.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("lang", "en");
        Locale locale;
        if ("ml".equals(lang)) locale = new Locale("ml", "IN");
        else locale = Locale.ENGLISH;
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        return base.createConfigurationContext(cfg);
    }

    // ---------- settings ----------

    public boolean vibrateEach() { return sp.getBoolean("vibrateEach", true); }
    public void setVibrateEach(boolean b) { sp.edit().putBoolean("vibrateEach", b).apply(); }

    /** 0..100, 50 is normal speed. */
    public int speechRate() { return sp.getInt("speechRate", 50); }
    public void setSpeechRate(int v) { sp.edit().putInt("speechRate", clamp(v)).apply(); }

    /** 0..100, 0 is silent. */
    public int speechVolume() { return sp.getInt("speechVolume", 50); }
    public void setSpeechVolume(int v) { sp.edit().putInt("speechVolume", clamp(v)).apply(); }

    private static int clamp(int v) { return v < 0 ? 0 : Math.min(v, 100); }

    /**
     * Reading mode: the reading pages can be read aloud and turned by their buttons. Off to begin
     * with; turning it on is remembered.
     */
    public boolean readingMode() { return sp.getBoolean("readingMode", false); }
    public void setReadingMode(boolean b) {
        sp.edit().putBoolean("readingMode", b).putBoolean("readingModeChosen", true).apply();
    }

    public boolean speakCount() { return sp.getBoolean("speakCount", false); }
    public void setSpeakCount(boolean b) { sp.edit().putBoolean("speakCount", b).apply(); }

    public boolean soundOn() { return sp.getBoolean("soundOn", true); }
    public void setSoundOn(boolean b) { sp.edit().putBoolean("soundOn", b).apply(); }

    public String engine() { return sp.getString("engine", null); }
    public void setEngine(String e) {
        if (e == null) sp.edit().remove("engine").apply();
        else sp.edit().putString("engine", e).apply();
    }

    /**
     * Older builds could end up with a display label stored where an engine's internal
     * name belongs. Resolve it once: label -> that engine's internal name, unknown -> the
     * phone default. Returns 0 when nothing changed, 1 when resolved, 2 when cleared.
     */
    /**
     * Asks the phone which engines it has, once, and answers when the engine has replied: 0 for
     * nothing to do, 1 for a stored name that was fixed, 2 for an engine that is gone. It answers
     * from the callback, because that is the only place the real outcome is known.
     */
    public void migrateEngineOnce(Context c, java.util.function.IntConsumer answer) {
        if (sp.getBoolean("engineMigrated1", false)) { answer.accept(0); return; }
        final String stored = engine();
        sp.edit().putBoolean("engineMigrated1", true).apply();
        if (stored == null) { answer.accept(0); return; }
        final int[] outcome = {0};
        try {
            final android.speech.tts.TextToSpeech[] holder = new android.speech.tts.TextToSpeech[1];
            holder[0] = new android.speech.tts.TextToSpeech(c, status -> {
                try {
                    if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                        java.util.List<android.speech.tts.TextToSpeech.EngineInfo> all =
                                holder[0].getEngines();
                        String internal = null;
                        if (all != null) {
                            for (android.speech.tts.TextToSpeech.EngineInfo e : all) {
                                if (e.name != null && e.label != null && !e.label.isEmpty()) {
                                    ENGINE_NAMES.put(e.name, e.label);
                                }
                                if (e.name != null && e.name.equals(stored)) {
                                    internal = e.name;
                                    break;
                                }
                                if (e.label != null && e.label.equals(stored)) internal = e.name;
                            }
                        }
                        if (internal != null) {
                            if (!internal.equals(stored)) {
                                setEngine(internal);
                                outcome[0] = 1;
                            }
                        } else {
                            setEngine(null);
                            outcome[0] = 2;
                        }
                    }
                } catch (Throwable ignored) { }
                try {
                    holder[0].shutdown();
                } catch (Throwable ignored) { }
                answer.accept(outcome[0]);
            });
        } catch (Throwable ignored) {
            answer.accept(0);
        }
    }

    public String voiceName() { return sp.getString("voiceName", null); }
    public void setVoiceName(String n) {
        if (n == null) sp.edit().remove("voiceName").apply();
        else sp.edit().putString("voiceName", n).apply();
    }

    public boolean keepScreenOn() { return sp.getBoolean("keepScreenOn", false); }
    public void setKeepScreenOn(boolean b) { sp.edit().putBoolean("keepScreenOn", b).apply(); }

    public String lang() { return sp.getString("lang", "en"); }

    /** The language the entry itself is read in: "sa", "ml" or "en". */
    public String readingLang() { return sp.getString("readingLang", "ml"); }

    public void setReadingLang(String l) {
        sp.edit().putString("readingLang", l).putBoolean("readingLangChosen", true).apply();
    }

    /**
     * The language the count is spoken in. Separate from the app's own language; it is
     * seeded once from the app language and never follows it afterwards.
     */
    public String speechLang() {
        if (!sp.contains("speechLang")) {
            // the Sanskrit choice is an interface and text choice; the phone speaks English
            String seed = "ml".equals(lang()) ? "ml" : "en";
            sp.edit().putString("speechLang", seed).apply();
            return seed;
        }
        return sp.getString("speechLang", "en");
    }

    public void setSpeechLang(String l) { sp.edit().putString("speechLang", l).apply(); }
    public void setLang(String l) { sp.edit().putString("lang", l).apply(); }

    /** "western" or "malayalam". */
    public String numerals() {
        return sp.getString("numerals", "western");
    }
    public void setNumerals(String n) { sp.edit().putString("numerals", n).apply(); }

    /**
     * Holds the screen awake where the owner asked for it. Settings and every screen built on it
     * apply this already; the plain screens that are read from need the same flag.
     */
    public static void keepScreenOn(android.app.Activity activity) {
        try {
            if (new Prefs(activity).keepScreenOn()) {
                activity.getWindow().addFlags(
                        android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        } catch (Throwable ignored) {
            // a screen that cannot set the flag still opens
        }
    }

    /**
     * The one animation switch: the artwork and everything that moves. On for a first install.
     * It replaced two switches, Graphics and Animations off; an install that had either of them
     * off arrives here switched off (see the merge in the constructor).
     */
    public boolean animations() { return sp.getBoolean("animations", true); }

    public void setAnimations(boolean on) { sp.edit().putBoolean("animations", on).apply(); }

    /**
     * The phone's own Remove animations setting, which the app honours beside its own switches.
     * Read fresh each time, because it can be changed in the phone's settings at any moment.
     */
    public static boolean systemAnimationsOff(Context c) {
        try {
            float scale = android.provider.Settings.Global.getFloat(c.getContentResolver(),
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            return scale == 0f;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** The mala ring of beads around the count button. On by default. */
    public boolean malaRing() { return sp.getBoolean("malaRing", true); }
    public void setMalaRing(boolean b) { sp.edit().putBoolean("malaRing", b).apply(); }

    public boolean welcomeShown() { return sp.getBoolean("welcomeShown", false); }
    public void setWelcomeShown(boolean b) { sp.edit().putBoolean("welcomeShown", b).apply(); }

    // ---------- current session ----------

    public int count() { return sp.getInt("count", 0); }
    public void setCount(int c) { sp.edit().putInt("count", c).apply(); }

    public String activeId() { return sp.getString("activeId", null); }
    public String activeName() { return sp.getString("activeName", null); }

    public void setActive(String id, String name) {
        sp.edit().putString("activeId", id).putString("activeName", name).apply();
    }

    public void clearActive() { sp.edit().remove("activeId").remove("activeName").apply(); }

    // ---------- library ----------

    public JSONArray library() {
        try {
            return new JSONArray(sp.getString("library", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public void saveLibrary(JSONArray a) { sp.edit().putString("library", a.toString()).apply(); }

    /** How many records a backup file holds, or -1 when it cannot be read. */
    public int countRecords(String json) {
        if (json == null) return -1;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray records = root.optJSONArray("library");
            if (records == null) records = new JSONArray(json);
            return records.length();
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Reads a backup file back into the library. Returns the number of records, or -1 on error. */
    public int importLibrary(String json) {
        try {
            JSONObject root = new JSONObject(json);
            JSONArray records = root.optJSONArray("library");
            if (records == null) records = new JSONArray(json);
            JSONArray clean = new JSONArray();
            for (int i = 0; i < records.length(); i++) {
                JSONObject o = records.optJSONObject(i);
                if (o == null) continue;
                // every field the file carries comes through, so the mantra a record was saved
                // with (and any field a later build adds) survives a restore
                JSONObject copy = new JSONObject();
                java.util.Iterator<String> keys = o.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    Object value = o.opt(key);
                    if (value != null && value != JSONObject.NULL) copy.put(key, value);
                }
                copy.put("id", o.optString("id", String.valueOf(System.currentTimeMillis() + i)));
                copy.put("name", o.optString("name", ""));
                copy.put("count", o.optInt("count", 0));
                copy.put("date", o.optString("date", ""));
                clean.put(copy);
            }
            saveLibrary(clean);
            return clean.length();
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Adds a record, or updates the record with this id if it already exists. */
    public void saveRecord(String id, String name, int count) {
        saveRecord(id, name, count, null);
    }

    /** Saves a record together with the mantra that was being counted. */
    public void saveRecord(String id, String name, int count, String mantra) {
        String recordId = id != null ? id : String.valueOf(System.currentTimeMillis());
        JSONArray a = library();
        boolean found = false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && recordId.equals(o.optString("id"))) {
                try {
                    o.put("name", name);
                    o.put("count", count);
                    o.put("date", todayKey());
                    if (mantra != null) o.put("mantra", mantra);
                } catch (Exception ignored) { }
                found = true;
                break;
            }
        }
        if (!found) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", recordId);
                o.put("name", name);
                o.put("count", count);
                o.put("date", todayKey());
                if (mantra != null) o.put("mantra", mantra);
                a.put(o);
            } catch (Exception ignored) { }
        }
        saveLibrary(a);
    }

    public void deleteRecord(String id) {
        JSONArray a = library();
        JSONArray out = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !id.equals(o.optString("id"))) out.put(o);
        }
        saveLibrary(out);
    }

    /**
     * Earlier builds named saved records "Dhikr 1", "Dhikr 2" and so on. Those generated
     * names lose the trailing number once; anything the user typed himself is left alone.
     */
    public int migrateNamesOnce(Context c) {
        if (sp.getBoolean("namesMigrated1", false)) return 0;
        String[] words = {"Dhikr", "Tasbeeh", "ദിക്ർ", "തസ്ബീഹ്", "ذكر", "تسبيح"};
        int changed = 0;
        JSONArray a = library();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            String name = o.optString("name");
            String cleaned = stripGeneratedNumber(name, words);
            if (cleaned != null && !cleaned.equals(name)) {
                try {
                    o.put("name", cleaned);
                    changed++;
                } catch (Exception ignored) { }
            }
        }
        if (changed > 0) saveLibrary(a);

        String active = activeName();
        String cleanedActive = stripGeneratedNumber(active, words);
        if (cleanedActive != null && !cleanedActive.equals(active)) {
            setActive(activeId(), cleanedActive);
        }
        sp.edit().putBoolean("namesMigrated1", true).apply();
        return changed;
    }

    /** The bare dhikr word when the name is exactly word + space + digits, otherwise null. */
    private static String stripGeneratedNumber(String name, String[] words) {
        if (name == null) return null;
        String trimmed = name.trim();
        for (String word : words) {
            if (trimmed.length() > word.length()
                    && trimmed.regionMatches(true, 0, word, 0, word.length())) {
                String rest = trimmed.substring(word.length()).trim();
                if (rest.matches("[0-9]+")) {
                    return trimmed.substring(0, word.length());
                }
            }
        }
        return null;
    }

    /** A plain name for a record that was never named. No number in it. */
    public String nextName(Context c) {
        return c.getString(R.string.dhikr_name);
    }

    /** The last name the user saved, so the next save is pre-filled with it. */
    public String lastName() {
        JSONArray a = library();
        for (int i = a.length() - 1; i >= 0; i--) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !o.optString("name").isEmpty()) return o.optString("name");
        }
        return null;
    }

    // ---------- daily totals ----------

    public static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public String exportJson() {
        JSONObject root = new JSONObject();
        try {
            root.put("app", "Japa Deepam");
            root.put("exported", new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date()));
            root.put("library", library());
            // the count in hand at export time: written for the record and read by nothing, because
            // a restore replaces the library and never the count the user is in the middle of
            root.put("currentCount", count());
        } catch (Exception ignored) { }
        try {
            return root.toString(2);
        } catch (Exception e) {
            return root.toString();
        }
    }

    // ---------- backups in the phone's visible Download folder ----------

    /** The folder inside Download that holds the backups. */
    public static final String BACKUP_FOLDER = "Japa Deepam";
    public static final String BACKUP_RELATIVE =
            android.os.Environment.DIRECTORY_DOWNLOADS + "/" + BACKUP_FOLDER;

    /**
     * Writes the library into Download/Japa Deepam and returns the file's name, or null
     * when it could not be written. No file picker and no storage permission: the file goes
     * into the Download collection, which every phone shows in its Files app.
     */
    public String writeBackup(Context c) {
        String stamp = new SimpleDateFormat("yyyy-MM-dd HHmm", Locale.US).format(new Date());
        String name = "Japa Deepam " + stamp + ".json";
        try {
            android.content.ContentResolver resolver = c.getContentResolver();
            android.content.ContentValues values = new android.content.ContentValues();
            values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/json");
            values.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, BACKUP_RELATIVE);
            values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1);
            android.net.Uri uri = resolver.insert(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return null;
            try (java.io.OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) return null;
                out.write(exportJson().getBytes("UTF-8"));
                out.flush();
            }
            android.content.ContentValues ready = new android.content.ContentValues();
            ready.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0);
            resolver.update(uri, ready, null, null);
            return name;
        } catch (Throwable t) {
            return null;
        }
    }

    /** The backups in that folder, newest first, as {file name, content uri}. */
    public java.util.List<String[]> listBackups(Context c) {
        java.util.List<String[]> found = new java.util.ArrayList<>();
        try {
            android.content.ContentResolver resolver = c.getContentResolver();
            String selection = android.provider.MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?";
            String[] args = {BACKUP_RELATIVE + "%"};
            try (android.database.Cursor cur = resolver.query(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    new String[]{android.provider.MediaStore.MediaColumns._ID,
                            android.provider.MediaStore.MediaColumns.DISPLAY_NAME},
                    selection, args,
                    android.provider.MediaStore.MediaColumns.DATE_MODIFIED + " DESC")) {
                if (cur == null) return found;
                while (cur.moveToNext()) {
                    long id = cur.getLong(0);
                    String name = cur.getString(1);
                    if (name == null || !name.toLowerCase(Locale.US).endsWith(".json")) continue;
                    android.net.Uri uri = android.content.ContentUris.withAppendedId(
                            android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, id);
                    found.add(new String[]{name, uri.toString()});
                }
            }
        } catch (Throwable ignored) { }
        return found;
    }

    /** Reads one backup back, or null when it cannot be read. */
    public String readBackup(Context c, String uriString) {
        try {
            android.net.Uri uri = android.net.Uri.parse(uriString);
            try (java.io.InputStream in = c.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                return out.toString("UTF-8");
            }
        } catch (Throwable t) {
            return null;
        }
    }

    // ---------- japa: target and mantras ----------

    /** The mala target: 108 by default, and any multiple of 108 up to 1008. */
    public int target() {
        int t = sp.getInt("target", 108);
        if (t < 108) t = 108;
        if (t > 1008) t = 1008;
        return (t / 108) * 108;
    }

    public void setTarget(int t) { sp.edit().putInt("target", t).apply(); }

    /** The chosen mantra's id, or null when none is chosen. */
    public String mantraId() { return sp.getString("mantraId", null); }

    public void setMantraId(String id) {
        if (id == null) sp.edit().remove("mantraId").apply();
        else sp.edit().putString("mantraId", id).apply();
    }

    /**
     * Chooses a counted entry and remembers its name too, so a counted entry that lives in
     * another data file still shows and is spoken above the count.
     */
    public void setMantraId(String id, String label) {
        if (id == null) sp.edit().remove("mantraId").remove("mantraLabel").apply();
        else sp.edit().putString("mantraId", id).putString("mantraLabel", label).apply();
    }

    /** The name kept with the chosen entry, or null. */
    public String mantraLabel() { return sp.getString("mantraLabel", null); }

    /** Mantras the user added, as a JSON array of {id, text}. */
    public JSONArray customMantras() {
        try {
            String raw = sp.getString("customMantras", "[]");
            return new JSONArray(raw == null ? "[]" : raw);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public void saveCustomMantras(JSONArray list) {
        sp.edit().putString("customMantras", list.toString()).apply();
    }

    /** Adds one mantra the user typed and returns its id. */

    public void renameCustomMantra(String id, String text) {
        JSONArray list = customMantras();
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                try {
                    o.put("text", text);
                } catch (Exception ignored) { }
            }
        }
        saveCustomMantras(list);
    }

    public void deleteCustomMantra(String id) {
        JSONArray list = customMantras();
        JSONArray kept = new JSONArray();
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.optJSONObject(i);
            if (o != null && !id.equals(o.optString("id"))) kept.put(o);
        }
        saveCustomMantras(kept);
        if (id != null && id.equals(mantraId())) setMantraId(null);
    }

    /** Whether japa has started in this session, so the mantra is spoken once at the start. */
    public boolean japaStarted() { return sp.getBoolean("japaStarted", false); }
    public void setJapaStarted(boolean b) { sp.edit().putBoolean("japaStarted", b).apply(); }
}
