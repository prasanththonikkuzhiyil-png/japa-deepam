package com.accesstechhub.japadeepam;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** The running problem log: what the app did, in order, so a report can carry it. */
final class ProblemLog {

    private static final StringBuilder LINES = new StringBuilder();

    private ProblemLog() { }

    static synchronized void add(String line) {
        String stamp = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        LINES.append(stamp).append("  ").append(line).append('\n');
        if (LINES.length() > 60000) LINES.delete(0, LINES.length() - 60000);
    }

    static synchronized String text() {
        return LINES.toString();
    }

    static synchronized boolean isEmpty() {
        return LINES.length() == 0;
    }

    static synchronized void clear() {
        LINES.setLength(0);
    }
}
