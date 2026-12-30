package com.accesstechhub.japadeepam;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads one chapter of the Bhagavad Gita a verse at a time, in the shape the Veda pages use: the
 * chapter name at the top, the verse number under it, then the verse in the reading language's
 * script first and the other scripts under it, then the meaning in both languages with the chosen
 * one first. The Gita used to be the one reader that followed the interface language instead.
 *
 * One verse is one page, so a screen reader hears the verse number before the verse. The page is
 * turned by Previous and Next in the bar at the foot, by a horizontal swipe, or by the two page
 * actions a screen reader offers. The bar also carries Play.
 */
public class GitaChapterActivity extends SettingsActivity {

    public static final String EXTRA_CHAPTER = "chapter";

    private int chapterNumber = 1;
    private GitaStore store;
    private boolean loading;
    /** The chapter has been asked for once: an empty file is shown as empty, not reloaded for ever. */
    private boolean loaded;
    private List<GitaStore.Verse> verses = new ArrayList<>();
    private String chapterName = "";
    private int index;
    private Button prevButton;
    private Button playButton;
    private Button nextButton;
    private Tts voice;
    private boolean playing;
    private boolean speechProblem;

    @Override
    protected void onCreate(Bundle saved) {
        // restored before the frame is built, so the first frame is the verse he was on
        // a turn of the phone must not lose the verse
        if (saved != null) index = saved.getInt("index", 0);
        super.onCreate(saved);
        // a swipe right to left turns forward, a swipe left to right turns back
        Paging.swipes(scroller, this, this::nextPage, this::previousPage);
    }

    private void nextPage() {
        if (index < verses.size() - 1) {
            stopSpeech();
            index++;
            render();
            column.post(this::announcePage);
        }
    }

    private void previousPage() {
        if (index > 0) {
            stopSpeech();
            index--;
            render();
            column.post(this::announcePage);
        }
    }

    private void togglePlay() {
        if (playing) {
            stopSpeech();
            return;
        }
        if (index < 0 || index >= verses.size()) return;
        startSpeech(spoken(verses.get(index)));
    }

    /**
     * What is spoken: the verse in the reading language's script, then the meaning the page shows.
     * The page itself always carries all three scripts, so the reading language only decides which
     * one is spoken first.
     */
    private String spoken(GitaStore.Verse verse) {
        String lang = prefs.readingLang();
        List<String> scripts = Reading.scripts(lang, verse.dev, verse.malayalam, verse.latin);
        StringBuilder sb = new StringBuilder(Reading.plain(scripts.isEmpty() ? "" : scripts.get(0)));
        String meaning = meaning(verse);
        if (!meaning.isEmpty()) sb.append(sb.length() > 0 ? ". " : "").append(Reading.plain(meaning));
        return sb.toString();
    }

    /** The meaning in the reading language, the same rule every other reading page follows. */
    private String meaning(GitaStore.Verse verse) {
        return Reading.meaningOf(prefs.readingLang(), verse.meaningEn, verse.meaningMl);
    }

