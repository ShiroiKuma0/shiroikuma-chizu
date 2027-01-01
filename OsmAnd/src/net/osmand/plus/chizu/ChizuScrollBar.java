package net.osmand.plus.chizu;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import java.util.Collections;

/**
 * 白い熊 地図 5.6.0+014: the scroll bar of a panel, after 白い熊 記事's: a grip on a thin line at the right.
 * The grip is dragged; every other touch goes through to what lies below. Beside the button in the corner
 * floats how far one is: bare digits, the ground coming up softly around them. No frame, for a framed one
 * looks like a pill to be tapped (白い熊, 2026-12-31).
 */
@SuppressLint("ViewConstructor")
final class ChizuScrollBar extends View {
	interface Source {
		/** How far it is scrolled, 0 to 1; below 0 when everything fits the screen. */
		float part();
		void scrollTo(float part);
		/** The floating text; empty: none. */
		String count();
		/** The button in the bottom right corner; the count stands beside it, level with its top edge. */
		View corner();
	}

	private static final float GRIP = 72, WIDE = 6, WIDE_HELD = 8, LINE = 1.25f, TOUCH = 20, TOUCH_MORE = 10;
	private static final int HALO_STEPS = 12;

	private final View mTarget;
	private final Source mSource;
	private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final TextView mText;
	private final float mD = getResources().getDisplayMetrics().density;
	private final RectF mBox = new RectF();
	private final int[] mHere = new int[2], mThere = new int[2];
	private float mTop, mTall, mGrip, mGripTop, mHeldAt, mHeldPart;
	private boolean mThereIsGrip, mHeld;
	// A touch on the grip is a drag or a sideways swipe; which, the first few dp tell.
	private boolean mDown, mSideways;
	private float mDownX, mDownY;
	private final float mSlop;

	ChizuScrollBar(Context c, View target, Source source) {
		super(c);
		mTarget = target;
		mSource = source;
		mText = new TextView(c);
		mText.setTextSize(17);
		mText.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
		mSlop = android.view.ViewConfiguration.get(c).getScaledTouchSlop();
	}

	/** It was scrolled, or there is more or less to scroll. */
	public void update() { invalidate(); }

	private void measure() {
		getLocationInWindow(mHere);
		mTarget.getLocationInWindow(mThere);
		mTop = mThere[1] - mHere[1];
		mTall = Math.min(mTarget.getHeight(), getHeight() - mTop);
		mGrip = Math.min(GRIP * mD, mTall / 3);
		final float part = mHeld ? mHeldPart : mSource.part();
		mThereIsGrip = part >= 0 && mTall > 0;
		mGripTop = mTop + part * (mTall - mGrip);
	}

	@Override
	protected void onDraw(Canvas canvas) {
		measure();
		if (mTall <= 0)
			return;
		if (mThereIsGrip) {
			final float right = getWidth(), middle = right - WIDE * mD / 2, wide = (mHeld ? WIDE_HELD : WIDE) * mD, edge = mD;
			mPaint.setStyle(Paint.Style.FILL);
			mPaint.setColor(ChizuRoles.color(getContext(), "scroll_line"));
			canvas.drawRect(middle - LINE * mD / 2, mTop, middle + LINE * mD / 2, mTop + mTall, mPaint);
			// A rim in the ground's colour keeps it apart from yellow letters and bright pictures.
			mPaint.setColor(ChizuRoles.color(getContext(), "count_ground"));
			mBox.set(right - wide - edge, mGripTop - edge, right + edge, mGripTop + mGrip + edge);
			canvas.drawRoundRect(mBox, wide / 2 + edge, wide / 2 + edge, mPaint);
			mPaint.setColor(ChizuRoles.color(getContext(), "scroll_grip"));
			mBox.set(right - wide, mGripTop, right, mGripTop + mGrip);
			canvas.drawRoundRect(mBox, wide / 2, wide / 2, mPaint);
		}
		drawCount(canvas);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
			setSystemGestureExclusionRects(mThereIsGrip ? Collections.singletonList(new Rect(getWidth() - Math.round(TOUCH * mD),
					Math.round(mGripTop - TOUCH_MORE * mD), getWidth(), Math.round(mGripTop + mGrip + TOUCH_MORE * mD))) : Collections.<Rect>emptyList());
	}

