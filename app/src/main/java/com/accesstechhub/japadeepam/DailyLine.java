package com.accesstechhub.japadeepam;

import android.content.Context;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * One line for the day, taken from the app's own content: a short nama or a verse line, with its
 * meaning in the reading language. The same line stays all day and changes at the local midnight.
 */
public final class DailyLine {

    public final String text;
    public final String meaning;

    private DailyLine(String text, String meaning) {
        this.text = text == null ? "" : text;
        this.meaning = meaning == null ? "" : meaning;
    }

    public static DailyLine today(String readingLang, MantraStore mantras) {
        List<DailyLine> lines = new ArrayList<>();
        try {
            if (mantras != null) {
                for (MantraStore.Mantra m : mantras.all()) {
                    if (m.custom) continue;                     // his own mantra is not the app's content
                    // the line follows the reading language; Malayalam is taken straight from the
                    // Malayalam field so no other script can stand in for it
                    String text = "ml".equals(readingLang) && !m.ml.trim().isEmpty()
                            ? m.ml : m.readingText(readingLang);
                    String meaning = Reading.meaningOf(readingLang, m.meaningEn, m.meaningMl);
                    if (text.trim().isEmpty() || meaning.trim().isEmpty()) continue;
                    if (text.length() > 180) continue;          // a line, not a whole hymn
                    lines.add(new DailyLine(text, meaning));
                }
            }
        } catch (Throwable ignored) {
            // one broken entry must not leave Home empty
        }
        if (lines.isEmpty()) return new DailyLine("", "");
        // the local date decides the line, so it does not change while the day lasts
        Calendar cal = Calendar.getInstance();
        int day = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR);
        return lines.get(Math.abs(day) % lines.size());
    }
}
