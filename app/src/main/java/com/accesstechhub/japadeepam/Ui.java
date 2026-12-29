package com.accesstechhub.japadeepam;

import android.content.Context;
import android.widget.TextView;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Button;

/** Shared building blocks: sizes and the one button style used everywhere. */
public final class Ui {

    /** One probe per screen, so the phone's text size is read once. */
    private static final java.util.Map<Context, Float> BASE =
            new java.util.WeakHashMap<Context, Float>();

    private Ui() { }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /**
     * The phone's own text size, in sp. Every size in the app is a multiple of this, so raising
     * the font size on the phone grows the headings and the body together.
     */
    public static float baseSp(Context c) {
        Float cached = BASE.get(c);
        if (cached != null) return cached;
        float base;
        try {
            TextView probe = new TextView(c);
            base = probe.getTextSize() / c.getResources().getDisplayMetrics().scaledDensity;
        } catch (Throwable t) {
            base = 16f;
        }
        if (base <= 0f) base = 16f;
        BASE.put(c, base);
        return base;
    }

    /**
     * A size in sp, as a multiple of the phone's own text size. The theme's own body size is
     * 14 sp, so 14/14 is body text and 24/14 is a heading - the hierarchy this app already had -
     * and a phone with a larger default grows all of them together.
     */
    public static float textSp(Context c, float factor) {
        return baseSp(c) * factor;
    }

    public static int sp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().scaledDensity);
    }

    private static GradientDrawable rounded(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(radius);
        g.setColor(color);
        return g;
    }

    /**
     * One corner radius and one border style for every button in the app: a green surface
     * with a gold border, so Save, Reset and More match, and a bright gold focus ring.
     */
    public static Drawable buttonBackground(Context c, Palette p) {
        int r = dp(c, 14);
        StateListDrawable s = new StateListDrawable();

        GradientDrawable focused = rounded(p.focusFill, r);
        focused.setStroke(dp(c, 3), p.focus);
        GradientDrawable pressed = rounded(p.pressed, r);
        pressed.setStroke(dp(c, 2), p.brass);
        GradientDrawable normal = rounded(p.panel, r);
        normal.setStroke(dp(c, 2), p.brass);

        s.addState(new int[]{android.R.attr.state_focused}, focused);
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{}, normal);
        return s;
    }

    /** The count panel: a full-contrast brass border, because a faint hairline is not visible enough. */
    public static GradientDrawable panelBackground(Context c, Palette p) {
        GradientDrawable g = rounded(p.panel, dp(c, 14));
        g.setStroke(dp(c, 2), p.brass);
        return g;
    }

    public static Button button(Context c, Palette p, CharSequence label, int iconRes, boolean iconOnTop) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        // one line, never broken mid-word: a label that does not fit shrinks instead of wrapping,
        // so "Reset" can never come out as "Rese" and "t"
        b.setSingleLine(true);      // one line only
        b.setEllipsize(null);       // shrink to fit rather than end in "..."
        float size = textSp(c, 1.2143f);
        b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, size);
        b.setAutoSizeTextTypeUniformWithConfiguration(
                Math.max(1, Math.round(size * 0.4f)), Math.round(size), 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        b.setTextColor(p.text);
        b.setBackground(buttonBackground(c, p));
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 56));
        b.setMinimumHeight(dp(c, 56));
        b.setMinimumWidth(dp(c, 48));
        b.setPadding(dp(c, 8), dp(c, 10), dp(c, 8), dp(c, 10));
        b.setCompoundDrawablePadding(dp(c, 6));
        b.setFocusable(true);
        b.setFocusableInTouchMode(false);
        b.setStateListAnimator(null);
        if (iconRes != 0) {
            Drawable d = c.getDrawable(iconRes);
            if (d != null) {
                d.setTint(p.text);
                d.setBounds(0, 0, dp(c, 24), dp(c, 24));
                if (iconOnTop) b.setCompoundDrawablesRelative(null, d, null, null);
                else b.setCompoundDrawablesRelative(d, null, null, null);
            }
        }
        return b;
    }

    /** A button for the bar at the foot: one line, and the text shrinks rather than wrapping. */
    /**
     * A button that cannot be used right now is dimmed as well as disabled, so it is not mistaken
     * for a live one; enabled puts it back to full strength.
     */
    public static void enabled(Button b, boolean on) {
        if (b == null) return;
        b.setEnabled(on);
        b.setAlpha(on ? 1f : 0.38f);
    }

    public static Button barButton(Context c, Palette p, CharSequence label) {
        Button b = button(c, p, label, 0, false);
        b.setSingleLine(true);
        b.setMaxLines(1);
        b.setPadding(dp(c, 6), dp(c, 10), dp(c, 6), dp(c, 10));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setAutoSizeTextTypeUniformWithConfiguration(
                Math.round(textSp(c, 0.714f)), Math.round(textSp(c, 1.571f)), 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        return b;
    }

    /** The small way out at the top left: an arrow and the word, the same as inside a folder. */
    /**
     * The fixed header of a screen: the app's name, never scrolling away, with the small Back
     * under it at the left. Everything a screen holds goes below it, in its own scroll.
     */
    public static LinearLayout header(android.app.Activity a, Palette p, CharSequence backLabel,
                                      View.OnClickListener onBack) {
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setBackgroundColor(p.bg);
        TextView name = new TextView(a);
        name.setText(R.string.app_name);
        name.setTextColor(p.text);
        name.setTextSize(textSp(a, 1.7143f));
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setAccessibilityHeading(true);
        name.setPadding(dp(a, 16), dp(a, 6), dp(a, 16), 0);
        head.addView(name, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (backLabel != null && onBack != null) {
            Button back = topBack(a, p, backLabel);
            Clicks.sound(back);
            back.setOnClickListener(onBack);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(dp(a, 16), dp(a, 4), dp(a, 16), dp(a, 2));
            head.addView(back, params);
        }
        return head;
    }

    public static Button topBack(Context c, Palette p, CharSequence label) {
        Button b = button(c, p, "\u2190  " + label, 0, false);
        b.setContentDescription(label);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 16), dp(c, 10), dp(c, 20), dp(c, 10));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        return b;
    }
}
