package com.accesstechhub.japadeepam;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads one Nitya Namam recitation, one page at a time. A page carries the name at the top, then
 * the text in every script the data has (the chosen reading language first), then the meaning in
 * the chosen language, then the page number. Reading only: nothing here is counted.
 *
 * Where the text is a Malayalam or Tamil composition the data carries no Devanagari; the page then
 * shows the Malayalam and the Latin line, and no empty script.
 *
 * The page is turned by Previous and Next in the bar at the foot, by a horizontal swipe, or by the
 * two page actions a screen reader offers. The bar also carries Play, which reads the page aloud.
 */
public class SandhyaReaderActivity extends SettingsActivity {

    public static final String EXTRA_ID = "entry_id";

    /** One page of a recitation: its scripts and its meaning. */
    private static final class Page {
        final String dev, ml, latin, meaningEn, meaningMl;

        Page(String dev, String ml, String latin, String meaningEn, String meaningMl) {
            this.dev = dev == null ? "" : dev;
            this.ml = ml == null ? "" : ml;
            this.latin = latin == null ? "" : latin;
            this.meaningEn = meaningEn == null ? "" : meaningEn;
            this.meaningMl = meaningMl == null ? "" : meaningMl;
        }

        /** What is spoken: the page in the chosen language, then both meanings, chosen first. */
        String spoken(String lang) {
            List<String> scripts = Reading.scripts(lang, dev, ml, latin);
            StringBuilder sb = new StringBuilder(Reading.plain(scripts.isEmpty() ? "" : scripts.get(0)));
            boolean ml = "ml".equals(lang);
            for (String meaning : new String[]{ml ? meaningMl : meaningEn, ml ? meaningEn : meaningMl}) {
                if (meaning == null || meaning.trim().isEmpty()) continue;
                if (sb.length() > 0) sb.append(". ");
                sb.append(Reading.plain(meaning));
            }
            return sb.toString();
        }
    }

