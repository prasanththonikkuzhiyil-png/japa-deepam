package com.accesstechhub.japadeepam;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * The tap sound for everything that is not the counter.
 *
 * It never stands between a view and its action. The view keeps the click listener it was given,
 * exactly as it was written; this only watches the touch and returns false, so the view handles
 * the touch and the click itself, and the action cannot be lost here.
 *
 * The sound plays when a touch ends on the view without having travelled, which is a tap: a
 * finger that drags a list gets no click. The platform click is turned off on that view, so a
 * phone whose touch sounds are on cannot play a second click over the app's own. No vibration:
 * the counter keeps its own.
 */
public final class Clicks {

    private Clicks() { }

    /** Give a view the app's tap sound, leaving its own click listener untouched. */
    public static void sound(View view) {
        if (view == null) return;
        view.setSoundEffectsEnabled(false);
        final int slop = ViewConfiguration.get(view.getContext()).getScaledTouchSlop();
        view.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private boolean travelled;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getX();
                        downY = event.getY();
                        travelled = false;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(event.getX() - downX) > slop
                                || Math.abs(event.getY() - downY) > slop) {
                            travelled = true;
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                        if (!travelled) {
                            try {
                                JapaApp.tap();
                            } catch (Throwable ignored) {
                                // a tap must never fail because of its sound
                            }
                        }
                        break;
                    default:
                        break;
                }
                return false;                   // the view's own touch and click handling carries on
            }
        });
    }
}
