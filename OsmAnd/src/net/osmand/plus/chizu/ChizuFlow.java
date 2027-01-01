package net.osmand.plus.chizu;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

/**
 * 白い熊 地図: the wrapping row of the fold-under's “All” size — children left to right,
 * onto a new line when the next one does not fit.
 */
final class ChizuFlow extends ViewGroup {
	private int mSpacing, mLineSpacing;

	ChizuFlow(@NonNull Context context) {
		super(context);
	}

	/**
	 * 5.6.0+018: what scrolls sideways ends at its own edge and never runs over what stands beside it. Up and
	 * down it stays free, for the glow of a chip that is on.
	 */
	static void clipAtEdge(@NonNull View line) {
		line.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
			if (r - l != or - ol || b - t != ob - ot || v.getClipBounds() == null) {
				v.setClipBounds(new android.graphics.Rect(0, t - b, r - l, 2 * (b - t)));
			}
		});
	}

	void setLineSpacing(int px) {
		mLineSpacing = px;
		requestLayout();
	}

	void setChildSpacing(int px) {
		mSpacing = px;
		requestLayout();
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		int maxW = MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight();
		boolean bounded = MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED;
		int x = 0, lineH = 0, h = 0, widest = 0;
		for (int i = 0; i < getChildCount(); i++) {
			View c = getChildAt(i);
			if (c.getVisibility() == GONE) continue;
			measureChild(c, widthMeasureSpec, heightMeasureSpec);
			int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
			if (bounded && x > 0 && x + cw > maxW) {
				h += lineH + mLineSpacing;
				x = 0;
				lineH = 0;
			}
			x += cw + mSpacing;
			widest = Math.max(widest, x - mSpacing);
			lineH = Math.max(lineH, ch);
		}
		h += lineH;
		int w = bounded ? MeasureSpec.getSize(widthMeasureSpec) : widest + getPaddingLeft() + getPaddingRight();
		setMeasuredDimension(w, resolveSize(h + getPaddingTop() + getPaddingBottom(), heightMeasureSpec));
	}

	@Override
	protected void onLayout(boolean changed, int l, int t, int r, int b) {
		int maxW = r - l - getPaddingRight();
		int x = getPaddingLeft(), y = getPaddingTop(), lineH = 0;
		for (int i = 0; i < getChildCount(); i++) {
			View c = getChildAt(i);
			if (c.getVisibility() == GONE) continue;
			int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
			if (x > getPaddingLeft() && x + cw > maxW) {
				y += lineH + mLineSpacing;
				x = getPaddingLeft();
				lineH = 0;
			}
			c.layout(x, y, x + cw, y + ch);
			x += cw + mSpacing;
			lineH = Math.max(lineH, ch);
		}
	}
}
