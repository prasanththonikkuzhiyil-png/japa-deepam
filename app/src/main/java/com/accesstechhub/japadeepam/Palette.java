package com.accesstechhub.japadeepam;

import android.content.Context;
import android.graphics.Color;

/**
 * One palette, taken from a mala: saffron and marigold, gold for borders, deep red for the
 * background, warm cream for text. The same palette on every screen and in both system modes.
 *
 * Every pairing that appears on screen, with its WCAG 2.1 contrast ratio (computed):
 *
 *   cream text on background .......... 14.80:1
 *   cream text on panel ................ 11.43:1
 *   muted text on background ........... 11.94:1
 *   muted text on panel ................. 9.22:1
 *   gold border on background ........... 8.55:1
 *   gold border on panel ................ 6.60:1
 *   deep red hairline on saffron ........ 6.05:1
 *   deep red hairline on gold ........... 8.55:1
 *   focus gold on background ........... 11.40:1
 *   focus gold on panel ................. 8.81:1
 *   focus gold on a focused button ...... 7.33:1
 *   cream on a focused button ........... 9.51:1
 *   cream on a pressed button .......... 16.42:1
 *   gold border on a pressed button ..... 9.48:1
 *   saffron button on background ........ 6.05:1
 *   panel on background ................. 1.29:1  (separated by its 2 dp gold border, 6.60:1)
 */
public final class Palette {

    public final boolean dark;
    public final int bg, panel, line, brass, text, muted, green, red, blue, onAction, focus, focusFill, pressed;

    private Palette(boolean dark, int bg, int panel, int line, int brass, int text, int muted,
                    int green, int red, int blue, int onAction, int focus, int focusFill, int pressed) {
        this.dark = dark;
        this.bg = bg;
        this.panel = panel;
        this.line = line;
        this.brass = brass;
        this.text = text;
        this.muted = muted;
        this.green = green;
        this.red = red;
        this.blue = blue;
        this.onAction = onAction;
        this.focus = focus;
        this.focusFill = focusFill;
        this.pressed = pressed;
    }

    /** The same palette everywhere: a mala's colours do not depend on the system's day or night mode. */
    public static Palette of(Context c) {
        return mala();
    }

    public static Palette mala() {
        return new Palette(true,
                Color.parseColor("#3B1410"),   // background: deep red, the colour of kumkum
                Color.parseColor("#5C2018"),   // surface: panels, cards, buttons
                Color.parseColor("#E8B44A"),   // hairline divider, in gold
                Color.parseColor("#E8B44A"),   // gold: borders, the ring around the bead
                Color.parseColor("#FFF3E0"),   // warm cream text
                Color.parseColor("#F2D9BE"),   // quieter cream for dates and hints
                Color.parseColor("#E08A1E"),   // saffron: the count button, like a marigold
                Color.parseColor("#B3321F"),   // deep red accent
                Color.parseColor("#E8B44A"),
                Color.parseColor("#3B1410"),   // the hairline on the bead, in deep red
                Color.parseColor("#FFD27A"),   // the focus ring
                Color.parseColor("#6E2A1E"),   // a focused button's surface
                Color.parseColor("#2A0E0B"));  // a pressed button's surface
    }

    public static Palette dark() {
        return mala();
    }

    public static Palette light() {
        return mala();
    }
}
