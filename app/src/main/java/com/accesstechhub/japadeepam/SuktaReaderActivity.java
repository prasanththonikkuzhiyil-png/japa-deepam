package com.accesstechhub.japadeepam;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * Reads one sukta of a Veda one Vedic verse per page, in the same page shape as the rest of the
 * app: the name at the top, the page number under it, the text in the scripts the data has (the
 * chosen reading language first), then the meaning in the chosen language. The name uses the
 * text's own words for its levels: sukta and verse for the Rigveda, dashati and verse for the
 * Samaveda, adhyaya and verse for the Yajurveda.
 *
 * The rishi, chandas and devata of the sukta sit under the name. Next carries on past the last
 * verse of a sukta into the next sukta, and past the last sukta into the next mandala, so the
 * reading is continuous.
 */
public class SuktaReaderActivity extends SettingsActivity {

    public static final String EXTRA_VEDA = "veda";
    public static final String EXTRA_MANDALA = "mandala";
    public static final String EXTRA_SUKTA = "sukta";

    private VedasStore store;
    private String veda = "rigveda";
    private int mandala = 1;
    private int suktaIndex;
    private int verseIndex;
    private boolean started;
    private boolean loading;
    private int pendingVerse;
    private int pendingSukta;
    private boolean restored;
    private List<VedasStore.Sukta> suktas;

    private Button prevButton;
    private Button playButton;
    private Button nextButton;
    private Tts voice;
    private boolean playing;
    private boolean speechProblem;

    @Override
    protected void onCreate(Bundle saved) {
        // restored before the frame is built, so the first frame is the page he was on
        // a turn of the phone must not lose the place
        if (saved != null) {
            restored = true;
            mandala = saved.getInt("mandala", mandala);
            suktaIndex = saved.getInt("suktaIndex", 0);
            verseIndex = saved.getInt("verseIndex", 0);
        }
        super.onCreate(saved);
        Paging.swipes(scroller, this, this::nextPage, this::previousPage);
    }

    private void begin() {
        if (started) return;
        started = true;
        store = new VedasStore(this);
        String sentVeda = getIntent().getStringExtra(EXTRA_VEDA);
        if (sentVeda != null && !sentVeda.isEmpty()) veda = sentVeda;
        if (!restored) {
            mandala = getIntent().getIntExtra(EXTRA_MANDALA, 1);
            suktaIndex = getIntent().getIntExtra(EXTRA_SUKTA, 0);
            verseIndex = 0;
        }
        pendingSukta = suktaIndex;
        load(mandala, verseIndex);
    }

