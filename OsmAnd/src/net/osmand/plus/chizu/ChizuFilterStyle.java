package net.osmand.plus.chizu;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.DisplayMetrics;
import android.util.TypedValue;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import net.osmand.plus.R;


/**
 * 白い熊 地図 5.6.0+016 (ported from 白い熊 読書): the colours and
 * measures of the filter look — the black-yellow skill's “Filters — one look for every list that
 * is narrowed”. Every one of them is a row of the UI page's section “Filters”, so
 * they travel in the export. The colours are roles of {@link ChizuRoles}; a measure is stored in
 * hundredths of its unit.
 */
public final class ChizuFilterStyle {
	private ChizuFilterStyle() {
	}

	public static final String FIELD_FRAME = "fl_field_frame";
	public static final String FIELD_TEXT = "fl_field_text";
	public static final String FIELD_HINT = "fl_field_hint";
	public static final String COUNT_FOUND = "fl_count_found";
	public static final String COUNT_TOTAL = "fl_count_total";
	public static final String BASE = "fl_base";
	public static final String CHIP_TEXT_COLOR = "fl_chip_text";
	public static final String BADGE_GROUND = "fl_badge_ground";
	public static final String BADGE_TEXT = "fl_badge_text";
	public static final String PANEL_FRAME = "fl_panel_frame";
	public static final String PANEL_GROUND = "fl_panel_ground";
	public static final String HELP = "fl_help";
	public static final String DROP_MARK = "fl_drop_mark";
	public static final String DARK_OUTLINE = "fl_dark_outline";
	public static final String GREEN = "fl_green";
	public static final String ORANGE = "fl_orange";
	public static final String BLUE = "fl_blue";
	public static final String LIGHT_BLUE = "fl_light_blue";
	public static final String ROSE = "fl_rose";

	/** A state's own colour darker than this (relative luminance) cannot be seen on the black ground. */
	private static final double DARK = 0.05;

	@ColorInt
	public static int color(@NonNull Context context, @NonNull String key) {
		return ChizuRoles.color(context, key);
	}

	public static boolean isDark(@ColorInt int color) {
		return androidx.core.graphics.ColorUtils.calculateLuminance(color | 0xFF000000) < DARK;
	}

	/** The colour itself, or the dim outline where it would vanish on the ground (a black group of favourites). */
	@ColorInt
	public static int ink(@NonNull Context context, @ColorInt int color) {
		return isDark(color) ? color(context, DARK_OUTLINE) : color;
	}

	// ---- measures ----

	public static final class Measure {
		/** The preference's key; the value is stored in hundredths of {@link #unit}. */
		@NonNull
		public final String key;
		@StringRes
		public final int labelRes;
		public final float def;
		public final float min;
		public final float max;
		public final float step;
		/** "dp", "sp" or "%". */
		@NonNull
		public final String unit;

		Measure(@NonNull String key, @StringRes int labelRes, float def, float min, float max, float step,
				@NonNull String unit) {
			this.key = key;
			this.labelRes = labelRes;
			this.def = def;
			this.min = min;
			this.max = max;
			this.step = step;
			this.unit = unit;
		}

	}

