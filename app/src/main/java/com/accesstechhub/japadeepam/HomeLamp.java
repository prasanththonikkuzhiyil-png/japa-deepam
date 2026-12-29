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
 * The flame breathes with one animator on two properties: its alpha eases between 0.75 and 1.0 and
 * its size between 0.985 and 1.0 of full, and it sways a pixel or two, so it reads as a living
 * flame. The animator runs only while Home is on screen with graphics on, and it is never started
 * when graphics is off or the phone has Remove animations on.
 */
public class HomeLamp extends View {

    private static final long BREATH_MS = 1600;
    private static final float FLAME_ALPHA_LOW = 0.75f;
    private static final float FLAME_SCALE_LOW = 0.985f;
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

    private android.animation.ValueAnimator breath;
    private android.animation.ValueAnimator lightUp;
    /** 0 while the flame is being lit, 1 once it is burning. */
    private float lit = 1f;
    private float t = 0.5f;                 // 0 = smallest and dimmest, 1 = full
    private float swayPx = 1.5f;

    public HomeLamp(Context c) {
        super(c);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false);
        setClickable(false);
        setLongClickable(false);
        setSoundEffectsEnabled(false);
        swayPx = Math.max(1f, getResources().getDisplayMetrics().density * 1.5f);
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
     * two thirds of a second, then settles into the same breath it has on Home.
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

    /** On starts the breath; off stops it dead and leaves the flame at its still size. */
    public void setAnimating(boolean on) {
        if (!on && lightUp != null) {
            lightUp.cancel();
            lightUp = null;
            lit = 1f;
        }
        if (on) {
            if (breath != null) return;
            breath = android.animation.ValueAnimator.ofFloat(0f, 1f);
            breath.setDuration(BREATH_MS);
            breath.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            breath.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            breath.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            breath.addUpdateListener(a -> {
                t = (float) a.getAnimatedValue();
                invalidate();
            });
            breath.start();
        } else {
            if (breath != null) {
                breath.cancel();
                breath = null;
            }
            t = 0.5f;
            invalidate();
        }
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
            float ease = t * t * (3f - 2f * t);                  // smooth in and out
            int alpha = Math.round(255f * (FLAME_ALPHA_LOW + (1f - FLAME_ALPHA_LOW) * ease)
                    * Math.max(0f, Math.min(1f, lit)));
            float grow = (FLAME_SCALE_LOW + (1f - FLAME_SCALE_LOW) * ease)
                    * (0.85f + 0.15f * Math.max(0f, Math.min(1f, lit)));
            float cx = w / 2f;
            float cy = art.top + art.height() * FLAME_Y;
            float dx = swayPx * (ease * 2f - 1f);                // a pixel or two, left and right
            int saved = canvas.save();
            canvas.translate(cx + dx, cy);
            canvas.scale(grow, grow);
            canvas.translate(-cx, -cy);
            paint.setAlpha(alpha);
            canvas.drawBitmap(flame, null, art, paint);
            canvas.restoreToCount(saved);
            paint.setAlpha(255);
        }
    }
}
