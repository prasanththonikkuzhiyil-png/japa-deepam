package com.accesstechhub.japadeepam;


/**
 * What an entry shows for the chosen reading language. The reading language is separate from the
 * interface language: the interface decides the words around an entry, this decides the entry
 * itself, the text line, the meaning and the name on the row.
 */
public final class Reading {

    private Reading() { }

    /** The text line: Devanagari for Sanskrit, Malayalam for Malayalam, Latin for English. */
    public static String text(String readingLang, String dev, String ml, String translit) {
        String d = dev == null ? "" : dev;
        String m = ml == null ? "" : ml;
        String t = translit == null ? "" : translit;
        if ("ml".equals(readingLang)) {
            if (!m.isEmpty()) return m;
            if (!d.isEmpty()) return d;
            return t;
        }
        if ("en".equals(readingLang)) {
            if (!t.isEmpty()) return t;
            if (!d.isEmpty()) return d;
            return m;
        }
        if (!d.isEmpty()) return d;
        if (!m.isEmpty()) return m;
        return t;
    }


    /**
     * The scripts of one page, the chosen reading language first and each script once.
     * Where the data has no Devanagari, Malayalam stands in the Sanskrit place, and the Malayalam
     * slot is then dropped so the same words are not shown twice.
     */
    public static java.util.List<String> scripts(String readingLang, String dev, String ml, String latin) {
        String d = dev == null ? "" : dev.trim();
        String m = ml == null ? "" : ml.trim();
        String t = latin == null ? "" : latin.trim();
        if (d.isEmpty()) d = m;
        String[] order;
        if ("ml".equals(readingLang)) order = new String[]{m, d, t};
        else if ("en".equals(readingLang)) order = new String[]{t, d, m};
        else order = new String[]{d, m, t};
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String one : order) {
            if (one.isEmpty()) continue;
            if (!out.contains(one)) out.add(one);
        }
        return out;
    }

    /**
     * The words of a verse as a speech engine wants them: the Vedic accent marks (udatta,
     * anudatta and the rest) carry no sound, and engines stumble over them.
     */
    public static String plain(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\u0951' || ch == '\u0952' || ch == '\u1CD0' || ch == '\u1CD1'
                    || ch == '\u1CD2' || ch == '\u1CD3' || ch == '\u1CE1'
                    || ch == '\uA8E0' || ch == '\uA8E1') continue;
            sb.append(ch);
        }
        return sb.toString();
    }

    /** The meaning in the chosen reading language; there is no Sanskrit meaning, so that uses English. */
    public static String meaningOf(String readingLang, String meaningEn, String meaningMl) {
        String en = meaningEn == null ? "" : meaningEn;
        String ml = meaningMl == null ? "" : meaningMl;
        if ("ml".equals(readingLang)) return ml.isEmpty() ? en : ml;
        return en.isEmpty() ? ml : en;
    }
}
