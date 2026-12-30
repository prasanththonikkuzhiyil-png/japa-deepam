package com.accesstechhub.japadeepam;

import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Reads one mantra: the name at the top, then the text in every script the data has (the chosen
 * reading language first), then the meaning in the chosen language. There is no count, no bell and
 * no way to add anything to a total here.
 *
 * An entry whose data says it is used both ways also offers Start japa, so he chooses each time
 * whether to read it or to count it. Only that button puts such an entry on the counter.
 *
 * A mantra is one page, so the bar at the foot carries the same three buttons as every reading
 * screen - Previous, Play, Next - with Previous and Next switched off.
 */
public class MantraReadingActivity extends SettingsActivity {

    public static final String EXTRA_ID = "mantra_id";

    private Button prevButton;
    private Button playButton;
    private Button nextButton;
    private Tts voice;
    private MantraStore store;
    private boolean playing;
    private boolean speechProblem;
    private String spoken = "";

    @Override
    void render() {
        column.removeAllViews();
        final String id = getIntent().getStringExtra(EXTRA_ID);
        // parsed once for the screen: a page turn must not re-read the whole file
        if (store == null) store = new MantraStore(this, prefs);
        final MantraStore.Mantra entry = store.byId(id);
        if (entry == null) {
            finish();
            return;
        }
        final String lang = prefs.readingLang();

        TextView title = new TextView(this);
        // the name follows the app language; the text and meaning follow the reading language
        title.setText(readingTitle(entry, prefs.lang()));
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        column.addView(title);

        // name, then the text in the chosen order, then the meaning
        for (String script : Reading.scripts(lang, entry.dev, entry.ml, entry.translit)) {
            column.addView(body(script));
        }
        String meaning = Reading.meaningOf(lang, entry.meaningEn, entry.meaningMl);
        if (!meaning.isEmpty()) column.addView(body(meaning));

        java.util.List<String> scripts = Reading.scripts(lang, entry.dev, entry.ml, entry.translit);
        spoken = Reading.plain(scripts.isEmpty() ? "" : scripts.get(0));
        if (!meaning.isEmpty()) spoken = spoken + (spoken.isEmpty() ? "" : ". ") + Reading.plain(meaning);

        if (entry.both()) {
            Button start = Ui.button(this, palette, getString(R.string.start_japa), 0, false);
            start.setOnClickListener(v -> startJapa(entry));
            Clicks.sound(start);
            LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            startParams.topMargin = Ui.dp(this, 12);
            column.addView(start, startParams);
        }

        if (speechProblem) column.addView(caption(Tts.problemText(this, voice)));

        bar(!spoken.isEmpty());
        applyAnimations();
    }

    /** A one-page entry has one page, so it shows Play alone rather than two dead buttons. */
    private void bar(boolean read) {
        if (prevButton != null) prevButton.setVisibility(View.GONE);
        if (nextButton != null) nextButton.setVisibility(View.GONE);
        if (playButton != null) {
            Ui.enabled(playButton, read);
            playButton.setText(getString(playing ? R.string.stop_label : R.string.play_label));
            playButton.setContentDescription(
                    getString(playing ? R.string.stop_label : R.string.play_label));
        }
    }

    @Override
    View bottomBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(palette.bg);
        // Text to speech off: Previous, Play and Next are not on the screen at all. Swiping turns
        // the page either way.
        if (!prefs.textToSpeech()) bar.setVisibility(View.GONE);
        int pad = Ui.dp(this, 12);
        bar.setPadding(pad, Ui.dp(this, 6), pad, Ui.dp(this, 10));

        prevButton = Ui.barButton(this, palette, getString(R.string.sandhya_previous));
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f);
        left.rightMargin = Ui.dp(this, 6);
        bar.addView(prevButton, left);

        playButton = Ui.barButton(this, palette, getString(R.string.play_label));
        playButton.setOnClickListener(v -> togglePlay());
        Clicks.sound(playButton);
        LinearLayout.LayoutParams middle = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f);
        middle.rightMargin = Ui.dp(this, 6);
        bar.addView(playButton, middle);

        nextButton = Ui.barButton(this, palette, getString(R.string.sandhya_next));
        bar.addView(nextButton, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
        return bar;
    }

    private void togglePlay() {
        if (playing) {
            stopSpeech();
            return;
        }
        if (!spoken.isEmpty()) startSpeech(spoken);
    }

    private Tts voice() {
        if (voice == null) {
            voice = new Tts(this, prefs);
            voice.setDoneCallback(done -> {
                if (isFinishing() || isDestroyed()) return;
                if (!done) speechProblem = true;
                playing = false;
                render();
            });
        }
        return voice;
    }

    private void startSpeech(String text) {
        playing = true;
        speechProblem = false;
        boolean started = voice().speak(text);
        if (!started && voice().unusable()) {
            playing = false;
            speechProblem = true;
        }
        render();
    }

    private void stopSpeech() {
        if (voice != null) voice.stop();
        if (playing) {
            playing = false;
            render();
        }
    }

    @Override
    protected void onDestroy() {
        if (voice != null) {
            voice.shutdown();
            voice = null;
        }
        super.onDestroy();
    }

    /** The entry's name in the chosen reading language. */
    private static String readingTitle(MantraStore.Mantra m, String lang) {
        if ("ml".equals(lang) && !m.titleMl.isEmpty()) return m.titleMl;
        if (!m.titleEn.isEmpty()) return m.titleEn;
        return m.label(lang);
    }

    /** He chose to count this one: it becomes the counting mantra and the counter comes up. */
    private void startJapa(MantraStore.Mantra entry) {
        String label = entry.readingText(prefs.readingLang());
        prefs.setMantraId(entry.id, label);
        prefs.setJapaStarted(false);
        speakNow(getString(R.string.mantra_chosen, label));
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_OPEN_COUNTER, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private TextView body(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.text);
        t.setTextSize(Ui.textSp(t.getContext(), 1.3571f));
        t.setLineSpacing(Ui.dp(this, 4), 1f);
        t.setPadding(0, Ui.dp(this, 10), 0, 0);
        return t;
    }

    private TextView caption(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(palette.muted);
        t.setTextSize(Ui.textSp(t.getContext(), 1.1429f));
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        t.setPadding(0, Ui.dp(this, 4), 0, 0);
        return t;
    }
}
