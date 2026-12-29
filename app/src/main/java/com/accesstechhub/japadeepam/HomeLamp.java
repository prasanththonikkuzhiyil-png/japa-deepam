package com.accesstechhub.japadeepam;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

/**
 * The nilavilakku on Home: the lamp, and the flame with its halo over it. Both images are drawn at
 * the app's own screen size, so they line up with no scaling maths; this view is the whole layer
 * behind the text.
 *
 * It is decoration. It carries no content description, cannot take focus and announces nothing, so
 * a screen reader never sees it.
 *
 * The flame flickers. Each frame its height, its width and its brightness move by a few percent,
 * the tip sways and the base stays put, and now and then it dips deeper for a moment - three
 * components at rates that do not line up, so the eye never finds a cycle to lock on to. It stays
 * inside the artwork it is drawn in, so nothing else on the screen moves or reflows. The animator
 * runs only while Home is on screen with graphics on, and it is never started when graphics is off
 * or the phone has Remove animations on; then the flame is drawn still at its own size.
 */
public class HomeLamp extends View {

    private static final double TAU = Math.PI * 2;
    /** How far the flame may move: a few percent, so it stays inside its own artwork. */
    private static final float HEIGHT_LOW = 0.94f, HEIGHT_HIGH = 1.035f;
    private static final float WIDTH_LOW = 0.95f, WIDTH_HIGH = 1.03f;
    private static final float BRIGHT_LOW = 0.80f;
    /** Where the flame sits in the layer, as a share of the height: the lamp's bowl. */
    private static final float FLAME_Y = 0.83f;
    /** The two images are drawn for this width, and the glow starts this far down the height. */
    static final float ART_WIDTH = 1080f;
    static final float ART_HEIGHT = 2156f;
    private static final float GLOW_TOP = 1377f;
    /** The height the glow and the lamp need together, in the images' own pixels. */
    static final float ART_ROOM = ART_HEIGHT - GLOW_TOP;

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect layer = new Rect();
    private final Rect art = new Rect();
    /** Where the lamp may start: below the last line of the text, never under it. */
    private float artTop;

    private Bitmap bg;
    private Bitmap lamp;
    private Bitmap flame;
    private boolean rich;
    private boolean background = true;

    /** Half resolution: the artwork is drawn at screen size, and half of it is still sharp. */
    private static final int SAMPLE = 2;

    private android.animation.ValueAnimator flicker;
    private android.animation.ValueAnimator lightUp;
    /** 0 while the flame is being lit, 1 once it is burning. */
    private float lit = 1f;
    /** This frame's flame: height, width, brightness, and how far the tip is leaning. */
    private float heightS = 1f, widthS = 1f, bright = 1f, tipSway = 0f;
    private long flickerStartNs;
    private final java.util.Random random = new java.util.Random();
    /** When the next deeper flicker is due, how long it lasts and how deep it goes, in seconds. */
    private double nextDeepAt = 0.6, deepUntil = 0, deepLength = 0, deepStrength = 0;