	public static final Measure FRAME_OFF = new Measure("fl_m_frame_off", R.string.chizu_fl_m_frame_off, 1.25f, 0.5f, 4f, 0.25f, "dp");
	public static final Measure FRAME_ON = new Measure("fl_m_frame_on", R.string.chizu_fl_m_frame_on, 3f, 1f, 6f, 0.25f, "dp");
	public static final Measure GLOW = new Measure("fl_m_glow", R.string.chizu_fl_m_glow, 5f, 0f, 12f, 0.5f, "dp");
	public static final Measure GLOW_STRENGTH = new Measure("fl_m_glow_strength", R.string.chizu_fl_m_glow_strength, 70f, 0f, 100f, 5f, "%");
	public static final Measure CHIP_HEIGHT = new Measure("fl_m_chip_height", R.string.chizu_fl_m_chip_height, 30f, 22f, 44f, 1f, "dp");
	public static final Measure CHIP_TEXT = new Measure("fl_m_chip_text", R.string.chizu_fl_m_chip_text, 13f, 9f, 20f, 0.5f, "sp");
	public static final Measure FIELD_HEIGHT = new Measure("fl_m_field_height", R.string.chizu_fl_m_field_height, 42f, 32f, 60f, 1f, "dp");
	public static final Measure FIELD_FRAME_W = new Measure("fl_m_field_frame", R.string.chizu_fl_m_field_frame, 1.25f, 0.5f, 4f, 0.25f, "dp");
	public static final Measure BAR_HEIGHT = new Measure("fl_m_bar_height", R.string.chizu_fl_m_bar_height, 5f, 2f, 14f, 0.5f, "dp");
	public static final Measure BAR_CHOSEN = new Measure("fl_m_bar_chosen", R.string.chizu_fl_m_bar_chosen, 9f, 3f, 20f, 0.5f, "dp");
	public static final Measure BAR_DIM = new Measure("fl_m_bar_dim", R.string.chizu_fl_m_bar_dim, 38f, 0f, 100f, 1f, "%");
	public static final Measure BAR_MIN = new Measure("fl_m_bar_min", R.string.chizu_fl_m_bar_min, 14f, 4f, 48f, 1f, "dp");
	public static final Measure ROUND_BUTTON = new Measure("fl_m_round_button", R.string.chizu_fl_m_round_button, 34f, 26f, 52f, 1f, "dp");
	public static final Measure BADGE = new Measure("fl_m_badge", R.string.chizu_fl_m_badge, 16f, 10f, 26f, 1f, "dp");
	public static final Measure PANEL_FRAME_W = new Measure("fl_m_panel_frame", R.string.chizu_fl_m_panel_frame, 1.25f, 0.5f, 4f, 0.25f, "dp");
	public static final Measure PANEL_RADIUS = new Measure("fl_m_panel_radius", R.string.chizu_fl_m_panel_radius, 14f, 0f, 32f, 1f, "dp");

	public static final Measure[] MEASURES = {
			FRAME_OFF, FRAME_ON, GLOW, GLOW_STRENGTH, CHIP_HEIGHT, CHIP_TEXT, FIELD_HEIGHT, FIELD_FRAME_W,
			BAR_HEIGHT, BAR_CHOSEN, BAR_DIM, BAR_MIN, ROUND_BUTTON, BADGE, PANEL_FRAME_W, PANEL_RADIUS,
	};

	public static float get(@NonNull Context context, @NonNull Measure m) {
		return prefs(context).getInt(m.key, Math.round(m.def * 100)) / 100f;
	}

	public static void set(@NonNull Context context, @NonNull Measure m, float value) {
		prefs(context).edit().putInt(m.key, Math.round(value * 100)).apply();
	}

	/** Every size back to its default, with “Reset filter sizes” on the UI page. */
	public static void resetMeasures(@NonNull Context context) {
		SharedPreferences.Editor e = prefs(context).edit();
		for (Measure m : MEASURES) {
			e.remove(m.key);
		}
		e.apply();
	}

	@NonNull
	private static SharedPreferences prefs(@NonNull Context context) {
		return context.getApplicationContext().getSharedPreferences(ChizuTheme.PREFS_NAME, Context.MODE_PRIVATE);
	}

	/** A measure in pixels ("dp" measures) — or in scaled pixels for "sp". */
	public static float px(@NonNull Context context, @NonNull Measure m) {
		DisplayMetrics dm = context.getResources().getDisplayMetrics();
		float v = get(context, m);
		if ("sp".equals(m.unit)) {
			return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, dm);
		}
		return v * dm.density;
	}

	/** {@code px} of a plain dp value — for spacing that is not a role. */
	public static int dp(@NonNull Context context, float dp) {
		return Math.round(dp * context.getResources().getDisplayMetrics().density);
	}

	/** The glow colour of an ink: the ink at the glow strength. */
	@ColorInt
	public static int glowOf(@NonNull Context context, @ColorInt int ink) {
		float strength = get(context, GLOW_STRENGTH) / 100f;
		int a = Math.round(android.graphics.Color.alpha(ink) * strength);
		return (ink & 0x00FFFFFF) | (a << 24);
	}

	/** An ink dimmed to the share bar's dim percentage. */
	@ColorInt
	public static int dimmed(@NonNull Context context, @ColorInt int ink) {
		float f = get(context, BAR_DIM) / 100f;
		int a = Math.round(android.graphics.Color.alpha(ink) * f);
		return (ink & 0x00FFFFFF) | (a << 24);
	}
}
