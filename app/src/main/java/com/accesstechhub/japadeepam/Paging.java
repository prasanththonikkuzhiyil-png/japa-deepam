package com.accesstechhub.japadeepam;

import android.content.Context;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Turning the page of a reading screen.
 *
 * A swipe right to left goes forward, a swipe left to right goes back, for a reader using touch.
 * The same two moves are also published as accessibility actions, because with TalkBack running
 * a horizontal swipe belongs to TalkBack (it moves focus) and never reaches this app.
 */
final class Paging {

    private Paging() { }

    /** A horizontal swipe on the given view: right to left forward, left to right back. */
    static void swipes(View target, Context c, Runnable next, Runnable previous) {
        final int min = Ui.dp(c, 64);
        final float[] from = new float[2];
        final long[] started = new long[1];
        target.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    from[0] = e.getX();
                    from[1] = e.getY();
                    started[0] = e.getEventTime();
                    return false;
                case MotionEvent.ACTION_UP:
                    float dx = e.getX() - from[0];
                    float dy = e.getY() - from[1];
                    boolean quick = e.getEventTime() - started[0] < 800;
                    // sideways, far enough, and not the start of a vertical scroll
                    if (quick && Math.abs(dx) > min && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                        if (dx < 0) next.run();
                        else previous.run();
                    }
                    return false;
                default:
                    return false;
            }
        });
    }

    /** The same two moves, offered to a screen reader on the given view. */
    static void actions(View host, CharSequence nextLabel, CharSequence previousLabel,
                        Runnable next, Runnable previous) {
        host.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View h, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(h, info);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                        R.id.page_next_action, nextLabel));
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                        R.id.page_previous_action, previousLabel));
            }

            @Override
            public boolean performAccessibilityAction(View h, int action, Bundle args) {
                if (action == R.id.page_next_action) {
                    next.run();
                    return true;
                }
                if (action == R.id.page_previous_action) {
                    previous.run();
                    return true;
                }
                return super.performAccessibilityAction(h, action, args);
            }
        });
    }
}
