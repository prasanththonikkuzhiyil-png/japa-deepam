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
 * Reads one Parayanam, one page at a time. A page carries the name of the recitation at the top,
 * the page number under it, then the text in every script the data has (the chosen reading
 * language first), then the meaning in the chosen language when the data has one.
 *
 * The page is turned by Previous and Next in the bar at the foot, by a horizontal swipe, or by the
 * two page actions a screen reader offers. The bar also carries Play.
 */
public class ParayanamReaderActivity extends SettingsActivity {

    public static final String EXTRA_ID = "parayanam_id";

    private String entryId;
    private ParayanamStore store;
    private boolean loading;
    private List<ParayanamStore.Page> pages = new ArrayList<>();
    private int index;
    private Button prevButton;
    private Button playButton;
    private Button nextButton;
    private Tts voice;
    private boolean playing;
    private boolean speechProblem;

    @Override
    protected void onCreate(Bundle saved) {
        // restored before the frame is built, so the first frame is the page he was on
        // a turn of the phone must not lose the page
        if (saved != null) index = saved.getInt("index", 0);
        super.onCreate(saved);
        // a swipe right to left turns forward, a swipe left to right turns back
        Paging.swipes(scroller, this, this::nextPage, this::previousPage);
    }

    private void nextPage() {
        if (index < pages.size() - 1) {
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
        if (index < 0 || index >= pages.size()) return;
        startSpeech(spoken(pages.get(index), prefs.readingLang()));
    }

    /** What is spoken: the page in the chosen language, then its meaning when there is one. */
    private static String spoken(ParayanamStore.Page page, String lang) {
        List<String> scripts = Reading.scripts(lang, page.dev, page.ml, page.latin);
        StringBuilder sb = new StringBuilder(Reading.plain(scripts.isEmpty() ? "" : scripts.get(0)));
        String meaning = Reading.meaningOf(lang, page.meaningEn, page.meaningMl);
        if (!meaning.isEmpty()) sb.append(sb.length() > 0 ? ". " : "").append(Reading.plain(meaning));
        return sb.toString();
    }

    @Override
    void render() {
        column.removeAllViews();
        final String lang = prefs.readingLang();

        if (entryId == null) entryId = getIntent().getStringExtra(EXTRA_ID);
        // the file is read once for the screen, on its own thread, and the page is drawn when it
        // lands; a big recitation must never hold up the first frame
        if (store == null) {
            if (!loading) {
                loading = true;
                new Thread(() -> {
                    final ParayanamStore loaded = new ParayanamStore(this);
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        store = loaded;
                        loading = false;
                        render();
                    });
                }, "parayanam-load").start();
            }
            TextView wait = new TextView(this);
            wait.setText(R.string.vedas_loading);
            wait.setTextColor(palette.muted);
            wait.setTextSize(Ui.textSp(wait.getContext(), 1.1429f));
            column.addView(wait);
            bar(false, false, false);
            return;
        }
        ParayanamStore.Entry entry = store.byId(entryId == null ? "" : entryId);
        if (entry == null || entry.pages.isEmpty()) {
            finish();
            return;
        }
        pages = entry.pages;
        if (index < 0) index = 0;
        if (index >= pages.size()) index = pages.size() - 1;
        final ParayanamStore.Page page = pages.get(index);

        TextView title = new TextView(this);
        // the name follows the app language; the text and meaning follow the reading language
        title.setText(entry.name(prefs.lang()));
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        column.addView(title);

        // the page number sits under the name, on the left
        TextView counter = new TextView(this);
        counter.setText(getString(R.string.page_of, index + 1, pages.size()));
        counter.setTextColor(palette.muted);
        counter.setTextSize(Ui.textSp(counter.getContext(), 1.1429f));
        counter.setAccessibilityHeading(true);
        column.addView(counter);
        pageForAnnounce(title, counter);
        // TalkBack keeps a horizontal swipe for itself, so the page moves are offered here too
        Paging.actions(counter, getString(R.string.sandhya_next),
                getString(R.string.sandhya_previous), this::nextPage, this::previousPage);

        // then the text in the chosen order, then the meaning when the data has one
        for (String script : Reading.scripts(lang, page.dev, page.ml, page.latin)) {
            column.addView(body(script));
        }
        String meaning = Reading.meaningOf(lang, page.meaningEn, page.meaningMl);
        if (!meaning.isEmpty()) column.addView(body(meaning));
        else column.addView(caption(getString(R.string.meaning_missing_page)));

        if (speechProblem) column.addView(caption(Tts.problemText(this, voice)));

        bar(index > 0, index < pages.size() - 1, true);
        applyAnimations();
    }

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
