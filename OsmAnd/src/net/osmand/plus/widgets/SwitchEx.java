package net.osmand.plus.widgets;

import android.content.Context;
import android.util.AttributeSet;

@Deprecated
public class SwitchEx extends androidx.appcompat.widget.AppCompatToggleButton {

	public SwitchEx(Context context) {
		super(context);
	}

	public SwitchEx(Context context, AttributeSet attrs) {
		super(context, attrs);

		TextViewEx.parseAttributes(this, attrs, 0, 0);
	}

	/** 白い熊 地図 5.6.0+014: a pill; thick and bold when on. */
	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		net.osmand.plus.chizu.ChizuPills.stylePill(this, isChecked(), false);
	}

	@Override
	public void setChecked(boolean checked) {
		super.setChecked(checked);
		if (isAttachedToWindow()) {
			net.osmand.plus.chizu.ChizuPills.stylePill(this, checked, false);
		}
	}

	public SwitchEx(Context context, AttributeSet attrs, int defStyleAttr) {
		super(context, attrs, defStyleAttr);

		TextViewEx.parseAttributes(this, attrs, defStyleAttr, 0);
	}
}
