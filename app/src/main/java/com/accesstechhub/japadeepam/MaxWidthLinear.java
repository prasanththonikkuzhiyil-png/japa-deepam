package com.accesstechhub.japadeepam;

import android.content.Context;
import android.widget.LinearLayout;

/** A column that never grows past a comfortable reading width on a tablet. */
public class MaxWidthLinear extends LinearLayout {

    private int maxWidth;

    public MaxWidthLinear(Context c) {
        super(c);
        setOrientation(VERTICAL);
        maxWidth = Ui.dp(c, 360) + getPaddingLeft() + getPaddingRight();
    }

    public void setMaxContentWidth(int px) {
        maxWidth = px + getPaddingLeft() + getPaddingRight();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int size = MeasureSpec.getSize(widthSpec);
        int mode = MeasureSpec.getMode(widthSpec);
        if (mode != MeasureSpec.UNSPECIFIED && size > maxWidth) {
            widthSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST);
        }
        super.onMeasure(widthSpec, heightSpec);
    }
}