    private void load(final int which, final int verseToShow) {
        loading = true;
        pendingVerse = verseToShow;
        render();
        new Thread(() -> {
            final List<VedasStore.Sukta> loaded = store.mandala(veda, which);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                loading = false;
                mandala = which;
                suktas = loaded;
                suktaIndex = Math.max(0, Math.min(pendingSukta, Math.max(0, suktas.size() - 1)));
                pendingSukta = 0;
                verseIndex = pendingVerse < 0 ? 0 : pendingVerse;
                if (suktas.isEmpty()) {
                    // never close silently: a missing mandala says so on the screen
                    render();
                    return;
                }
                if (verseIndex >= suktas.get(suktaIndex).verses.size()) verseIndex = 0;
                render();
                column.post(this::announcePage);
            });
        }, "vedas-sukta").start();
    }

    private boolean nextMandalaExists() {
        if (store == null) return false;
        for (VedasStore.MandalaInfo m : store.mandalas(veda)) if (m.mandala == mandala + 1) return true;
        return false;
    }

    private void nextPage() {
        if (loading || suktas == null || suktas.isEmpty()) return;
        VedasStore.Sukta s = suktas.get(suktaIndex);
        if (verseIndex < s.verses.size() - 1) {
            stopSpeech();
            verseIndex++;
            render();
            column.post(this::announcePage);
            return;
        }
        if (suktaIndex < suktas.size() - 1) {
            stopSpeech();
            suktaIndex++;
            verseIndex = 0;
            render();
            column.post(this::announcePage);
            return;
        }
        if (nextMandalaExists()) {
            stopSpeech();
            load(mandala + 1, 0);
        }
    }

    private void previousPage() {
        if (loading || suktas == null || suktas.isEmpty()) return;
        if (verseIndex > 0) {
            stopSpeech();
            verseIndex--;
            render();
            return;
        }
        if (suktaIndex > 0) {
            stopSpeech();
            suktaIndex--;
            verseIndex = Math.max(0, suktas.get(suktaIndex).verses.size() - 1);
            render();
        }
    }

    private void togglePlay() {
        if (playing) {
            stopSpeech();
            return;
        }
        if (suktas == null || suktas.isEmpty()) return;
        startSpeech(spoken(suktas.get(suktaIndex), verseIndex, prefs.readingLang()));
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

    /**
     * What is spoken: the verse in the language being read, which is also what the page shows.
     * Malayalam reads Vallathol's stanza, English reads Griffith, and Sanskrit reads the verse
     * itself; the accent marks that carry no sound are dropped before the engine sees them.
     */
    private static String spoken(VedasStore.Sukta s, int index, String lang) {
        VedasStore.Verse verse = s.verses.get(index);
        StringBuilder sb = new StringBuilder();
        if ("ml".equals(lang)) {
            // a text with no Malayalam of its own is read from the verse itself, as the page shows it
            if (verse.malayalam.isEmpty()) say(sb, verse.dev.isEmpty() ? verse.latin : verse.dev);
            say(sb, verse.malayalamHere());
            say(sb, s.englishFor(verse));
        } else {
            say(sb, "en".equals(lang) ? verse.latin : verse.dev);
            say(sb, s.englishFor(verse));
            say(sb, verse.malayalamHere());
        }
        return Reading.plain(sb.toString());
    }

    private static void say(StringBuilder sb, String text) {
        if (text == null) return;
        String t = text.trim();
        if (t.isEmpty()) return;
        if (sb.length() > 0) sb.append(". ");
        sb.append(t);
    }

    @Override
    void render() {
        column.removeAllViews();
        begin();

        if (loading || suktas == null || suktas.isEmpty()) {
            TextView loadingText = new TextView(this);
            loadingText.setText(suktas == null ? R.string.vedas_loading : R.string.vedas_empty);
            loadingText.setTextColor(palette.muted);
            loadingText.setTextSize(Ui.textSp(loadingText.getContext(), 1.1429f));
            loadingText.setPadding(0, Ui.dp(this, 10), 0, 0);
            column.addView(loadingText);
            if (!loading && suktas != null) {
                // a mandala that did not open can be asked for again
                Button again = Ui.button(this, palette, getString(R.string.try_again), 0, false);
                again.setOnClickListener(v -> load(mandala, 0));
                Clicks.sound(again);
                LinearLayout.LayoutParams againParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                againParams.topMargin = Ui.dp(this, 10);
                column.addView(again, againParams);
            }
            bar(false, false, false);
            return;
        }

        final String lang = prefs.readingLang();
        if (suktaIndex >= suktas.size()) suktaIndex = 0;
        VedasStore.Sukta sukta = suktas.get(suktaIndex);
        if (sukta.verses.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.vedas_empty);
            empty.setTextColor(palette.muted);
            empty.setTextSize(Ui.textSp(empty.getContext(), 1.1429f));
            column.addView(empty);
            bar(false, false, false);
            return;
        }
        if (verseIndex >= sukta.verses.size()) verseIndex = 0;
        VedasStore.Verse verse = sukta.verses.get(verseIndex);

        TextView title = new TextView(this);
        // the name follows the app language, in the Veda's own words for its levels; the text and
        // meaning follow the reading language
        VedasStore.Veda vedaInfo = store.veda(veda);
        final String appLang = prefs.lang();
        String labelWord;
        String labelNumber;
        if (vedaInfo != null && vedaInfo.hasSub()) {
            labelWord = vedaInfo.sub(appLang);
            labelNumber = sukta.dashati.isEmpty() ? String.valueOf(sukta.sukta) : sukta.dashati;
        } else {
            labelWord = vedaInfo == null ? getString(R.string.vedas_section) : vedaInfo.unit(appLang);
            labelNumber = String.valueOf(mandala);
        }
        title.setText(getString(R.string.verse_title, labelWord, labelNumber,
                getString(R.string.verse_word), verse.v));
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        column.addView(title);

        if (!sukta.rishi.isEmpty() || !sukta.chandas.isEmpty() || !sukta.devata.isEmpty()) {
            TextView anukramani = new TextView(this);
            anukramani.setText(getString(R.string.anukramani_line,
                    sukta.rishi, sukta.chandas, sukta.devata));
            anukramani.setTextColor(palette.muted);
            anukramani.setTextSize(Ui.textSp(anukramani.getContext(), 1.1429f));
            anukramani.setLineSpacing(Ui.dp(this, 3), 1f);
            column.addView(anukramani);
        }

        TextView counter = new TextView(this);
        counter.setText(getString(R.string.page_of, verseIndex + 1, sukta.verses.size()));
        counter.setTextColor(palette.muted);
        counter.setTextSize(Ui.textSp(counter.getContext(), 1.1429f));
        counter.setAccessibilityHeading(true);
        counter.setPadding(0, Ui.dp(this, 6), 0, 0);
        column.addView(counter);
        pageForAnnounce(title, counter);
        Paging.actions(counter, getString(R.string.sandhya_next),
                getString(R.string.sandhya_previous), this::nextPage, this::previousPage);

        // The verse in the language being read, then the meaning in both languages, the chosen
        // one first. The data holds no Malayalam or English verse of its own: Vallathol and
        // Griffith are translations, so a Malayalam reading is the Malayalam stanza itself.
        final String englishText = sukta.englishFor(verse);
        final String malayalamText = verse.malayalamHere();
        // The Rigveda carries Vallathol's Malayalam on every verse. The three Vedas added after
        // it carry none at all, so there a Malayalam reading shows the verse itself and the line
        // says the meaning is absent, rather than that Vallathol wrote it on the page before.
        final boolean malayalamAbsent = verse.malayalam.isEmpty();
        final String englishHeading = getString(R.string.meaning_en_heading);
        final String malayalamHeading = getString(R.string.meaning_ml_heading);
        final String englishMissing = getString(R.string.meaning_missing, getString(R.string.english));
        final String malayalamMissing = malayalamAbsent
                ? getString(R.string.meaning_missing, getString(R.string.malayalam))
                : getString(R.string.meaning_ml_elsewhere);

        if ("ml".equals(lang)) {
            if (malayalamAbsent) {
                String own = verse.dev.isEmpty() ? verse.latin : verse.dev;
                if (own != null && !own.trim().isEmpty()) column.addView(body(own));
            }
            headed(malayalamHeading, malayalamText, malayalamMissing);
            headed(englishHeading, englishText, englishMissing);
        } else {
            String verseText = "en".equals(lang) ? verse.latin : verse.dev;
            if (verseText != null && !verseText.trim().isEmpty()) column.addView(body(verseText));
            headed(englishHeading, englishText, englishMissing);
            headed(malayalamHeading, malayalamText, malayalamMissing);
        }

        // where the English came from, when it is not Griffith's own verse: the Samaveda verses
        // he never translated borrow a near-identical Rigveda verse, and that is said here
        if (verse.englishSourceWorthShowing()) {
            column.addView(caption(getString(R.string.english_source_line, verse.englishSource)));
        }

        if (speechProblem) column.addView(caption(Tts.problemText(this, voice)));

        bar(verseIndex > 0 || suktaIndex > 0, true, true);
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
        out.putInt("mandala", mandala);
        out.putInt("suktaIndex", suktaIndex);
        out.putInt("verseIndex", verseIndex);
    }
}