    public HomeLamp(Context c) {
        super(c);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false);
        setClickable(false);
        setLongClickable(false);
        setSoundEffectsEnabled(false);
        paint.setAlpha(255);
    }

    /** Off draws the lamp and the flame alone, for a screen that has its own background. */
    public void setBackgroundLayer(boolean on) {
        if (background == on) return;
        background = on;
        invalidate();
    }

    /**
     * Rich draws all three layers: the background, the lamp and the flame. Plain draws the
     * background alone, so the screen keeps the app's colour and nothing else is drawn.
     */
    public void setRich(boolean on) {
        if (rich == on) return;
        rich = on;
        if (on) {
            if (lamp == null) lamp = decode(R.drawable.home_lamp, 1);
            if (flame == null) flame = decode(R.drawable.home_flame, 2);
        } else {
            if (lamp != null) { lamp.recycle(); lamp = null; }
            if (flame != null) { flame.recycle(); flame = null; }
        }
        invalidate();
    }

    /**
     * The lamp and the flame are drawn only from this height down, so no line of text ever sits on
     * the lamp or its glow. A long meaning pushes the lamp down and makes it smaller; a short one
     * leaves it the size it was drawn at.
     */
    public void setArtTop(float y) {
        if (Math.abs(y - artTop) < 0.5f) return;
        artTop = y;
        invalidate();
    }

    /**
     * The flame comes in as if the lamp were being lit: it grows from nothing to full in about
     * two thirds of a second, then settles into the same flicker it has on Home.
     */
    public void lightUp() {
        if (lightUp != null) lightUp.cancel();
        lit = 0f;
        lightUp = android.animation.ValueAnimator.ofFloat(0f, 1f);
        lightUp.setDuration(650);
        lightUp.setInterpolator(new android.view.animation.DecelerateInterpolator());
        lightUp.addUpdateListener(a -> {
            lit = (float) a.getAnimatedValue();
            invalidate();
        });
        lightUp.start();
        setAnimating(true);
    }

    /** On starts the flicker; off stops it dead and leaves the flame still at its drawn size. */
    public void setAnimating(boolean on) {
        if (!on && lightUp != null) {
            lightUp.cancel();
            lightUp = null;
            lit = 1f;
        }
        if (on) {
            if (flicker != null) return;
            flickerStartNs = System.nanoTime();
            nextDeepAt = 0.6;
            deepUntil = 0;
            flicker = android.animation.ValueAnimator.ofFloat(0f, 1f);
            flicker.setDuration(20000);
            flicker.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            flicker.setRepeatMode(android.animation.ValueAnimator.RESTART);
            // one tick per frame; what the flame does is worked out from the clock, not from this
            flicker.addUpdateListener(a -> tick());
            flicker.start();
        } else {
            if (flicker != null) {
                flicker.cancel();
                flicker = null;
            }
            heightS = 1f;
            widthS = 1f;
            bright = 1f;
            tipSway = 0f;
            invalidate();
        }
    }

    /**
     * Works out this frame of the flame. Three components at rates that do not line up give several
     * small changes a second with no cycle to see, and a deeper dip now and then, a fifth of a
     * second long, the way a wick flame moves. Everything stays within a few percent of full.
     */
    private void tick() {
        double s = (System.nanoTime() - flickerStartNs) / 1e9;
        if (s >= nextDeepAt) {
            deepLength = 0.10 + random.nextDouble() * 0.12;
            deepUntil = s + deepLength;
            deepStrength = 0.55 + random.nextDouble() * 0.45;
            nextDeepAt = deepUntil + 1.1 + random.nextDouble() * 1.9;
        }
        double h = 1 + 0.030 * Math.sin(TAU * 4.7 * s)
                + 0.018 * Math.sin(TAU * 7.9 * s + 1.3)
                + 0.010 * Math.sin(TAU * 12.7 * s + 2.9);
        double w = 1 + 0.024 * Math.sin(TAU * 5.3 * s + 0.7)
                + 0.015 * Math.sin(TAU * 9.1 * s + 2.1);
        double b = 1 - 0.055 * (0.5 + 0.5 * Math.sin(TAU * 6.1 * s + 0.4))
                - 0.045 * (0.5 + 0.5 * Math.sin(TAU * 11.3 * s + 1.9));
        double sway = 0.62 * Math.sin(TAU * 2.9 * s + 0.2)
                + 0.38 * Math.sin(TAU * 5.1 * s + 1.6);
        if (s < deepUntil) {
            double p = 1 - (deepUntil - s) / deepLength;    // 0 to 1 across the dip
            double k = Math.sin(Math.PI * p) * deepStrength;
            h -= 0.045 * k;
            w -= 0.030 * k;
            b -= 0.15 * k;
            sway += 0.70 * k;
        }
        heightS = clamp(h, HEIGHT_LOW, HEIGHT_HIGH);
        widthS = clamp(w, WIDTH_LOW, WIDTH_HIGH);
        bright = clamp(b, BRIGHT_LOW, 1.0f);
        tipSway = (float) (sway * 0.028);   // a lean of the tip, about two percent of its height
        invalidate();
    }

    private static float clamp(double v, float low, float high) {
        return (float) Math.max(low, Math.min(high, v));
    }

    private Bitmap decode(int res, int sampleSize) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = Math.max(1, sampleSize);
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeResource(getResources(), res, options);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // these are full-screen pictures; half size is plenty and keeps a low-RAM phone safe
        final int sample = SAMPLE;
        if (bg == null) bg = decode(R.drawable.home_bg, sample);
        if (rich && lamp == null) lamp = decode(R.drawable.home_lamp, sample);
        if (rich && flame == null) flame = decode(R.drawable.home_flame, SAMPLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        setAnimating(false);
        for (Bitmap b : new Bitmap[]{bg, lamp, flame}) {
            if (b != null) b.recycle();
        }
        bg = null;
        lamp = null;
        flame = null;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        layer.set(0, 0, w, h);
        if (background && bg != null) {
            paint.setAlpha(255);
            canvas.drawBitmap(bg, null, layer, paint);
        }
        if (!rich) return;                      // plain: the background alone, nothing moving
        int top = Math.max(0, Math.min(h, Math.round(artTop)));
        if (h - top < getResources().getDisplayMetrics().density * 48f) return;
        // the art keeps its shape: it is scaled as one piece, never stretched, and it is drawn only
        // as tall as the room under the text allows, anchored on the floor above the foot bar
        float design = w / ART_WIDTH;                       // the size the images were drawn for
        float room = (h - top) / (ART_HEIGHT - GLOW_TOP);   // how much of the glow and lamp fits
        float scale = Math.min(design, room);
        if (scale <= 0f) return;
        float artW = ART_WIDTH * scale;
        float artH = ART_HEIGHT * scale;
        art.set(Math.round((w - artW) / 2f), Math.round(h - artH),
                Math.round((w + artW) / 2f), h);
        if (lamp != null) {
            paint.setAlpha(255);
            canvas.drawBitmap(lamp, null, art, paint);
        }
        if (flame != null) {
            float litNow = Math.max(0f, Math.min(1f, lit));
            int alpha = Math.round(255f * bright * litNow);
            float grow = 0.85f + 0.15f * litNow;                 // the lighting-up moment
            float cx = w / 2f;
            float cy = art.top + art.height() * FLAME_Y;
            // it grows and shrinks from its own base, and the tip leans; the base never moves, so the
            // flame stays where the wick is and inside the artwork it is drawn in
            float baseY = cy + art.height() * 0.06f;
            int saved = canvas.save();
            canvas.translate(cx, baseY);
            canvas.scale(widthS * grow, heightS * grow);
            canvas.skew(tipSway, 0f);
            canvas.translate(-cx, -baseY);
            paint.setAlpha(alpha);
            canvas.drawBitmap(flame, null, art, paint);
            canvas.restoreToCount(saved);
            paint.setAlpha(255);
        }
    }
}
