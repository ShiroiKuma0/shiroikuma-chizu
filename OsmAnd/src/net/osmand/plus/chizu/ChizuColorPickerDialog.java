package net.osmand.plus.chizu;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import net.osmand.plus.R;

import java.util.List;
import java.util.Locale;

/**
 * shiroikuma fork: RGBA color picker — four 0..255 sliders (R, G, B, A) with a live
 * old/new preview, a hex field and one-click swatches. 5.6.0+018: the colours used last, then the fixed
 * ones; the hex value can be typed; and where a thing is coloured, it stands above, as it will look.
 */
public class ChizuColorPickerDialog {

	public interface Callback {
		void onColorPicked(@ColorInt int color);

		default void onReset() {
		}
	}

	/** What is coloured, drawn in a colour. */
	public interface Preview {
		@NonNull
		View in(@ColorInt int color);
	}

	private static final String[] CHANNELS = {"R", "G", "B", "A"};

	private final int[] values = new int[4];
	private final SeekBar[] seekBars = new SeekBar[4];
	private final TextView[] valueViews = new TextView[4];
	private View newColorView;
	private EditText hexView;
	private FrameLayout previewHolder;
	@Nullable
	private Preview preview;
	private boolean following; // the controls follow each other: none answers while it is set

	public static void show(@NonNull Activity activity, @ColorInt int initialColor,
			boolean allowReset, @NonNull Callback callback) {
		show(activity, initialColor, allowReset, null, callback);
	}

	public static void show(@NonNull Activity activity, @ColorInt int initialColor,
			boolean allowReset, @Nullable Preview preview, @NonNull Callback callback) {
		ChizuColorPickerDialog picker = new ChizuColorPickerDialog();
		picker.preview = preview;
		picker.showInternal(activity, initialColor, allowReset, callback);
	}

