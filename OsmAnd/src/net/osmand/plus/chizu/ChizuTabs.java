package net.osmand.plus.chizu;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.function.IntSupplier;

/**
 * 白い熊 地図 5.6.0+014: the house tab bar (black-yellow skill, “Tabs”, the mandatory form) for both tab
 * widgets of the app. One line runs along the bar, up around the shown tab and slants down on its right;
 * the tabs behind are lower and outlined at reduced strength; nothing is filled and no two lines cross.
 * {@code hanging} is the same bar turned over, for a bar at the bottom of a screen. The tabs are fixed by
 * the app: a tap switches, nothing more. No measure here grows without 白い熊's word.
 */
public final class ChizuTabs {

	private static final int BAR = 42;
	private static final int SHOWN = 38;
	private static final int BEHIND = 34;
	private static final int SLANT = 10;
	private static final int CORNER = 8;
	private static final float LINE = 1.5f;
	private static final int MARK = 26;

	private final HorizontalScrollView host;
	private final IntSupplier shown;
	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint fade = new Paint();
	private final Path path = new Path();
	private boolean hanging;

	public ChizuTabs(@NonNull HorizontalScrollView host, @NonNull IntSupplier shown) {
		this.host = host;
		this.shown = shown;
		paint.setStyle(Paint.Style.STROKE);
		paint.setStrokeCap(Paint.Cap.ROUND);
		paint.setStrokeJoin(Paint.Join.ROUND);
		host.setHorizontalScrollBarEnabled(false);
		host.setHorizontalFadingEdgeEnabled(false);
		ChizuFlow.clipAtEdge(host);
		host.setOverScrollMode(View.OVER_SCROLL_NEVER);
		host.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); // the outline slants to the right in every language
	}

	public void setHanging(boolean hanging) {
		this.hanging = hanging;
	}

	private int dp(float value) {
		return Math.round(value * host.getResources().getDisplayMetrics().density);
	}

	/** One tab: an icon where it has one, and its label; both by the ids a Material tab fills in itself. */
	@NonNull
	public static View tab(@NonNull Context c, CharSequence label) {
		float d = c.getResources().getDisplayMetrics().density;
		LinearLayout tab = new LinearLayout(c);
		tab.setGravity(Gravity.CENTER_VERTICAL);
		tab.setPadding(Math.round(12 * d), 0, Math.round(8 * d), 0);
		ImageView icon = new ImageView(c);
		icon.setId(android.R.id.icon);
		icon.setVisibility(View.GONE);
		LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(Math.round(17 * d), Math.round(17 * d));
		iconParams.setMarginEnd(Math.round(6 * d));
		tab.addView(icon, iconParams);
		TextView text = new TextView(c);
		text.setId(android.R.id.text1);
		text.setTextSize(15);
		text.setSingleLine(true);
		text.setEllipsize(TextUtils.TruncateAt.END);
		text.setMaxWidth(Math.round(200 * d));
		text.setText(label);
		tab.addView(text);
		return tab;
	}

	private LinearLayout strip() {
		return host.getChildCount() == 0 ? null : (LinearLayout) host.getChildAt(0);
	}

	/** Gives every tab its place and look; called before the bar is measured. Returns the bar's height. */
	public int prepare(int heightSpec) {
		LinearLayout strip = strip();
		if (strip != null) {
			host.setPadding(0, 0, 0, 0);
			strip.setPadding(0, 0, 0, 0);
			strip.setBaselineAligned(false);
			for (int i = 0; i < strip.getChildCount(); i++) {
				dress(strip.getChildAt(i), i == shown.getAsInt());
			}
		}
		// a bar that is being folded away is given less than its height, and keeps to it
		return View.MeasureSpec.getMode(heightSpec) == View.MeasureSpec.EXACTLY
				? Math.min(dp(BAR), View.MeasureSpec.getSize(heightSpec)) : dp(BAR);
	}

	private void dress(@NonNull View tab, boolean on) {
		LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) tab.getLayoutParams();
		int height = dp(on ? SHOWN : BEHIND);
		int gravity = hanging ? Gravity.TOP : Gravity.BOTTOM;
		if (lp.width != ViewGroup.LayoutParams.WRAP_CONTENT || lp.height != height || lp.weight != 0
				|| lp.rightMargin != dp(SLANT) || lp.leftMargin != 0 || lp.gravity != gravity) {
			lp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
			lp.height = height;
			lp.weight = 0;
			lp.gravity = gravity;
			lp.setMargins(0, 0, dp(SLANT), 0);
			lp.setMarginStart(0);
			lp.setMarginEnd(dp(SLANT));
			tab.setLayoutParams(lp);
		}
		tab.setMinimumWidth(0);
		if (tab instanceof com.google.android.material.tabs.TabLayout.TabView) {
			tab.setPadding(0, 0, 0, 0); // the room is that of our own view inside it
		}
		int ink = ChizuRoles.color(host.getContext(), on ? "tab_label" : "tab_dim");
		TextView text = tab.findViewById(android.R.id.text1);
		if (text != null) {
			text.setTextColor(ink);
			Typeface face = text.getTypeface();
			if (face == null || face.isBold() != on) {
				text.setTypeface(Typeface.create(face, on ? Typeface.BOLD : Typeface.NORMAL));
			}
		}
		ImageView icon = tab.findViewById(android.R.id.icon);
		if (icon != null) {
			icon.setImageTintList(ColorStateList.valueOf(ChizuRoles.color(host.getContext(), "tab_label")));
			icon.setAlpha(on ? 1f : 0.88f);
		}
	}

	/** While the row is wider than the screen it keeps a sideways swipe for itself. */
	@SuppressLint("ClickableViewAccessibility")
	public void touched(@NonNull MotionEvent e) {
		if (e.getActionMasked() == MotionEvent.ACTION_DOWN && host.getParent() != null
				&& (host.canScrollHorizontally(1) || host.canScrollHorizontally(-1))) {
			host.getParent().requestDisallowInterceptTouchEvent(true);
		}
	}

	/** Brings the shown tab into view, with a little of its neighbours. */
	public void reveal() {
		host.post(() -> {
			LinearLayout strip = strip();
			View tab = strip == null ? null : strip.getChildAt(shown.getAsInt());
			if (tab == null) {
				return;
			}
			int margin = dp(40);
			if (tab.getLeft() - margin < host.getScrollX()) {
				host.smoothScrollTo(Math.max(0, tab.getLeft() - margin), 0);
			} else if (tab.getRight() + margin > host.getScrollX() + host.getWidth()) {
				host.smoothScrollTo(tab.getRight() + margin - host.getWidth(), 0);
			}
		});
	}

	/** The outlines, over the drawn tabs; the canvas is that of the host's {@code dispatchDraw}. */
	public void draw(@NonNull Canvas canvas) {
		LinearLayout strip = strip();
		if (strip == null || host.getHeight() < dp(BAR)) {
			return;
		}
		Context c = host.getContext();
		int frame = ChizuRoles.color(c, "tab_frame");
		int ground = ChizuRoles.color(c, "tab_ground");
		float half = LINE * host.getResources().getDisplayMetrics().density / 2;
		float bar = host.getHeight();
		float base = bar - half;
		float far = Math.max(strip.getWidth(), host.getScrollX() + host.getWidth()) + bar;
		View on = strip.getChildAt(shown.getAsInt());
		paint.setStrokeWidth(2 * half);

		canvas.save();
		if (hanging) {
			canvas.scale(1, -1, 0, bar / 2);
		}
		paint.setColor(androidx.core.graphics.ColorUtils.blendARGB(ground, frame, 0.39f));
		canvas.save();
		canvas.clipRect(-bar, 0, far, bar);
		if (on != null) {
			around(on, bar, half, base, far);
			path.lineTo(far, 2 * bar);
			path.lineTo(-bar, 2 * bar);
			path.close();
			clipOut(canvas);
		}
		for (int i = 0; i < strip.getChildCount(); i++) {
			View tab = strip.getChildAt(i);
			if (tab != on) {
				float left = Math.max(tab.getLeft(), half); // the first tab's side stands inside the bar
				float top = bar - tab.getHeight() + half;
				round(left, base, left, top, tab.getRight(), top, tab.getRight() + dp(SLANT), base);
				canvas.drawPath(path, paint);
			}
		}
		canvas.restore();
		paint.setColor(frame);
		if (on != null) {
			around(on, bar, half, base, far);
		} else {
			round(-bar, base, far, base);
		}
		canvas.drawPath(path, paint);
		canvas.restore();

		if (host.canScrollHorizontally(-1)) {
			more(canvas, true, frame, ground);
		}
		if (host.canScrollHorizontally(1)) {
			more(canvas, false, frame, ground);
		}
	}

	@SuppressWarnings("deprecation")
	private void clipOut(@NonNull Canvas canvas) {
		canvas.clipPath(path, android.graphics.Region.Op.DIFFERENCE);
	}

	private void around(@NonNull View tab, float bar, float half, float base, float far) {
		float left = Math.max(tab.getLeft(), half);
		float top = bar - tab.getHeight() + half;
		round(-bar, base, left, base, left, top, tab.getRight(), top, tab.getRight() + dp(SLANT), base, far, base);
	}

	/** The line through these points, with round corners. */
	private void round(float... p) {
		float corner = dp(CORNER);
		path.reset();
		path.moveTo(p[0], p[1]);
		for (int i = 2; i < p.length; i += 2) {
			float dx = p[i] - p[i - 2];
			float dy = p[i + 1] - p[i - 1];
			float length = (float) Math.hypot(dx, dy);
			float part = length <= 2 * corner ? 0.5f : corner / length;
			if (i > 2) {
				path.quadTo(p[i - 2], p[i - 1], p[i - 2] + dx * part, p[i - 1] + dy * part);
			}
			if (i + 2 < p.length) {
				path.lineTo(p[i] - dx * part, p[i + 1] - dy * part);
			} else {
				path.lineTo(p[i], p[i + 1]);
			}
		}
	}

	/** ‹ or › on a strip that fades into the tabs: more of them are hidden at this end. */
	private void more(@NonNull Canvas canvas, boolean left, int ink, int ground) {
		float x = host.getScrollX() + (left ? 0 : host.getWidth() - dp(MARK));
		float height = dp(BEHIND) - dp(2);
		float top = hanging ? dp(2) : host.getHeight() - dp(BEHIND);
		int clear = ground & 0x00FFFFFF;
		int[] colors = left ? new int[] {ground, ground, clear} : new int[] {clear, ground, ground};
		fade.setShader(new LinearGradient(x, 0, x + dp(MARK), 0, colors, null, Shader.TileMode.CLAMP));
		canvas.drawRect(x, top, x + dp(MARK), top + height, fade);
		float middle = top + height / 2;
		float tip = left ? x + dp(8) : x + dp(MARK) - dp(8);
		float back = left ? tip + dp(6) : tip - dp(6);
		paint.setColor(ink);
		path.reset();
		path.moveTo(back, middle - dp(6));
		path.lineTo(tip, middle);
		path.lineTo(back, middle + dp(6));
		canvas.drawPath(path, paint);
	}
}
