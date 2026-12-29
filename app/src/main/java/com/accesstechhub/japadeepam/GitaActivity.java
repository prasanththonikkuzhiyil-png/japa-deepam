package com.accesstechhub.japadeepam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * The Bhagavad Gita section: its eighteen chapters in order, each row carrying the chapter number,
 * the chapter's name in the interface language and how many verses it holds. Opening a row reads
 * that chapter a verse at a time. Nothing here is counted.
 */
public class GitaActivity extends Activity {

    private Prefs prefs;
    private Palette palette;
    private MaxWidthLinear column;
    private GitaStore store;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Prefs.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Prefs.keepScreenOn(this);
        prefs = new Prefs(this);
        palette = Palette.of(this);
        getWindow().setStatusBarColor(palette.bg);
        getWindow().setNavigationBarColor(palette.bg);

        // the app's name and the Back are fixed at the top; only what the screen holds scrolls
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(palette.bg);
        shell.setFitsSystemWindows(true);
        shell.addView(Ui.header(this, palette, getString(R.string.back_short), v -> finish()),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(palette.bg);
        scroll.setFitsSystemWindows(false);
        column = new MaxWidthLinear(this);
        column.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(shell);
        store = new GitaStore(this);
        render();
    }

    private void render() {
        column.removeAllViews();
        final String lang = prefs.lang();

        TextView title = new TextView(this);
        title.setText(store.name(lang));
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        column.addView(title);

        List<GitaStore.Chapter> chapters = store.chapters();
        if (!chapters.isEmpty()) {
            TextView counts = new TextView(this);
            counts.setText(getString(R.string.count_pair,
                    getString(R.string.count_named, chapters.size(), store.unitPlural(lang)),
                    getString(R.string.count_named, store.verseTotal(), store.versePlural(lang))));
            counts.setTextColor(palette.muted);
            counts.setTextSize(Ui.textSp(counts.getContext(), 1.1429f));
            counts.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
            column.addView(counts);
        }

        for (GitaStore.Chapter c : chapters) {
            column.addView(chapterRow(c, lang));
        }
    }

    private android.view.View chapterRow(final GitaStore.Chapter c, String lang) {
        String label = getString(R.string.count_pair,
                getString(R.string.numbered_name, c.chapter, c.name(lang)),
                getString(R.string.count_named, c.verses, store.versePlural(lang)));
        // the chapter's own meaning, which the data carries and nothing showed before
        String meaning = c.meaningEn == null ? "" : c.meaningEn.trim();
        Button b = Ui.button(this, palette, label, 0, true);
        b.setContentDescription(meaning.isEmpty() ? label : label + ", " + meaning);
        b.setOnClickListener(v -> startActivity(new Intent(this, GitaChapterActivity.class)
                .putExtra(GitaChapterActivity.EXTRA_CHAPTER, c.chapter)));
        Clicks.sound(b);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        b.setLayoutParams(params);
        if (meaning.isEmpty()) return b;
        // the row and its meaning travel together, so the meaning is not read as the next chapter's
        LinearLayout pair = new LinearLayout(this);
        pair.setOrientation(LinearLayout.VERTICAL);
        pair.addView(b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView note = new TextView(this);
        note.setText(meaning);
        note.setTextColor(palette.muted);
        note.setTextSize(Ui.textSp(note.getContext(), 1.1429f));
        note.setLineSpacing(Ui.dp(this, 3), 1f);
        note.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 8), 0);
        pair.addView(note);
        return pair;
    }
}
