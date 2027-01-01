package net.osmand.plus.chizu;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Process;
import android.os.SystemClock;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.pm.PackageInfoCompat;

import net.osmand.PlatformUtil;
import net.osmand.plus.BuildConfig;
import net.osmand.plus.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 白い熊 地図 5.6.0+014: the table of the “About this app” block (black-yellow skill, 2026-12-04). Package,
 * versions and times are read from what is installed and running; only author, origin and licence are written.
 */
final class ChizuAbout {

	static final String KEY = "about";
	/** “5.6.0+2026-11-22.20-56.g6b00e99f+014”: upstream's version, its commit's date, time and hash, our counter. */
	private static final Pattern PINNED =
			Pattern.compile("(.+?)\\+(\\d{4}-\\d\\d-\\d\\d)\\.(\\d\\d)-(\\d\\d)\\.g([0-9a-f]+)\\+\\d+");

	private ChizuAbout() {
	}

	@Nullable
	private static PackageInfo installed(@NonNull Context c) {
		try {
			return c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
		} catch (PackageManager.NameNotFoundException e) {
			PlatformUtil.getLog(ChizuAbout.class).error("own package not found", e);
			return null;
		}
	}

	/** The rows as they stand now: label → value. A value the app does not have leaves its row out. */
	@NonNull
	private static Map<Integer, String> rows(@NonNull Context c) {
		Map<Integer, String> rows = new LinkedHashMap<>();
		SimpleDateFormat stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
		PackageInfo info = installed(c);
		rows.put(R.string.chizu_about_package, c.getPackageName());
		if (info != null && info.versionName != null) {
			rows.put(R.string.chizu_about_version, info.versionName);
			rows.put(R.string.chizu_about_version_code, String.valueOf(PackageInfoCompat.getLongVersionCode(info)));
			Matcher m = PINNED.matcher(info.versionName);
			if (m.matches()) {
				rows.put(R.string.chizu_about_upstream_version, "OsmAnd " + m.group(1));
				rows.put(R.string.chizu_about_upstream_commit, c.getString(R.string.chizu_about_commit_of,
						m.group(5), m.group(2) + " " + m.group(3) + ":" + m.group(4)));
			}
		}
		rows.put(R.string.chizu_about_build, BuildConfig.FLAVOR + " · " + BuildConfig.BUILD_TYPE);
		if (info != null) {
			rows.put(R.string.chizu_about_first_installed, stamp.format(new Date(info.firstInstallTime)));
			rows.put(R.string.chizu_about_installed, stamp.format(new Date(info.lastUpdateTime)));
		}
		long running = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime();
		long minutes = running / 60_000;
		rows.put(R.string.chizu_about_running, stamp.format(new Date(System.currentTimeMillis() - running)) + " ("
				+ c.getString(R.string.chizu_about_span, minutes / 1440, minutes / 60 % 24, minutes % 60) + ")");
		rows.put(R.string.chizu_about_author, "白い熊");
		rows.put(R.string.chizu_about_based_on, c.getString(R.string.chizu_about_based_on_value));
		rows.put(R.string.chizu_about_licence, "GPL-3.0-or-later");
		return rows;
	}

	/** Labels in a column as wide as the widest of them, the values behind it, selectable. */
	@NonNull
	static LinearLayout table(@NonNull Context c, @Nullable Typeface font) {
		float d = c.getResources().getDisplayMetrics().density;
		LinearLayout table = new LinearLayout(c);
		table.setOrientation(LinearLayout.VERTICAL);
		Map<Integer, String> rows = rows(c);
		int widest = 0;
		TextView[] labels = new TextView[rows.size()];
		int i = 0;
		for (Integer id : rows.keySet()) {
			TextView label = new TextView(c);
			label.setText(id);
			label.setTextSize(13);
			label.setTextColor(ChizuRoles.color(c, "row_note"));
			label.setTypeface(font);
			label.measure(0, 0);
			widest = Math.max(widest, label.getMeasuredWidth());
			labels[i++] = label;
		}
		i = 0;
		for (String text : rows.values()) {
			LinearLayout row = new LinearLayout(c);
			row.setBaselineAligned(true);
			row.setPadding(0, Math.round(2 * d), 0, Math.round(2 * d));
			row.addView(labels[i++], new LinearLayout.LayoutParams(widest + Math.round(12 * d), ViewGroup.LayoutParams.WRAP_CONTENT));
			TextView value = new TextView(c);
			value.setText(text);
			value.setTextSize(14);
			value.setTextColor(ChizuRoles.color(c, "row_label"));
			value.setTypeface(font);
			value.setTextIsSelectable(true);
			row.addView(value, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			table.addView(row);
		}
		return table;
	}
}