    private int index;
    private Button prevButton;
    private Button playButton;
    private Button nextButton;
    private List<Page> pages = new ArrayList<>();
    private Tts voice;
    private SandhyaStore store;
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
        if (index >= 0 && index < pages.size()) startSpeech(pages.get(index).spoken(prefs.readingLang()));
    }

    @Override
    void render() {
        column.removeAllViews();

        String id = getIntent().getStringExtra(EXTRA_ID);
        // parsed once for the screen: a page turn must not re-read the whole file
        if (store == null) store = new SandhyaStore(this);
        SandhyaStore.Entry e = store.byId(id == null ? "" : id);
        if (e == null) {
            finish();
            return;
        }
        final String lang = prefs.readingLang();

        TextView title = new TextView(this);
        // the name follows the app language; the text and meaning follow the reading language
        title.setText(e.rowTitle(prefs.lang()));
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        column.addView(title);

        // the household sequence has its own screen, which steps through all 28
        if (!e.stepsRef.isEmpty() || "household_sequence".equals(e.id)) {
            pages = new ArrayList<>();
            Button open = Ui.button(this, palette,
                    getString(R.string.sandhya_open_steps), 0, false);
            open.setOnClickListener(v -> startActivity(
                    new Intent(this, SandhyaSequenceActivity.class)));
            Clicks.sound(open);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = Ui.dp(this, 10);
            column.addView(open, params);
            String meaning = Reading.meaningOf(lang, e.meaningEn, e.meaningMl);
            // a pointer into a longer text carries no meaning of its own by design: no line about it
            if (!meaning.isEmpty()) column.addView(body(meaning));
            else if (!e.noMeaningExpected) column.addView(caption(getString(R.string.meaning_missing_page)));
            bar(false, false, false);
            applyAnimations();
            return;
        }

        pages = pagesOf(e, store, lang);
        if (index < 0) index = 0;
        if (index >= pages.size()) index = pages.size() - 1;
        final Page page = pages.get(index);

        // the page number sits under the name, on the left
        TextView counter = null;
        if (pages.size() > 1) {
            counter = new TextView(this);
            counter.setText(getString(R.string.page_of, index + 1, pages.size()));
            counter.setTextColor(palette.muted);
            counter.setTextSize(Ui.textSp(counter.getContext(), 1.1429f));
            counter.setAccessibilityHeading(true);
            column.addView(counter);
            // TalkBack keeps a horizontal swipe for itself, so the page moves are offered here too
            Paging.actions(counter, getString(R.string.sandhya_next),
                    getString(R.string.sandhya_previous), this::nextPage, this::previousPage);
        }

        // then the text in the chosen order, then the meanings under their own headings
        for (String script : Reading.scripts(lang, page.dev, page.ml, page.latin)) {
            column.addView(body(script));
        }
        final String englishMissing = getString(R.string.meaning_missing, getString(R.string.english));
        final String malayalamMissing = getString(R.string.meaning_missing, getString(R.string.malayalam));
        if ("ml".equals(lang)) {
            headed(getString(R.string.meaning_ml_heading), page.meaningMl, malayalamMissing);
            headed(getString(R.string.meaning_en_heading), page.meaningEn, englishMissing);
        } else {
            headed(getString(R.string.meaning_en_heading), page.meaningEn, englishMissing);
            headed(getString(R.string.meaning_ml_heading), page.meaningMl, malayalamMissing);
        }

        if (speechProblem) column.addView(caption(Tts.problemText(this, voice)));

        pageForAnnounce(title, counter);
        bar(index > 0, index < pages.size() - 1, true);
        applyAnimations();
    }

    /** What the three bar buttons do on this page: back a page, on a page, read the page. */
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

    /** The entry's text, split into the pages the user moves through. */
    private List<Page> pagesOf(SandhyaStore.Entry e, SandhyaStore store, String lang) {
        List<Page> out = new ArrayList<>();
        Map<Integer, String[]> meanings = store.pageMeanings.get(e.versesRef);
        List<String> blocks = e.versesRef.isEmpty() ? null : store.blocks.get(e.versesRef);
        if (blocks != null && !blocks.isEmpty()) {
            // a printed recension arrives as printed blocks, with its closing verses last
            List<String> all = new ArrayList<>(blocks);
            List<String> closing = store.closingVerses.get(e.versesRef);
            if (closing != null && !closing.isEmpty()) {
                StringBuilder tail = new StringBuilder();
                for (String line : closing) {
                    if (tail.length() > 0) tail.append("\n");
                    tail.append(line);
                }
                String lastBlock = all.get(all.size() - 1);
                if (!lastBlock.contains(closing.get(0))) all.add(tail.toString());
            }
            for (int i = 0; i < all.size(); i++) {
                out.add(page("", all.get(i), "", meanings, i + 1, e));
            }
            return out;
        }
        List<String> stanzas = e.versesRef.isEmpty() ? null : store.stanzas.get(e.versesRef);
        if (stanzas != null && !stanzas.isEmpty()) {
            for (int i = 0; i < stanzas.size(); i++) {
                out.add(page("", stanzas.get(i), "", meanings, i + 1, e));
            }
            return out;
        }
        List<SandhyaStore.Verse> verses = e.versesRef.isEmpty() ? null : store.verses.get(e.versesRef);
        if (verses != null && !verses.isEmpty()) {
            for (SandhyaStore.Verse v : verses) {
                out.add(new Page("", v.ml, v.translit, v.meaningEn, v.meaningMl));
            }
            return out;
        }
        // the short namas and the single-verse entries: the verse itself, in the scripts the data has
        String ml = e.ml.isEmpty() ? e.firstStanza : e.ml;
        out.add(new Page(e.dev, ml, e.transliteration, e.meaningEn, e.meaningMl));
        return out;
    }

    /** One printed page: its own meaning when the data has one, the entry's otherwise. */
    private static Page page(String dev, String text, String latin,
                             Map<Integer, String[]> meanings, int number, SandhyaStore.Entry e) {
        String en = e.meaningEn;
        String ml = e.meaningMl;
        if (meanings != null) {
            String[] own = meanings.get(number);
            if (own != null) {
                if (!own[0].isEmpty()) en = own[0];
                if (!own[1].isEmpty()) ml = own[1];
            }
        }
        return new Page(dev, text, latin, en, ml);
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

    /**
     * One meaning under its own small heading, so a screen reader says which language is coming
     * before it reads it. Where the data has no meaning, one short line stands in its place
     * instead of a blank gap.
     */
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

    /** The verification tag, said in plain words. */
    static int verificationRes(String tag) {
        switch (tag == null ? "" : tag) {
            case "verified": return R.string.ver_verified;
            case "verified-text-count-unverified": return R.string.ver_no_count;
            case "standard-form": return R.string.ver_standard;
            case "verified-custom": return R.string.ver_custom;
            case "texts-verified-order-is-one-documented-family-form": return R.string.ver_order;
            case "practice-verified-no-fixed-text": return R.string.ver_practice;
            case "verified-but-out-of-scope": return R.string.ver_out_of_scope;
            case "verified-text-single-source-for-the-malayalam-verse": return R.string.ver_single_source;
            default: return R.string.ver_unverified;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("index", index);
    }
}
