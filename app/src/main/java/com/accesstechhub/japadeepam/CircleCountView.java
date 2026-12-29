package com.accesstechhub.japadeepam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;

/** The big circular count button: one tap target, the count drawn in the middle. */
public class CircleCountView extends View {

    public interface Listener {
        void onCount();
        void onReadCount();
    }

    private static final int READ_COUNT_ACTION = 0x0ACCE55;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();

    private Palette palette = Palette.dark();
    private Listener listener;
    private String label = "";   // the count is never drawn on the button; see MainActivity
    private String description = "";
    private int ringWidth;

    private boolean animations = true;
    private boolean graphics = true;
    private boolean pressedRing;
    private float rippleX, rippleY, rippleProgress;
    private ValueAnimator rippleAnimator;

    /** The mala ring: one bead for each japa, a mala of 108 beads, drawn outside the button. */
    private static final int BEADS = 108;
    private static final int BEAD_FILLED_DEEP = android.graphics.Color.parseColor("#B0690F");
    private static final int BEAD_EMPTY = android.graphics.Color.parseColor("#5A2C1E");
    private static final int BEAD_EMPTY_RIM = android.graphics.Color.parseColor("#8A5630");

    private final Paint beadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beadLightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean malaRing = true;
    private int malaFilled;
    private int fadingBead = -1;
    private float beadAlpha = 1f;
    private float beadScale = 1f;
    private ValueAnimator beadAnimator;
    /** One shader for every filled bead, rebuilt only when the bead size changes. */
    private android.graphics.RadialGradient beadShader;
    private float beadShaderRadius = -1f;
    /** Where the ring was last drawn, so one bead can be redrawn on its own. */
    private float drawnCx, drawnCy, drawnRingR, drawnBeadR;

    public CircleCountView(Context c) {
        super(c);
        ringWidth = Ui.dp(c, 4);
        ringPaint.setStyle(Paint.Style.STROKE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        setClickable(true);
        setLongClickable(true);
        setFocusable(true);
        if (android.os.Build.VERSION.SDK_INT >= 26) setDefaultFocusHighlightEnabled(false);
        setBackground(null);
        // the counter plays its own click; the platform's is off so the two never sound together
        setSoundEffectsEnabled(false);
        setOnClickListener(v -> {
            if (listener != null) listener.onCount();
        });
        setOnLongClickListener(v -> {
            if (listener != null) listener.onReadCount();
            return true;
        });
        setAccessibilityDelegate(new AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                if (description.length() > 0) info.setContentDescription(description);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                        READ_COUNT_ACTION, getContext().getString(R.string.read_count)));
            }

