package com.accesstechhub.japadeepam;

import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import java.util.Locale;
import java.util.Set;

/** The Speech folder: everything about how the count sounds, on one screen of its own. */
public class SpeechActivity extends SettingsActivity {

    private TextToSpeech voiceEngine;
    private String voiceEngineName;      // the engine this instance was built for
    private boolean voiceEngineReady;

    /**
     * The engine in use, rebuilt whenever the chosen engine changes, so the voice list can
     * only ever read the engine he has selected. Waits for init before handing it over.
     */
    private void ensureVoiceEngine(final Runnable then) {
        final boolean[] done = {false};
        stepVoiceEngine(then, done, 0);
    }

    private void stepVoiceEngine(final Runnable then, final boolean[] done, final int attempt) {
        if (done[0]) return;
        final String want = prefs.engine();

        // the engine row changed since this instance was built: start again on the new one
        boolean wrongEngine = voiceEngine != null && !same(want, voiceEngineName);
        if (wrongEngine) {
            try {
                voiceEngine.stop();
                voiceEngine.shutdown();
            } catch (Throwable ignored) { }
            voiceEngine = null;
            voiceEngineReady = false;
        }

        if (voiceEngine != null && voiceEngineReady) {
            done[0] = true;
            if (then != null) then.run();
            return;
        }

        if (voiceEngine == null) {
            voiceEngineName = want;
            try {
                voiceEngine = new TextToSpeech(this, status -> {
                    voiceEngineReady = status == TextToSpeech.SUCCESS;
                    if (voiceEngineReady) {
                        if (!done[0]) {
                            done[0] = true;
                            if (then != null) then.run();
                        }
                    } else {
                        column.postDelayed(() -> stepVoiceEngine(then, done, attempt + 1), 300);
                    }
                }, want);
            } catch (Throwable ignored) { }
            column.postDelayed(() -> stepVoiceEngine(then, done, attempt + 1), 400);
            return;
        }

        if (attempt < 10) {
            column.postDelayed(() -> stepVoiceEngine(then, done, attempt + 1), 300);
        } else {
            done[0] = true;
            if (then != null) then.run();
        }
    }

    private static boolean same(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    @Override
    protected void onDestroy() {
        try {
            if (voiceEngine != null) {
                voiceEngine.stop();
                voiceEngine.shutdown();
            }
        } catch (Throwable ignored) { }
        super.onDestroy();
    }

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
        title.setText(R.string.speech_section);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, 0, 0, Ui.dp(this, 12));
        column.addView(title);

        row(getString(R.string.language), getString(speechLanguageLabel()), v -> {
            String[] items = {getString(R.string.english), getString(R.string.malayalam)};
            choose(R.string.language, items, speechLanguageIndex(), which -> {
                // only the spoken language changes; the app's own words stay as they are
                prefs.setSpeechLang(which == 0 ? "en" : "ml");
                render();
            });
        });

        engineRowButton = row(getString(R.string.speech_engine), engineLabel(), v -> showEngineDialog());

        voiceRowButton = row(getString(R.string.voice_choice), voiceNameLabel(),
                v -> ensureVoiceEngine(() -> showVoiceDialog(voiceEngine)));
        refreshVoiceRow(voiceRowButton);

        slider(getString(R.string.speech_speed), prefs.speechRate(), value -> {
            prefs.setSpeechRate(value);
            return getString(R.string.percent, value);
        });
        slider(getString(R.string.speech_volume), prefs.speechVolume(), value -> {
            prefs.setSpeechVolume(value);
            return getString(R.string.percent, value);
        });

        Button test = Ui.button(this, palette, getString(R.string.test_speech), 0, false);
        test.setOnClickListener(v -> speakSample());
        Clicks.sound(test);
        LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        testParams.topMargin = Ui.dp(this, 10);
        column.addView(test, testParams);

        applyAnimations();
    }

    /** Reuses the screen's one engine: says so only if it really has no voices at all. */
    private void refreshVoiceRow(final Button voiceRow) {
        ensureVoiceEngine(() -> {
            try {
                runOnUiThread(() -> {
                    int count = -1;
                    try {
                        Set<Voice> voices = voiceEngine.getVoices();
                        count = voices == null ? 0 : voices.size();
                    } catch (Throwable ignored) { }
                    if (count > 0) return;
                    new android.os.Handler(getMainLooper()).postDelayed(() -> {
                        int again = -1;
                        try {
                            Set<Voice> voices = voiceEngine.getVoices();
                            again = voices == null ? 0 : voices.size();
                        } catch (Throwable ignored) { }
                        if (again == 0) {
                            voiceRow.setText(getString(R.string.voice_choice) + ": "
                                    + getString(R.string.no_voices_on_engine));
                        }
                    }, 1500);
                });
            } catch (Throwable ignored) {
                // reading the voice list must never take the screen down
            }
        });
    }

    /** Hears the current engine, volume and speed at once: the count if there is one, else a sentence. */
    private void speakSample() {
        int count = prefs.count();
        String text = count > 0
                ? getString(R.string.test_sample_count, Numeral.format(count, prefs.numerals()))
                : getString(R.string.test_sample);
        speakNow(getString(R.string.test_with_engine, engineLabel(), text));
    }
}