	private void drawCount(Canvas canvas) {
		final String text = mSource.count();
		if (text.isEmpty())
			return;
		final Paint letters = mText.getPaint();
		final float wide = letters.measureText(text);
		final View corner = mSource.corner();
		corner.getLocationInWindow(mThere);
		final float right = mThere[0] - mHere[0] - 12 * mD, middle = mThere[1] - mHere[1];
		halo(canvas, right - wide, right, middle);
		letters.setColor(ChizuRoles.color(getContext(), "count_text"));
		letters.setTextAlign(Paint.Align.RIGHT);
		canvas.drawText(text, right, middle - (letters.ascent() + letters.descent()) / 2, letters);
	}

	// The ground behind the digits, whole beneath them and gone 14 dp further out. Laid down in
	// layers from the outside in, because a blur is not drawn by every version of the system.
	private void halo(Canvas canvas, float left, float right, float middle) {
		final int ground = ChizuRoles.color(getContext(), "count_ground");
		final float core = 3 * mD, spread = 11 * mD, half = 10 * mD;
		mPaint.setStyle(Paint.Style.FILL);
		float covered = 0;
		for (int i = 1; i <= HALO_STEPS; i++) {
			final float t = i / (float) HALO_STEPS, cover = t * t * (3 - 2 * t) * 0.97f, out = core + spread * (1 - t);
			mPaint.setColor(ChizuRoles.alpha(ground, (cover - covered) / (1 - covered)));
			covered = cover;
			mBox.set(left - out, middle - half - out, right + out, middle + half + out);
			final float round = half + out;
			canvas.drawRoundRect(mBox, round, round, mPaint);
		}
	}

	@SuppressLint("ClickableViewAccessibility")
	@Override
	public boolean onTouchEvent(MotionEvent e) {
		switch (e.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				measure();
				if (!mThereIsGrip || e.getX() < getWidth() - TOUCH * mD
						|| e.getY() < mGripTop - TOUCH_MORE * mD || e.getY() > mGripTop + mGrip + TOUCH_MORE * mD)
					return false;
				mDown = true;
				mSideways = false;
				mDownX = e.getX();
				mDownY = e.getY();
				if (getParent() != null)
					getParent().requestDisallowInterceptTouchEvent(true);
				performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
				return true;
			case MotionEvent.ACTION_MOVE:
				if (!mDown || mSideways)
					return mDown;
				measure();
				if (!mHeld) {
					final float aside = Math.abs(e.getX() - mDownX), along = Math.abs(e.getY() - mDownY);
					if (Math.max(aside, along) < mSlop)
						return true;
					if (aside > along) {
						mSideways = true;
						return true;
					}
					mHeldAt = e.getY() - mGripTop; // from here on, so that the grip does not jump
					mHeldPart = mSource.part();
					mHeld = true;
				}
				final float part = Math.max(0, Math.min(1, (e.getY() - mHeldAt - mTop) / Math.max(1, mTall - mGrip)));
				if (part != mHeldPart) {
					mHeldPart = part;
					mSource.scrollTo(part);
				}
				invalidate();
				return true;
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_CANCEL:
				final boolean was = mDown;
				mDown = false;
				mSideways = false;
				if (!mHeld)
					return was;
				// The last jump has been laid out by then, and what is left to the place is little.
				post(() -> {
					mSource.scrollTo(mHeldPart);
					mHeld = false;
					invalidate();
				});
				return true;
		}
		return mDown;
	}
}