	private void showInternal(@NonNull Activity activity, @ColorInt int initialColor,
			boolean allowReset, @NonNull Callback callback) {
		LayoutInflater inflater = LayoutInflater.from(activity);
		View view = inflater.inflate(R.layout.chizu_dialog_color_picker, null);

		int text = ChizuTheme.getColor(activity, ChizuTheme.Slot.TEXT);
		int background = ChizuTheme.getColor(activity, ChizuTheme.Slot.CARD_BACKGROUND);
		int divider = ChizuTheme.getColor(activity, ChizuTheme.Slot.DIVIDER);
		view.setFocusableInTouchMode(true); // the hex field does not open the keyboard by itself

		values[0] = Color.red(initialColor);
		values[1] = Color.green(initialColor);
		values[2] = Color.blue(initialColor);
		values[3] = Color.alpha(initialColor);

		View oldColorView = view.findViewById(R.id.chizu_old_color);
		newColorView = view.findViewById(R.id.chizu_new_color);
		hexView = view.findViewById(R.id.chizu_hex_value);
		hexView.setTextColor(text);
		setSwatchBackground(oldColorView, initialColor, divider);

		// prior-selected colors, one-click
		LinearLayout recentRow = view.findViewById(R.id.chizu_recent_row);
		List<Integer> recent = new java.util.ArrayList<>(ChizuTheme.getRecentColors(activity));
		for (int color : ChizuSharePill.Companion.getCOLORS()) {
			if (!recent.contains(color)) {
				recent.add(color);
			}
		}
		float density = activity.getResources().getDisplayMetrics().density;
		int box = (int) (32 * density);
		int gap = (int) (6 * density);
		ChizuFlow swatches = new ChizuFlow(activity);
		swatches.setChildSpacing(gap);
		swatches.setLineSpacing(gap);
		recentRow.addView(swatches, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		for (int color : recent) {
			View swatch = new View(activity);
			swatch.setLayoutParams(new ViewGroup.LayoutParams(box, box));
			setSwatchBackground(swatch, color, divider);
			swatch.setOnClickListener(v -> applyColor(color));
			swatches.addView(swatch);
		}

		// R / G / B / A sliders
		LinearLayout slidersHolder = view.findViewById(R.id.chizu_sliders_holder);
		for (int i = 0; i < 4; i++) {
			int channel = i;
			LinearLayout row = new LinearLayout(activity);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(android.view.Gravity.CENTER_VERTICAL);
			row.setPadding(0, (int) (2 * density), 0, (int) (2 * density));

			TextView label = new TextView(activity);
			label.setText(CHANNELS[i]);
			label.setTextColor(text);
			label.setTextSize(14);
			label.setMinWidth((int) (20 * density));
			row.addView(label);

			SeekBar seekBar = new SeekBar(activity);
			seekBar.setMax(255);
			seekBar.setProgress(values[i]);
			LinearLayout.LayoutParams seekParams =
					new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
			seekBar.setLayoutParams(seekParams);
			ChizuPills.styleSlider(seekBar);
			seekBars[i] = seekBar;
			row.addView(seekBar);

			TextView value = new TextView(activity);
			value.setText(String.valueOf(values[i]));
			value.setTextColor(text);
			value.setTextSize(14);
			value.setMinWidth((int) (36 * density));
			value.setGravity(android.view.Gravity.END);
			valueViews[i] = value;
			row.addView(value);

			seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
				@Override
				public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
					values[channel] = progress;
					valueViews[channel].setText(String.valueOf(progress));
					if (!following) {
						updatePreview(divider, false);
					}
				}

				@Override
				public void onStartTrackingTouch(SeekBar bar) {
				}

				@Override
				public void onStopTrackingTouch(SeekBar bar) {
				}
			});
			slidersHolder.addView(row);
		}
		strokeColor = divider;
		hexView.addTextChangedListener(new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s, int start, int count, int after) {
			}

			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
			}

			@Override
			public void afterTextChanged(Editable s) {
				Integer typed = following ? null : parse(s.toString());
				if (typed != null) { // half a code is no colour yet: the last whole one stays
					follow(typed, true);
				}
			}
		});
		// What is coloured stays in sight while the rest scrolls.
		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(background);
		previewHolder = new FrameLayout(activity);
		previewHolder.setPadding((int) (16 * density), (int) (10 * density), (int) (16 * density), 0);
		previewHolder.setVisibility(preview == null ? View.GONE : View.VISIBLE);
		root.addView(previewHolder);
		ScrollView scroll = new ScrollView(activity);
		scroll.addView(view);
		root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		updatePreview(divider, false);

		AlertDialog.Builder builder = new AlertDialog.Builder(activity)
				.setView(root)
				.setPositiveButton(android.R.string.ok, (dialog, which) -> {
					int picked = currentColor();
					ChizuTheme.addRecentColor(activity, picked);
					callback.onColorPicked(picked);
				})
				.setNegativeButton(android.R.string.cancel, null);
		if (allowReset) {
			builder.setNeutralButton(R.string.chizu_default, (dialog, which) -> callback.onReset());
		}
		AlertDialog dialog = builder.create();
		dialog.show();
		if (dialog.getWindow() != null) {
			dialog.getWindow().setBackgroundDrawable(swatchDrawable(background, divider, 8));
		}
		ChizuPills.styleDialog(dialog); // 白い熊 地図 +067: OK the main pill, Cancel / Default regular
	}

	@ColorInt
	private int currentColor() {
		return Color.argb(values[3], values[0], values[1], values[2]);
	}

	private int strokeColor;

	private void applyColor(@ColorInt int color) {
		follow(color, false);
	}

	@Nullable
	private static Integer parse(@NonNull String text) {
		String code = text.trim();
		code = code.startsWith("#") ? code.substring(1) : code;
		if (!code.matches("[0-9A-Fa-f]{6}|[0-9A-Fa-f]{8}")) {
			return null;
		}
		return Color.parseColor("#" + code);
	}

	private void follow(@ColorInt int color, boolean typed) {
		following = true;
		values[0] = Color.red(color);
		values[1] = Color.green(color);
		values[2] = Color.blue(color);
		values[3] = Color.alpha(color);
		for (int i = 0; i < 4; i++) {
			seekBars[i].setProgress(values[i]);
			valueViews[i].setText(String.valueOf(values[i]));
		}
		following = false;
		updatePreview(strokeColor, typed);
	}

	private void updatePreview(int strokeColor, boolean typed) {
		int color = currentColor();
		setSwatchBackground(newColorView, color, strokeColor);
		if (!typed) { // not under the hand that is typing
			following = true;
			hexView.setText(String.format(Locale.US, "#%08X", color));
			following = false;
		}
		if (preview != null) {
			previewHolder.removeAllViews();
			previewHolder.addView(preview.in(color), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		}
	}

	private static void setSwatchBackground(@NonNull View view, @ColorInt int color, @ColorInt int stroke) {
		view.setBackground(swatchDrawable(color, stroke, 4));
	}

	@NonNull
	private static GradientDrawable swatchDrawable(@ColorInt int fill, @ColorInt int stroke, int radiusDp) {
		GradientDrawable drawable = new GradientDrawable();
		drawable.setColor(fill);
		float density = android.content.res.Resources.getSystem().getDisplayMetrics().density;
		drawable.setStroke(Math.max(1, (int) density), stroke);
		drawable.setCornerRadius(radiusDp * density);
		return drawable;
	}
}
