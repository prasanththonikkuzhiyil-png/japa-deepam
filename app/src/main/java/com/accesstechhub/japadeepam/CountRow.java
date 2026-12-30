package com.accesstechhub.japadeepam;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/**
 * Bottom row: Save on the left, the circle in the middle, Reset on the right.
 * Save and Reset always match each other in width and height; the circle is bigger and
 * centred vertically. Everything grows with the system font size instead of clipping.
 */
public class CountRow extends ViewGroup {

    private final int gap;
    private int maxWidth;
    private int maxCircle;
    private int minCircle;

    private int sideWidth, sideHeight, circleSize, rowHeight;

    public CountRow(Context c) {
        super(c);
        gap = Ui.dp(c, 10);
        maxWidth = Ui.dp(c, 392);          // 360dp of content plus the 16dp side margins
        maxCircle = Ui.dp(c, 240);
        minCircle = Ui.dp(c, 96);
    }

    public void setMaxWidth(int px) { maxWidth = px; }

    public void setCircleLimits(int minPx, int maxPx) {
        minCircle = minPx;
        maxCircle = maxPx;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int available = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
        int inner = Math.min(available, maxWidth);
        if (inner <= 0) inner = available;

        View save = getChildAt(0);
        View circle = getChildAt(1);
        View reset = getChildAt(2);

        int unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);

        // The words on Save and Reset come first. Measured unconstrained they take the width their
        // label needs on one line at the system font size, so a large font never breaks "Save" into
        // "Sav" and "e". The circle then takes what is left, and gives up its own width first.
        save.measure(unspecified, unspecified);
        reset.measure(unspecified, unspecified);
        // two dp of slack, so rounding can never leave a label one pixel short and break it
        int needSide = Math.max(save.getMeasuredWidth(), reset.getMeasuredWidth()) + Ui.dp(getContext(), 2);

        int room = inner - 2 * gap;
        int wanted = Math.min((int) (inner * 0.46f), maxCircle);
        circleSize = Math.min(wanted, room - 2 * needSide);
        if (circleSize < minCircle) {
            // the words win: the circle gives up width below its usual minimum before a label
            // is ever broken, and stops at a size that is still a comfortable target
            circleSize = Math.max(circleSize, Ui.dp(getContext(), 64));
        }
        sideWidth = Math.max(0, (room - circleSize) / 2);
        // an odd pixel, or a wide label, can leave a side a pixel short; the circle gives it back
        if (sideWidth < needSide) {
            int floor = Ui.dp(getContext(), 64);
            int shrink = Math.min(2 * (needSide - sideWidth), Math.max(0, circleSize - floor));
            circleSize -= shrink;
            sideWidth = Math.max(0, (room - circleSize) / 2);
        }
        // only when even that cannot fit beside them do the labels wrap

        save.measure(MeasureSpec.makeMeasureSpec(sideWidth, MeasureSpec.EXACTLY), unspecified);
        reset.measure(MeasureSpec.makeMeasureSpec(sideWidth, MeasureSpec.EXACTLY), unspecified);
        sideHeight = Math.max(save.getMeasuredHeight(), reset.getMeasuredHeight());
        sideHeight = Math.max(sideHeight, Ui.dp(getContext(), 72));

        int exactSide = MeasureSpec.makeMeasureSpec(sideHeight, MeasureSpec.EXACTLY);
        save.measure(MeasureSpec.makeMeasureSpec(sideWidth, MeasureSpec.EXACTLY), exactSide);
        reset.measure(MeasureSpec.makeMeasureSpec(sideWidth, MeasureSpec.EXACTLY), exactSide);
        circle.measure(MeasureSpec.makeMeasureSpec(circleSize, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(circleSize, MeasureSpec.EXACTLY));

        rowHeight = Math.max(sideHeight, circleSize);
        setMeasuredDimension(inner + getPaddingLeft() + getPaddingRight(),
                rowHeight + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = getPaddingLeft();
        int top = getPaddingTop();
        int sideTop = top + (rowHeight - sideHeight) / 2;
        int circleTop = top + (rowHeight - circleSize) / 2;
        int circleLeft = left + sideWidth + gap;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;

        // Save is always on the leading side: left in English and Malayalam, right in Arabic.
        // The trailing button starts after: side + gap + circle + gap. Getting this wrong
        // pushes it outside the row, where it is clipped and touch exploration cannot find it.
        int trailingLeft = left + sideWidth + 2 * gap + circleSize;
        int saveLeft = rtl ? trailingLeft : left;
        int resetLeft = rtl ? left : trailingLeft;

        getChildAt(0).layout(saveLeft, sideTop, saveLeft + sideWidth, sideTop + sideHeight);
        getChildAt(1).layout(circleLeft, circleTop, circleLeft + circleSize, circleTop + circleSize);
        getChildAt(2).layout(resetLeft, sideTop, resetLeft + sideWidth, sideTop + sideHeight);
    }
}
