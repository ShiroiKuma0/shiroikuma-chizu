package net.osmand.plus.chizu;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.tabs.TabLayout;

/**
 * 白い熊 地図 5.6.0+014: Material's tab widget in the house form. {@link ChizuViewInflater} puts it in the
 * place of every {@code TabLayout} of upstream's layouts, so its code and its pagers stay as they are.
 */
public class ChizuTabLayout extends TabLayout {

	private final ChizuTabs tabs;

	public ChizuTabLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
		super(context, attrs);
		tabs = new ChizuTabs(this, this::getSelectedTabPosition);
		tabs.setHanging(getTabIndicatorGravity() == INDICATOR_GRAVITY_TOP); // upstream's mark of a bottom bar
		super.setTabMode(MODE_SCROLLABLE);
		setSelectedTabIndicator(new Nothing());
		setBackgroundColor(ChizuRoles.color(context, "tab_ground"));
	}

	@Override
	public void setTabMode(int mode) {
		super.setTabMode(MODE_SCROLLABLE); // the tabs hug their labels
	}

	@NonNull
	@Override
	public Tab newTab() {
		Tab tab = super.newTab();
		tab.setCustomView(ChizuTabs.tab(getContext(), null));
		return tab;
	}

	@Override
	public void selectTab(@Nullable Tab tab, boolean updateIndicator) {
		super.selectTab(tab, updateIndicator);
		requestLayout();
		invalidate();
	}

	@Override
	protected void onMeasure(int widthSpec, int heightSpec) {
		if (tabs == null) {
			super.onMeasure(widthSpec, heightSpec);
			return;
		}
		int height = tabs.prepare(heightSpec);
		super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
	}

	@Override
	protected void dispatchDraw(@NonNull Canvas canvas) {
		super.dispatchDraw(canvas);
		tabs.draw(canvas);
	}

	@Override
	public boolean onInterceptTouchEvent(@NonNull MotionEvent e) {
		tabs.touched(e);
		return super.onInterceptTouchEvent(e);
	}

	@SuppressLint("ClickableViewAccessibility")
	@Override
	public boolean onTouchEvent(@NonNull MotionEvent e) {
		tabs.touched(e);
		return super.onTouchEvent(e);
	}

	/** In the place of the indicator: the line around the shown tab says which one it is. */
	private static final class Nothing extends Drawable {
		@Override
		public void draw(@NonNull Canvas canvas) {
		}

		@Override
		public void setAlpha(int alpha) {
		}

		@Override
		public void setColorFilter(@Nullable ColorFilter filter) {
		}

		@Override
		public int getOpacity() {
			return PixelFormat.TRANSPARENT;
		}
	}
}
