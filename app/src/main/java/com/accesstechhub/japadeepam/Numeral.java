package com.accesstechhub.japadeepam;

/** Digit conversion: Western (0-9) or Malayalam (U+0D66..U+0D6F). The app has two languages. */
public final class Numeral {

    private static final char[] MALAYALAM = {'\u0D66', '\u0D67', '\u0D68', '\u0D69', '\u0D6A',
            '\u0D6B', '\u0D6C', '\u0D6D', '\u0D6E', '\u0D6F'};

    private Numeral() { }

    /** mode is "western" or "malayalam". */
    public static String format(int value, String mode) {
        String digits = String.valueOf(value);
        char[] map = "malayalam".equals(mode) ? MALAYALAM : null;
        if (map == null) return digits;
        StringBuilder sb = new StringBuilder(digits.length());
        for (int i = 0; i < digits.length(); i++) {
            char c = digits.charAt(i);
            if (c >= '0' && c <= '9') sb.append(map[c - '0']);
            else sb.append(c);
        }
        return sb.toString();
    }
}
