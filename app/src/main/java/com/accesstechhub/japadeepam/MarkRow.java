package com.accesstechhub.japadeepam;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/**
 * A row with a name and a short marker, such as Japa or a folder count.
 *
 * The marker sits on the name's own line when the name fits on one line, and drops to its own
 * line, right-aligned, as soon as the name needs more than one line. The two can therefore never
 * overlap, at any font size, and nothing is pushed out of the row.
 */
public class MarkRow extends ViewGroup {

    private final TextView name;
    private final TextView mark;
    private final int gap;
    private final int stackGap;
    private boolean stacked;

    public MarkRow(Context c, TextView name, TextView mark, int gap, int stackGap) {
        super(c);
        this.name = name;
        this.mark = mark;
        this.gap = gap;
        this.stackGap = stackGap;
        addView(name);
        addView(mark);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int avail = Math.max(0, width - getPaddingLeft() - getPaddingRight());
        int unspec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        int atMost = MeasureSpec.makeMeasureSpec(avail, MeasureSpec.AT_MOST);

        name.measure(atMost, unspec);
        boolean hasMark = mark.getVisibility() != GONE;
        if (hasMark) mark.measure(atMost, unspec);

        int nameW = name.getMeasuredWidth();
        int nameH = name.getMeasuredHeight();
        boolean oneLine = name.getLineCount() <= 1;
        stacked = hasMark && !(oneLine && nameW + gap + mark.getMeasuredWidth() <= avail);

        int height;
        if (stacked) {
            height = nameH + stackGap + mark.getMeasuredHeight();
        } else if (hasMark) {
            height = Math.max(nameH, mark.getMeasuredHeight());
        } else {
            height = nameH;
        }
        height += getPaddingTop() + getPaddingBottom();
        height = Math.max(height, getSuggestedMinimumHeight());
        setMeasuredDimension(width, resolveSize(height, heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = getPaddingLeft();
        int right = getWidth() - getPaddingRight();
        int top = getPaddingTop();
        int nameH = name.getMeasuredHeight();
        boolean hasMark = mark.getVisibility() != GONE;
        int markW = hasMark ? mark.getMeasuredWidth() : 0;
        int markH = hasMark ? mark.getMeasuredHeight() : 0;

        if (stacked) {
            name.layout(left, top, right, top + nameH);
            int markTop = top + nameH + stackGap;
            mark.layout(right - markW, markTop, right, markTop + markH);
            return;
        }
        int h = hasMark ? Math.max(nameH, markH) : nameH;
        int nameTop = top + (h - nameH) / 2;
        name.layout(left, nameTop, left + name.getMeasuredWidth(), nameTop + nameH);
        if (hasMark) {
            int markTop = top + (h - markH) / 2;
            mark.layout(right - markW, markTop, right, markTop + markH);
        }
    }
}