            @Override
            public boolean performAccessibilityAction(View host, int action, Bundle args) {
                if (action == READ_COUNT_ACTION) {
                    if (listener != null) listener.onReadCount();
                    return true;
                }
                return super.performAccessibilityAction(host, action, args);
            }
        });
    }

    public void setPalette(Palette p) {
        palette = p;
        invalidate();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    /** The spoken name of the control. Set without notifying accessibility, see the delegate. */
    public void setDescription(String text) {
        description = text != null ? text : "";
    }

    /** On: a ripple from the touch point, a short scale, and a brighter ring while pressed. */
    public void setAnimations(boolean on) {
        animations = on;
        if (!on) {
            pressedRing = false;
            rippleProgress = 0f;
            stopBeadFade();
            setScaleX(1f);
            setScaleY(1f);
            invalidate();
        }
    }

    /**
     * Off: a plain button. No mala ring, no ripple, no scale, nothing that keeps redrawing. The
     * button is the same size and the same tap target, and the count is still read out as text.
     */
    public void setGraphics(boolean on) {
        if (graphics == on) return;
        graphics = on;
        if (!on) {
            stopBeadFade();
            pressedRing = false;
            rippleProgress = 0f;
            if (rippleAnimator != null) rippleAnimator.cancel();
            setScaleX(1f);
            setScaleY(1f);
        }
        invalidate();
    }

    @Override
    public boolean onTouchEvent(android.view.MotionEvent event) {
        if (animations) {
            if (event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                rippleX = event.getX();
                rippleY = event.getY();
                pressedRing = true;
                startRipple();
                animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).start();
            } else if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP
                    || event.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) {
                pressedRing = false;
                animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                invalidate();
            }
        }
        return super.onTouchEvent(event);
    }

    private void startRipple() {
        if (rippleAnimator != null) rippleAnimator.cancel();
        rippleAnimator = ValueAnimator.ofFloat(0f, 1f);
        rippleAnimator.setDuration(180);
        rippleAnimator.addUpdateListener(a -> {
            rippleProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        rippleAnimator.start();
    }

    public void setLabel(String text) {
        label = text;
        invalidate();
    }

    /** Off hides the mala ring and changes nothing else: no count, speech or focus changes. */
    public void setMalaRing(boolean on) {
        if (malaRing == on) return;
        malaRing = on;
        if (!on) stopBeadFade();
        invalidate();
    }

    /**
     * How many beads are filled: the count inside the current mala. At a full mala the ring shows
     * all 108 filled, so the mala is seen to finish, and it clears on the next tap.
     */
    public void setMalaProgress(int count) {
        int filled = count % BEADS;
        if (filled == 0 && count > 0) filled = BEADS;
        if (filled == malaFilled) {
            invalidate();
            return;
        }
        if (animations && graphics && malaRing && filled == malaFilled + 1) {
            startBeadFade(filled - 1);
        } else {
            stopBeadFade();
        }
        malaFilled = filled;
        invalidate();
    }

    private void startBeadFade(int index) {
        if (beadAnimator != null) beadAnimator.cancel();
        fadingBead = index;
        beadAlpha = 0f;
        beadScale = 0.62f;
        beadAnimator = ValueAnimator.ofFloat(0f, 1f);
        beadAnimator.setDuration(140);
        beadAnimator.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            // the fill arrives smoothly: it brightens and grows into its place
            beadAlpha = Math.min(1f, t * 1.35f);
            beadScale = 0.62f + 0.38f * t;
            invalidateBead(index);
        });
        beadAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                int was = fadingBead;
                fadingBead = -1;
                beadAlpha = 1f;
                beadScale = 1f;
                invalidateBead(was);
            }
        });
        beadAnimator.start();
    }

    /** Redraws just the one bead that changed, not the whole ring. */
    private void invalidateBead(int index) {
        if (index < 0 || drawnRingR <= 0f) {
            invalidate();
            return;
        }
        double angle = Math.toRadians(-90 + index * (360.0 / BEADS));
        float bx = drawnCx + (float) (Math.cos(angle) * drawnRingR);
        float by = drawnCy + (float) (Math.sin(angle) * drawnRingR);
        int pad = (int) Math.ceil(drawnBeadR * 2.2f) + Ui.dp(getContext(), 2);
        invalidate((int) (bx - pad), (int) (by - pad), (int) (bx + pad), (int) (by + pad));
    }

    private void stopBeadFade() {
        if (beadAnimator != null) {
            beadAnimator.cancel();
            beadAnimator = null;
        }
        fadingBead = -1;
        beadAlpha = 1f;
        beadScale = 1f;
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return Button.class.getName();
    }

    @Override
    protected void onFocusChanged(boolean focused, int direction, android.graphics.Rect previous) {
        super.onFocusChanged(focused, direction, previous);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        // the ring takes a band of its own, so the button keeps clear space around it
        float half = Math.min(w, h) / 2f;
        float probeR = half - Ui.dp(getContext(), 2);
        float spacing = (float) (2 * Math.PI * probeR / BEADS);
        // beads are sized so they stay separate circles at phone size, never a smear
        float beadR = Math.max(Ui.dp(getContext(), 1.3f),
                Math.min(Ui.dp(getContext(), 4f), spacing * 0.36f));
        float beadRingR = half - beadR - Ui.dp(getContext(), 1);
        // the ring is always drawn when the mala ring is on; the switch governs only its movement
        boolean ring = malaRing;
        float r = ring
                ? beadRingR - beadR - Ui.dp(getContext(), 10)
                : half - ringWidth;

        if (ring) drawMalaRing(canvas, cx, cy, beadRingR, beadR);

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(palette.green);
        canvas.drawCircle(cx, cy, r, fillPaint);

        // the ripple, inside the bead: a soft gold wash from the touch point
        if (animations && rippleProgress > 0f && rippleProgress < 1f) {
            int alpha = (int) (72 * (1f - rippleProgress));
            ripplePaint.setStyle(Paint.Style.FILL);
            ripplePaint.setColor(android.graphics.Color.argb(alpha,
                    android.graphics.Color.red(palette.focus),
                    android.graphics.Color.green(palette.focus),
                    android.graphics.Color.blue(palette.focus)));
            clipPath.reset();
            clipPath.addCircle(cx, cy, r, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clipPath);
            canvas.drawCircle(rippleX, rippleY, r * rippleProgress, ripplePaint);
            canvas.restore();
        }

        ringPaint.setStrokeWidth(ringWidth);
        ringPaint.setColor(animations && pressedRing ? palette.focus : palette.brass);
        canvas.drawCircle(cx, cy, r, ringPaint);

        ringPaint.setStrokeWidth(Ui.dp(getContext(), 1));
        canvas.drawCircle(cx, cy, r - Ui.dp(getContext(), 9), ringPaint);

        // focus: a bright gold ring just outside the bead ring, 10.2:1 against the background
        if (isFocused()) {
            ringPaint.setStrokeWidth(Ui.dp(getContext(), 3));
            ringPaint.setColor(palette.focus);
            canvas.drawCircle(cx, cy, r + Ui.dp(getContext(), 3), ringPaint);
        }

        textPaint.setColor(palette.onAction);
        float size = Math.min(r * 1.05f, Ui.sp(getContext(), Ui.baseSp(getContext()) * 4f));
        float maxWidth = r * 1.55f;
        textPaint.setTextSize(size);
        while (textPaint.measureText(label) > maxWidth && size > Ui.sp(getContext(), Ui.baseSp(getContext()) * 0.714f)) {
            size -= 2f;
            textPaint.setTextSize(size);
        }
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, cx, baseline, textPaint);
    }

    /**
     * The mala: 108 beads around the button, clockwise from the top. A filled bead is marigold
     * with a gold rim; an empty one is dim so the difference is plain at a glance.
     */
    private void drawMalaRing(Canvas canvas, float cx, float cy, float ringR, float beadR) {
        drawnCx = cx;
        drawnCy = cy;
        drawnRingR = ringR;
        drawnBeadR = beadR;
        ensureBeadShader(beadR);

        for (int i = 0; i < BEADS; i++) {
            double angle = Math.toRadians(-90 + i * (360.0 / BEADS));
            float bx = cx + (float) (Math.cos(angle) * ringR);
            float by = cy + (float) (Math.sin(angle) * ringR);
            boolean filled = i < malaFilled;
            float grow = (filled && i == fadingBead) ? beadScale : 1f;
            float alpha = (filled && i == fadingBead)
                    ? Math.max(0f, Math.min(1f, beadAlpha)) : 1f;
            float r = beadR * grow;

            if (filled) {
                // marigold with a soft light: the shader carries the highlight, so a filled
                // bead reads as a bead and not as a dot on a progress bar
                beadLightPaint.setShader(beadShader);
                beadLightPaint.setAlpha((int) (255 * alpha));
                canvas.save();
                canvas.translate(bx, by);
                canvas.drawCircle(0f, 0f, r, beadLightPaint);
                canvas.restore();
                beadLightPaint.setShader(null);

                beadPaint.setStyle(Paint.Style.STROKE);
                beadPaint.setStrokeWidth(Math.max(1f, beadR * 0.22f));
                beadPaint.setColor(palette.brass);
                beadPaint.setAlpha((int) (210 * alpha));
                canvas.drawCircle(bx, by, r, beadPaint);
            } else {
                beadPaint.setStyle(Paint.Style.FILL);
                beadPaint.setColor(BEAD_EMPTY);
                beadPaint.setAlpha(255);
                canvas.drawCircle(bx, by, beadR, beadPaint);

                beadPaint.setStyle(Paint.Style.STROKE);
                beadPaint.setStrokeWidth(Math.max(1f, beadR * 0.28f));
                beadPaint.setColor(BEAD_EMPTY_RIM);
                beadPaint.setAlpha(255);
                canvas.drawCircle(bx, by, beadR, beadPaint);
            }
        }
        beadPaint.setAlpha(255);
        beadPaint.setStyle(Paint.Style.FILL);
    }

    /** The filled bead's light: bright warm gold at the top left, marigold through the body. */
    private void ensureBeadShader(float beadR) {
        if (beadShader != null && Math.abs(beadShaderRadius - beadR) < 0.5f) return;
        float lit = beadR * 1.18f;
        beadShader = new android.graphics.RadialGradient(
                -beadR * 0.34f, -beadR * 0.34f, lit,
                new int[]{palette.focus, palette.green, BEAD_FILLED_DEEP},
                new float[]{0f, 0.55f, 1f},
                android.graphics.Shader.TileMode.CLAMP);
        beadShaderRadius = beadR;
    }
}
