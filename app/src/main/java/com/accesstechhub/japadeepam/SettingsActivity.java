package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** One option per row; every change applies at once. */
public class SettingsActivity extends Activity {


    Prefs prefs;
    private String builtLang;
    Palette palette;
    MaxWidthLinear column;
    ScrollView scroller;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = new Prefs(this);
        palette = Palette.of(this);
        if (prefs.keepScreenOn()) {
            // reading screens are built on this frame too, so the setting holds there as well
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        getWindow().setStatusBarColor(palette.bg);
        getWindow().setNavigationBarColor(palette.bg);

        // the app's name and the Back are fixed at the top; only what a screen holds scrolls
        LinearLayout frame = new LinearLayout(this);
        frame.setOrientation(LinearLayout.VERTICAL);
        frame.setBackgroundColor(palette.bg);
        frame.setFitsSystemWindows(true);
        frame.addView(Ui.header(this, palette, getString(R.string.back_short), v -> finish()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroller = scroll;
        scroll.setBackgroundColor(palette.bg);
        scroll.setFitsSystemWindows(false);
        column = new MaxWidthLinear(this);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        frame.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        View bar = bottomBar();
        if (bar != null) {
            // the bar sits at the foot of the screen, above the system navigation bar
            frame.addView(bar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        setContentView(frame);
        render();
    }

    /** The page a reader has just built, so a turn can be said out loud. */
    private TextView pageTitle, pageCounter;

    /** Called by a reader as it builds a page: the title it shows and its page number. */
    void pageForAnnounce(TextView title, TextView counter) {
        pageTitle = title;
        pageCounter = counter;
    }

    /**
     * After a page turn: says where the reader now is. A turn used to move focus to the scrolling
     * column, which is not focusable, so a screen reader heard nothing at all and had to swipe back
     * up the page to find out where it had landed.
     */
    void announcePage() {
        StringBuilder said = new StringBuilder();
        if (pageCounter != null && pageCounter.getText().length() > 0) {
            said.append(pageCounter.getText());
        }
        if (pageTitle != null && pageTitle.getText().length() > 0) {
            if (said.length() > 0) said.append(", ");
            said.append(pageTitle.getText());
        }
        if (said.length() == 0) return;
        announceLine(said.toString());
    }

    /** A bar pinned under the scrolling content, or null for a screen with no such bar. */
    View bottomBar() {
        return null;
    }

    void render() {
        column.removeAllViews();
        builtLang = prefs.lang();

        TextView title = new TextView(this);
        title.setText(R.string.settings_title);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, 0, 0, Ui.dp(this, 12));
        column.addView(title);

        // one switch for the artwork and the movement, at the top of the list
        toggle(getString(R.string.animations_switch), prefs.animations(), on -> {
            prefs.setAnimations(on);
            applyAnimations();
        });
        settingNote(getString(R.string.animations_desc));

        toggle(getString(R.string.vibrate_each), prefs.vibrateEach(), on -> prefs.setVibrateEach(on));

        toggle(getString(R.string.sound_each), prefs.soundOn(), on -> prefs.setSoundOn(on));

        toggle(getString(R.string.speak_count), prefs.speakCount(), on -> prefs.setSpeakCount(on));

        toggle(getString(R.string.reading_mode), prefs.textToSpeech(),
                on -> prefs.setTextToSpeech(on));
        settingNote(getString(R.string.reading_mode_desc));

        row(getString(R.string.speech_section), null, v ->
                startActivity(new Intent(this, SpeechActivity.class)));

        row(getString(R.string.mala_target), targetLabel(), v -> {
            String[] items = new String[9];
            for (int i = 1; i <= 9; i++) {
                items[i - 1] = i == 1 ? getString(R.string.mala_target_one)
                        : getString(R.string.mala_target_many, i * 108, i);
            }
            choose(R.string.mala_target, items, Math.max(0, prefs.target() / 108 - 1), which -> {
                prefs.setTarget((which + 1) * 108);
                render();
            });
        });

        row(getString(R.string.app_language), getString(languageLabel()), v -> {
            // each option is written in its own script, so it reads the same in any interface
            String[] items = {getString(R.string.lang_malayalam), getString(R.string.lang_english)};
            choose(R.string.app_language, items, languageIndex(), which -> {
                prefs.setLang(which == 0 ? "ml" : "en");
                recreate();
            });
        });

        row(getString(R.string.reading_language), getString(readingLabel()), v -> {
            // the entry itself: the text line, the meaning and the name on each row
            String[] items = {getString(R.string.lang_sanskrit), getString(R.string.lang_malayalam),
                    getString(R.string.lang_english)};
            choose(R.string.reading_language, items, readingIndex(), which -> {
                prefs.setReadingLang(which == 0 ? "sa" : which == 1 ? "ml" : "en");
                recreate();
            });
        });

        row(getString(R.string.numerals), getString(numeralsLabel()), v -> {
            String[] items = {getString(R.string.numerals_arabic),
                    getString(R.string.numerals_malayalam)};
            choose(R.string.numerals, items, numeralsIndex(), which -> {
                prefs.setNumerals(which == 0 ? "western" : "malayalam");
                render();
            });
        });

        toggle(getString(R.string.keep_screen_on), prefs.keepScreenOn(), on -> prefs.setKeepScreenOn(on));
        toggle(getString(R.string.mala_ring), prefs.malaRing(), on -> prefs.setMalaRing(on));
        settingNote(getString(R.string.mala_ring_desc));

        row(getString(R.string.backup_folder), null, v ->
                startActivity(new Intent(this, BackupActivity.class)));

        Button close = Ui.button(this, palette, getString(R.string.back_short), 0, false);
        close.setOnClickListener(v -> finish());
        Clicks.sound(close);
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        closeParams.topMargin = Ui.dp(this, 10);
        column.addView(close, closeParams);

        applyAnimations();
    }

    void applyAnimations() {
        if (!prefs.animations() || Prefs.systemAnimationsOff(this)) {
            getWindow().setWindowAnimations(0);
        }
    }

    /** A muted line under a setting, so its meaning is read by a screen reader too. */
    void settingNote(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.muted);
        t.setTextSize(Ui.textSp(t.getContext(), 1.0714f));
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 2));
        column.addView(t, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    Button row(String label, String value, android.view.View.OnClickListener click) {
        Button b = Ui.button(this, palette,
                value == null || value.isEmpty() ? label : label + ": " + value, 0, false);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        b.setOnClickListener(click);
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);
        b.setMinHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
        column.addView(b, params);
        return b;
    }

    /** A 0..100 slider whose spoken name carries its value, and which speaks the new value at once. */
    void slider(final String label, int initial, final SliderValue apply) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.buttonBackground(this, palette));
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));

        final TextView caption = new TextView(this);
        caption.setText(label + ": " + getString(R.string.percent, initial));
        caption.setTextColor(palette.text);
        caption.setTextSize(Ui.textSp(caption.getContext(), 1.1429f));
        box.addView(caption);

        final int start = Math.max(1, Math.min(100, initial));
        SeekBar bar = new SeekBar(this);
        bar.setMax(99);
        bar.setProgress(start - 1);
        bar.setKeyProgressIncrement(1);
        bar.setContentDescription(label + ", " + getString(R.string.percent, start));
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            bar.setStateDescription(getString(R.string.percent, start));
        }
        bar.setMinHeight(Ui.dp(this, 48));
        box.addView(bar);

        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                String shown = apply.on(value + 1);
                caption.setText(label + ": " + shown);
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    seekBar.setStateDescription(shown);
                }
                seekBar.setContentDescription(label + ", " + shown);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                // heard straight away, at the new setting
                speakNow(label + " " + getString(R.string.percent, seekBar.getProgress() + 1));
            }
        });

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);
        column.addView(box, params);
    }

    interface SliderValue {
        String on(int value);
    }

    void speakNow(String text) {
        try {
            Tts voice = new Tts(this, prefs);
            voice.speak(text);
            column.postDelayed(voice::shutdown, 8000);
        } catch (Throwable ignored) {
            // a speech failure must never take the screen down
        }
    }

    void toggle(String label, boolean checked, OnToggle onToggle) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(Ui.textSp(s.getContext(), 1.2143f));
        s.setTextColor(palette.text);
        s.setChecked(checked);
        s.setMinHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
        s.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        s.setBackground(Ui.buttonBackground(this, palette));
        s.setOnCheckedChangeListener((buttonView, isChecked) -> onToggle.on(isChecked));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);
        column.addView(s, params);
    }

    interface OnToggle {
        void on(boolean checked);
    }

    interface OnChoice {
        void on(int which);
    }

    void choose(int titleRes, String[] items, int checked, OnChoice onChoice) {
        new AlertDialog.Builder(this)
                .setTitle(titleRes)
                .setSingleChoiceItems(items, checked, (d, which) -> {
                    d.dismiss();
                    onChoice.on(which);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    int languageIndex() {
        return "ml".equals(prefs.lang()) ? 0 : 1;
    }

    int languageLabel() {
        return languageIndex() == 0 ? R.string.lang_malayalam : R.string.lang_english;
    }

    int readingIndex() {
        String lang = prefs.readingLang();
        if ("ml".equals(lang)) return 1;
        if ("en".equals(lang)) return 2;
        return 0;
    }

    int readingLabel() {
        int i = readingIndex();
        return i == 1 ? R.string.lang_malayalam
                : i == 2 ? R.string.lang_english : R.string.lang_sanskrit;
    }

    /** "108, one mala" or "324, 3 malas", for the target row. */
    String targetLabel() {
        int t = prefs.target();
        int malas = t / 108;
        return malas <= 1 ? getString(R.string.mala_target_one)
                : getString(R.string.mala_target_many, t, malas);
    }

    int numeralsIndex() {
        String mode = prefs.numerals();
        if ("malayalam".equals(mode)) return 1;
        return 0;
    }

    int numeralsLabel() {
        int index = numeralsIndex();
        return index == 1 ? R.string.numerals_malayalam : R.string.numerals_arabic;
    }

    /** The engine in use, by its own name, resolving the phone default when none is chosen. */
    String engineLabel() {
        String chosen = prefs.engine();
        if (chosen == null) {
            String def = defaultEngine();
            String name = def == null ? null : engineDisplayName(def);
            return name == null ? getString(R.string.phone_default)
                    : getString(R.string.phone_default_named, name);
        }
        return engineDisplayName(chosen);
    }

    /** The phone's own default engine, read from its settings. */
    String defaultEngine() {
        try {
            return android.provider.Settings.Secure.getString(
                    getContentResolver(), "tts_default_synth");
        } catch (Exception e) {
            return null;
        }
    }


    private String engineDisplayName(String packageName) {
        String known = Prefs.ENGINE_NAMES.get(packageName);
        return known != null && !known.isEmpty() ? known : packageName;
    }

    String voiceNameLabel() {
        String voice = prefs.voiceName();
        if (voice == null) return getString(R.string.phone_default);
        int cut = voice.lastIndexOf('#');
        return cut > 0 ? voice.substring(0, cut) : voice;
    }

    Button engineRowButton;
    Button voiceRowButton;

    /** A tap in the engine list: store the name, redraw the row. Nothing else happens here. */
    void selectEngine(final String name, final String label) {
        try {
            prefs.setEngine(name);
            prefs.setVoiceName(null);            // voices belong to an engine
        } catch (Throwable ignored) { }
        try {
            if (engineRowButton != null) {
                engineRowButton.setText(getString(R.string.speech_engine) + ": " + label);
            }
            if (voiceRowButton != null) {
                voiceRowButton.setText(getString(R.string.voice_choice) + ": "
                        + getString(R.string.phone_default));
            }
        } catch (Throwable ignored) { }

        // one automatic check of the new choice, so a broken engine is discovered now
        try {
            column.postDelayed(() -> {
                try {
                    Tts check = new Tts(this, prefs);
                    column.postDelayed(check::shutdown, 6000);
                } catch (Throwable ignored) { }
                checkEngineVoice(name, label);
            }, 400);
        } catch (Throwable ignored) { }
    }

    /** A tap in the voice list: store the name, redraw the row. Nothing else happens here. */
    void selectVoice(String name, String label) {
        try {
            prefs.setVoiceName(name);
        } catch (Throwable ignored) { }
        try {
            if (voiceRowButton != null) {
                voiceRowButton.setText(getString(R.string.voice_choice) + ": " + label);
            }
        } catch (Throwable ignored) { }
    }

    /** One installed engine, with what it can do for the language being scanned. */
    static class EngRow {
        final String name;
        final String label;
        final boolean hasVoice;
        final boolean answered;

        EngRow(String name, String label, boolean hasVoice, boolean answered) {
            this.name = name;
            this.label = label;
            this.hasVoice = hasVoice;
            this.answered = answered;
        }
    }

    interface EngineScan {
        void on(List<EngRow> rows);
    }

    void showEngineDialog() {
        buildEngineList(true);
    }

    /** Opens the engine list: filtered to the spoken language, or every engine. */
    void buildEngineList(final boolean filtered) {
        final Locale wanted = speechLocale();
        scanEngines(wanted, rows -> showEngineRows(rows, filtered, wanted));
    }

    /** Every installed engine, one at a time, with a short wait and an immediate shutdown. */
    void scanEngines(final Locale wanted, final EngineScan done) {
        try {
            final TextToSpeech[] holder = new TextToSpeech[1];
            holder[0] = new TextToSpeech(this, status -> runOnUiThread(() -> {
                List<TextToSpeech.EngineInfo> all = new ArrayList<>();
                try {
                    List<TextToSpeech.EngineInfo> found = holder[0].getEngines();
                    if (found != null) all.addAll(found);
                } catch (Throwable ignored) { }
                try {
                    holder[0].shutdown();
                } catch (Throwable ignored) { }
                probeEngine(wanted, all, 0, new ArrayList<>(), done);
            }));
        } catch (Throwable t) {
            done.on(new ArrayList<>());
        }
    }

    private void probeEngine(final Locale wanted, final List<TextToSpeech.EngineInfo> all,
                             final int index, final List<EngRow> rows, final EngineScan done) {
        if (index >= all.size()) {
            done.on(rows);
            return;
        }
        final TextToSpeech.EngineInfo info = all.get(index);
        final String label = info.label != null && !info.label.isEmpty() ? info.label : info.name;
        Prefs.ENGINE_NAMES.put(info.name, label);
        final boolean[] moved = {false};
        final Runnable next = () -> {
            if (moved[0]) return;
            moved[0] = true;
            probeEngine(wanted, all, index + 1, rows, done);
        };
        try {
            final TextToSpeech[] probe = new TextToSpeech[1];
            probe[0] = new TextToSpeech(this, status -> runOnUiThread(() -> {
                boolean has = false;
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        probe[0].setLanguage(wanted);
                    } catch (Throwable ignored) { }
                    has = anyVoiceIn(probe[0], wanted);
                }
                try {
                    probe[0].shutdown();
                } catch (Throwable ignored) { }
                rows.add(new EngRow(info.name, label, has, status == TextToSpeech.SUCCESS));
                next.run();
            }), info.name);
            new android.os.Handler(getMainLooper()).postDelayed(() -> {
                if (moved[0]) return;
                moved[0] = true;
                rows.add(new EngRow(info.name, label, false, false));
                probeEngine(wanted, all, index + 1, rows, done);
            }, 2000);
        } catch (Throwable t) {
            next.run();
        }
    }

    /** At least one voice of this engine speaks the language. */
    private boolean anyVoiceIn(TextToSpeech engine, Locale wanted) {
        try {
            Set<Voice> voices = engine.getVoices();
            if (voices != null) {
                for (Voice v : voices) {
                    if (sameLanguage(v.getLocale(), wanted)) return true;
                }
            }
        } catch (Throwable ignored) { }
        return false;
    }

    private void showEngineRows(List<EngRow> rows, final boolean filtered, Locale wanted) {
        String language = getString(speechLanguageLabel());
        final List<String> names = new ArrayList<>();
        final List<String> plain = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (EngRow r : rows) {
            if (filtered && r.answered && !r.hasVoice) continue;
            names.add(r.name);
            plain.add(r.label);
            labels.add(filtered
                    ? (r.answered ? r.label : r.label + " - " + getString(R.string.engine_no_answer))
                    : r.label + " - " + (r.hasVoice
                            ? getString(R.string.speaks_language, language)
                            : r.answered
                                    ? getString(R.string.cannot_speak_language, language)
                                    : getString(R.string.engine_no_answer)));
        }

        if (names.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.speech_engine)
                    .setMessage(getString(R.string.no_engine_has_voice, language))
                    .setPositiveButton(R.string.show_all_engines, (d, w) -> buildEngineList(false))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return;
        }

        String inUse = prefs.engine();
        if (inUse == null) inUse = defaultEngine();
        int checked = names.indexOf(inUse);
        if (checked < 0) checked = 0;

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(R.string.speech_engine)
                .setSingleChoiceItems(labels.toArray(new String[0]), checked, (d, which) -> {
                    d.dismiss();
                    selectEngine(names.get(which), plain.get(which));
                })
                .setNegativeButton(R.string.cancel, null);
        if (filtered) {
            builder.setNeutralButton(R.string.show_all_engines, (d, w) -> buildEngineList(false));
        }
        builder.show();
    }

    /** Says plainly when the newly chosen engine has no voice for the spoken language. */
    void checkEngineVoice(final String engineName, final String label) {
        final Locale wanted = speechLocale();
        try {
            final TextToSpeech[] probe = new TextToSpeech[1];
            probe[0] = new TextToSpeech(this, status -> runOnUiThread(() -> {
                boolean has = false;
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        probe[0].setLanguage(wanted);
                    } catch (Throwable ignored) { }
                    has = anyVoiceIn(probe[0], wanted);
                }
                try {
                    probe[0].shutdown();
                } catch (Throwable ignored) { }
                if (!has) {
                    speakNow(getString(R.string.engine_will_fallback, label,
                            getString(speechLanguageLabel())));
                }
            }), engineName);
        } catch (Throwable ignored) { }
    }

    /** "en", "en-GB", "eng-USA" all reduce to the same language code. */
    static String iso3(String code) {
        if (code == null) return "";
        String c = code.trim().toLowerCase(Locale.ROOT);
        if (c.isEmpty()) return "";
        try {
            if (c.length() == 2) return new Locale(c).getISO3Language().toLowerCase(Locale.ROOT);
            if (c.length() == 3) {
                for (String candidate : Locale.getISOLanguages()) {
                    if (candidate.length() == 2
                            && new Locale(candidate).getISO3Language().equalsIgnoreCase(c)) {
                        return c;
                    }
                }
            }
        } catch (Exception ignored) { }
        return c;
    }

    /** Two locales speak the same language, whatever country or variant they carry. */
    static boolean sameLanguage(Locale a, Locale b) {
        if (a == null || b == null) return false;
        String la = iso3(a.getLanguage());
        String lb = iso3(b.getLanguage());
        return !la.isEmpty() && la.equals(lb);
    }

    Locale speechLocale() {
        String lang = prefs.speechLang();
        return "ml".equals(lang) ? new Locale("ml", "IN")
                : Locale.ENGLISH;
    }

    /** Which of the three languages the speech is set to, as a string resource. */
    int speechLanguageLabel() {
        return "ml".equals(prefs.speechLang()) ? R.string.malayalam : R.string.english;
    }

    int speechLanguageIndex() {
        return "ml".equals(prefs.speechLang()) ? 1 : 0;
    }

    Locale appLocale() {
        String lang = prefs.lang();
        return "ml".equals(lang) ? new Locale("ml", "IN")
                : Locale.ENGLISH;
    }

    /** Reads the voice list from the engine already in use: language first, then voices. */
    void showVoiceDialog(final TextToSpeech engine) {
        if (engine == null) return;
        final Locale wanted = speechLocale();
        try {
            engine.setLanguage(wanted);
        } catch (Throwable ignored) { }
        collectVoices(engine, wanted, 0, false);
    }

    private void collectVoices(final TextToSpeech engine, final Locale wanted,
                               final int attempt, final boolean usingPhoneLanguage) {
        List<String> names = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int total = fillVoices(engine, wanted, names, labels);
        if (!names.isEmpty()) {
            showVoiceChoices(names, labels, total);
            return;
        }
        // only the chosen language is ever shown: keep asking for it, then say what is missing
        if (attempt < 7) {
            new android.os.Handler(getMainLooper()).postDelayed(
                    () -> collectVoices(engine, wanted, attempt + 1, false), 400);
            return;
        }
        showNoVoiceForLanguage(engine, wanted);
    }

    private int fillVoices(TextToSpeech engine, Locale wanted,
                           List<String> names, List<String> labels) {
        int total = 0;
        try {
            Set<Voice> voices = engine.getVoices();
            if (voices != null) {
                total = voices.size();
                List<Voice> mine = new ArrayList<>();
                for (Voice v : voices) {
                    if (sameLanguage(v.getLocale(), wanted)) mine.add(v);
                }
                mine.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                for (Voice v : mine) {
                    names.add(v.getName());
                    labels.add(v.getName());
                }
            }
        } catch (Throwable ignored) { }
        return total;
    }

    private void showNoVoiceForLanguage(TextToSpeech engine, Locale wanted) {
        int total = 0;
        Set<String> languages = new java.util.TreeSet<>();
        try {
            Set<Voice> voices = engine.getVoices();
            if (voices != null) {
                total = voices.size();
                for (Voice v : voices) {
                    if (v.getLocale() != null) {
                        String shown = v.getLocale().getDisplayLanguage();
                        if (shown != null && !shown.trim().isEmpty()) languages.add(shown);
                    }
                }
            }
        } catch (Throwable ignored) { }

        String message;
        if (total == 0) {
            message = getString(R.string.no_voices_on_engine);
        } else if (languages.isEmpty()) {
            message = getString(R.string.no_voices);
        } else {
            message = getString(R.string.no_voice_for_language_offers,
                    getString(speechLanguageLabel()),
                    android.text.TextUtils.join(", ", languages));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.voice_choice)
                .setMessage(message)
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    /** The voice list itself, once we know what the engine offers. */
    void showVoiceChoices(List<String> voiceNames, List<String> voiceLabels, int engineVoiceCount) {
        {
            if (engineVoiceCount == 0) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.voice_choice)
                        .setMessage(R.string.no_voices_on_engine)
                        .setPositiveButton(R.string.ok, null)
                        .show();
                return;
            }
            if (voiceNames.isEmpty()) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.voice_choice)
                        .setMessage(R.string.no_voices)
                        .setPositiveButton(R.string.ok, null)
                        .show();
                return;
            }
            voiceNames.add(0, null);
            voiceLabels.add(0, getString(R.string.phone_default));

            String current = prefs.voiceName();
            int checked = 0;
            if (current != null) {
                int index = voiceNames.indexOf(current);
                if (index > 0) checked = index;
            }
            new AlertDialog.Builder(this)
                    .setTitle(R.string.voice_choice)
                    .setSingleChoiceItems(voiceLabels.toArray(new String[0]), checked, (d, which) -> {
                        d.dismiss();
                        String picked = voiceNames.get(which);
                        selectVoice(picked, voiceLabels.get(which));
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        }
    }


    /** Says a line out loud on this screen: a page turn, or a status line that changed. */
    void announceLine(String text) {
        try {
            getWindow().getDecorView().announceForAccessibility(text);
        } catch (Throwable ignored) { }
    }
}
