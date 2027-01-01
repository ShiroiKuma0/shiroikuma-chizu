package net.osmand.plus.chizu;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * 白い熊 地図 5.6.0+014: every switch of the app as the outlined pill with its dot (black-yellow skill,
 * “Switches”). {@link ChizuViewInflater} puts it in the place of each {@code SwitchCompat} and Material
 * switch of a layout; it is a {@link MaterialSwitch} because some of upstream's code asks for one.
 */
public class ChizuSwitch extends MaterialSwitch {

	private final boolean dressed;

	public ChizuSwitch(@NonNull Context context, @Nullable AttributeSet attrs) {
		super(context, attrs);
		setShowText(false);
		ChizuMenuPills.dressSwitch(this, false);
		dressed = true;
	}

	@Override
	public void setTrackTintList(@Nullable ColorStateList tint) {
		if (!dressed) {
			super.setTrackTintList(tint); // the switch has its own colours, settable on the UI page
		}
	}

	@Override
	public void setThumbTintList(@Nullable ColorStateList tint) {
		if (!dressed) {
			super.setThumbTintList(tint);
		}
	}
}