    @Override
    void render() {
        column.removeAllViews();

        if (store == null) store = new GitaStore(this);
        if (chapterNumber <= 0) {
            chapterNumber = getIntent().getIntExtra(EXTRA_CHAPTER, 1);
        }
        if (verses.isEmpty() && !loading && !loaded) {
            loading = true;
            loaded = true;
            final int which = chapterNumber;
            // the chapter file is read off the drawing thread, so the screen is never held up
            new Thread(() -> {
                final List<GitaStore.Verse> loaded = store.chapter(which);
                final String name = nameOf(which);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    verses = loaded;
                    chapterName = name;
                    loading = false;
                    render();
                });
            }, "gita-chapter").start();
        }

        TextView title = new TextView(this);
        title.setText(chapterName);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        column.addView(title);

        if (verses.isEmpty()) {
            TextView wait = new TextView(this);
            wait.setText(loading ? R.string.vedas_loading : R.string.vedas_empty);
            wait.setTextColor(palette.muted);
            wait.setTextSize(Ui.textSp(wait.getContext(), 1.1429f));
            column.addView(wait);
            if (!loading && loaded) {
                // a text that did not open can be asked for again, instead of staying shut for good
                Button again = Ui.button(this, palette, getString(R.string.try_again), 0, false);
                again.setOnClickListener(v -> {
                    verses = new ArrayList<>();
                    loaded = false;
                    render();
                });
                Clicks.sound(again);
                LinearLayout.LayoutParams againParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                againParams.topMargin = Ui.dp(this, 10);
                column.addView(again, againParams);
            }
            bar(false, false, false);
            return;
        }

        if (index < 0) index = 0;
        if (index >= verses.size()) index = verses.size() - 1;
        final GitaStore.Verse verse = verses.get(index);

        // the verse number sits under the name, before the text, so a screen reader says it first
        TextView counter = new TextView(this);
        counter.setText(getString(R.string.gita_verse_of, verse.v, verses.size()));
        counter.setTextColor(palette.muted);
        counter.setTextSize(Ui.textSp(counter.getContext(), 1.1429f));
        counter.setAccessibilityHeading(true);
        column.addView(counter);
        Paging.actions(counter, getString(R.string.sandhya_next),
                getString(R.string.sandhya_previous), this::nextPage, this::previousPage);

        // the verse in the reading language's script first, then the others, as on every other page
        final String lang = prefs.readingLang();
        for (String script : Reading.scripts(lang, verse.dev, verse.malayalam, verse.latin)) {
            column.addView(body(script));
        }
        final String englishMissing = getString(R.string.meaning_missing, getString(R.string.english));
        final String malayalamMissing = getString(R.string.meaning_missing, getString(R.string.malayalam));
        if ("ml".equals(lang)) {
            headed(getString(R.string.meaning_ml_heading), verse.meaningMl, malayalamMissing);
            headed(getString(R.string.meaning_en_heading), verse.meaningEn, englishMissing);
        } else {
            headed(getString(R.string.meaning_en_heading), verse.meaningEn, englishMissing);
            headed(getString(R.string.meaning_ml_heading), verse.meaningMl, malayalamMissing);
        }

        if (speechProblem) column.addView(caption(Tts.problemText(this, voice)));

        pageForAnnounce(title, counter);
        bar(index > 0, index < verses.size() - 1, true);
        applyAnimations();
    }

    private String nameOf(int which) {
        for (GitaStore.Chapter c : store.chapters()) if (c.chapter == which) return c.name(prefs.lang());
        return store.name(prefs.lang());
    }

    /** What the three bar buttons do on this verse: back a verse, on a verse, read the verse. */
    private void bar(boolean back, boolean on, boolean read) {
        Ui.enabled(prevButton, back);
        Ui.enabled(nextButton, on);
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
        prevButton.setOnClickListener(v -> previousPage());
        Clicks.sound(prevButton);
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
        nextButton.setOnClickListener(v -> nextPage());
        Clicks.sound(nextButton);
        bar.addView(nextButton, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
        return bar;
    }

    /** The screen's one voice, kept so Stop can cut it at once. */
    private Tts voice() {
        if (voice == null) {
            voice = new Tts(this, prefs);
            voice.setDoneCallback(spoken -> {
                if (isFinishing() || isDestroyed()) return;
                if (!spoken) speechProblem = true;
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

    /** One meaning under its own small heading, or one short line when the data has none. */
    private void headed(String heading, String text, String missing) {
        TextView h = new TextView(this);
        h.setText(heading);
        h.setTextColor(palette.muted);
        h.setTextSize(Ui.textSp(h.getContext(), 1.1429f));
        h.setTypeface(null, Typeface.BOLD);
        h.setAccessibilityHeading(true);
        h.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 2));
        column.addView(h);
        if (text != null && !text.trim().isEmpty()) {
            column.addView(body(text));
            return;
        }
        TextView none = new TextView(this);
        none.setText(missing);
        none.setTextColor(palette.muted);
        none.setTextSize(Ui.textSp(none.getContext(), 1.1429f));
        none.setLineSpacing(Ui.dp(this, 3), 1f);
        column.addView(none);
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

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("index", index);
    }
}
