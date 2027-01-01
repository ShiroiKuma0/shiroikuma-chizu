package net.osmand.plus.chizu;

import android.content.Context;
import android.content.res.XmlResourceParser;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import net.osmand.PlatformUtil;
import net.osmand.plus.R;
import net.osmand.plus.helpers.SupportedLocale;

import org.xmlpull.v1.XmlPullParser;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 白い熊 地図 5.6.0+014: the languages of the “App language” section and the dialog that lists them
 * (black-yellow skill, settled 2026-11-27). 日本語 and English stand on top as two pills that never scroll;
 * under them one framed box scrolls by itself, with “System default” first and the rest by their own names.
 * The list is {@code res/xml/locales_config.xml}, which the system's per-app language screen follows too.
 */
public final class ChizuLanguage {

	private static final org.apache.commons.logging.Log LOG = PlatformUtil.getLog(ChizuLanguage.class);
	private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";
	private static final int PINNED = 2;

	/** The main country of a language declared without one. Portuguese is Portugal's (白い熊, 2026-11-27). */
	private static final Map<String, String> COUNTRY = new HashMap<>();
	/** One image per country, named by its resource; a language without a sensible country has the globe. */
	private static final Map<String, Integer> FLAGS = new HashMap<>();

	private static void main(@NonNull String country, int flag, @NonNull String... languages) {
		FLAGS.put(country, flag);
		for (String language : languages) {
			COUNTRY.put(language, country);
		}
	}

	static {
		main("JP", R.drawable.sk_flag_jp, "ja");
		main("US", R.drawable.sk_flag_us, "en");
		main("EG", R.drawable.sk_flag_eg, "ar");
		main("ES", R.drawable.sk_flag_es, "es", "ca", "eu");
		main("CZ", R.drawable.sk_flag_cz, "cs");
		main("DK", R.drawable.sk_flag_dk, "da");
		main("DE", R.drawable.sk_flag_de, "de");
		main("GR", R.drawable.sk_flag_gr, "el");
		main("EE", R.drawable.sk_flag_ee, "et");
		main("IR", R.drawable.sk_flag_ir, "fa");
		main("FR", R.drawable.sk_flag_fr, "fr");
		main("IE", R.drawable.sk_flag_ie, "ga");
		main("IL", R.drawable.sk_flag_il, "he", "iw");
		main("HU", R.drawable.sk_flag_hu, "hu");
		main("ID", R.drawable.sk_flag_id, "id", "in");
		main("IS", R.drawable.sk_flag_is, "is");
		main("IT", R.drawable.sk_flag_it, "it", "sc");
		main("NO", R.drawable.sk_flag_no, "nb");
		main("NL", R.drawable.sk_flag_nl, "nl");
		main("PL", R.drawable.sk_flag_pl, "pl");
		main("PT", R.drawable.sk_flag_pt, "pt");
		main("RO", R.drawable.sk_flag_ro, "ro");
		main("RU", R.drawable.sk_flag_ru, "ru");
		main("SK", R.drawable.sk_flag_sk, "sk");
		main("RS", R.drawable.sk_flag_rs, "sr");
		main("SE", R.drawable.sk_flag_se, "sv");
		main("IN", R.drawable.sk_flag_in, "ta");
		main("TR", R.drawable.sk_flag_tr, "tr");
		main("UA", R.drawable.sk_flag_ua, "uk");
		main("VN", R.drawable.sk_flag_vn, "vi");
		main("HK", R.drawable.sk_flag_hk, "yue");
		main("CN", R.drawable.sk_flag_cn, "zh");
		main("TW", R.drawable.sk_flag_tw);
	}

	/** One line of the dialog. {@code stored} is what the setting keeps: OsmAnd's own form of the tag. */
	private static final class Entry {
		final String stored;
		final String name;
		final String country;
		final String shownTag;
		final int flag;

		Entry(@NonNull String stored, @NonNull String name, @NonNull String country, @NonNull String shownTag, int flag) {
			this.stored = stored;
			this.name = name;
			this.country = country;
			this.shownTag = shownTag;
			this.flag = flag;
		}
	}

	public interface Listener {
		/** @param stored the tag for {@code PREFERRED_LOCALE}; empty for the system's language */
		void onPicked(@NonNull String stored);
	}

	private ChizuLanguage() {
	}

	/** The declared tags, in the order of the file. */
	@NonNull
	private static List<String> offered(@NonNull Context c) {
		List<String> tags = new ArrayList<>();
		try (XmlResourceParser parser = c.getResources().getXml(R.xml.locales_config)) {
			while (parser.next() != XmlPullParser.END_DOCUMENT) {
				if (parser.getEventType() == XmlPullParser.START_TAG && "locale".equals(parser.getName())) {
					String tag = parser.getAttributeValue(ANDROID_NS, "name");
					if (tag != null) {
						tags.add(tag);
					}
				}
			}
		} catch (Exception e) {
			LOG.error("the list of languages could not be read", e);
		}
		return tags;
	}

	@NonNull
	private static Entry entry(@NonNull String tag) {
		Locale parsed = SupportedLocale.parseLocale(tag);
		Locale locale = parsed == null ? Locale.forLanguageTag(tag.replace('_', '-').replace('+', '-')) : parsed;
		String name = locale.getDisplayLanguage(locale);
		name = name.isEmpty() ? tag : name.substring(0, 1).toUpperCase(locale) + name.substring(1);
		String country = locale.getCountry();
		if (country.isEmpty()) {
			String main = COUNTRY.get(locale.getLanguage());
			country = main == null ? "" : main;
		}
		Locale full = country.isEmpty() ? locale : new Locale.Builder().setLocale(locale).setRegion(country).build();
		Integer flag = FLAGS.get(country);
		return new Entry(SupportedLocale.normalizeToOsmandLegacy(locale.toLanguageTag()), name,
				country.isEmpty() ? "" : full.getDisplayCountry(locale), full.toLanguageTag(),
				flag == null ? R.drawable.sk_flag_globe : flag);
	}

	/** The language in force in its own words, with its tag; “System default” for none. */
	@NonNull
	public static String currentName(@NonNull Context c, @Nullable String stored) {
		if (stored == null || stored.isEmpty()) {
			return c.getString(R.string.chizu_lang_system);
		}
		Entry e = entry(stored);
		return e.name + " (" + e.shownTag + ")";
	}

	/** Every listed language in its own words: what the page's search finds the row by. */
	@NonNull
	static String allNames(@NonNull Context c) {
		StringBuilder names = new StringBuilder();
		for (String tag : offered(c)) {
			Entry e = entry(tag);
			names.append(names.length() == 0 ? "" : ", ").append(e.name).append(" ").append(e.shownTag);
		}
		return names.toString();
	}

	public static void show(@NonNull Context c, @Nullable String stored, @Nullable Typeface font, @NonNull Listener listener) {
		String current = stored == null ? "" : stored;
		List<Entry> pinned = new ArrayList<>();
		List<Entry> boxed = new ArrayList<>();
		boolean listed = current.isEmpty();
		for (String tag : offered(c)) {
			Entry e = entry(tag);
			(pinned.size() < PINNED ? pinned : boxed).add(e);
			listed |= e.stored.equals(current);
		}
		if (!listed) {
			// chosen earlier and no longer listed: it stays in force and is shown as what it is
			Entry kept = entry(current);
			boxed.add(new Entry(current, kept.name, kept.country, kept.shownTag, kept.flag));
		}
		Collator collator = Collator.getInstance(Locale.ROOT);
		boxed.sort((x, y) -> {
			int byName = collator.compare(x.name, y.name);
			return byName != 0 ? byName : x.shownTag.compareTo(y.shownTag);
		});
		boxed.add(0, new Entry("", c.getString(R.string.chizu_lang_system), "", "", R.drawable.sk_flag_globe));

		AlertDialog[] dialog = new AlertDialog[1];
		Listener pick = tag -> {
			dialog[0].dismiss();
			listener.onPicked(tag);
		};
		LinearLayout content = new LinearLayout(c);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 4));
		for (Entry e : pinned) {
			LinearLayout.LayoutParams lp = wide();
			lp.bottomMargin = dp(c, 6);
			content.addView(line(c, e, e.stored.equals(current), true, font, pick), lp);
		}

		LinearLayout list = new LinearLayout(c);
		list.setOrientation(LinearLayout.VERTICAL);
		View currentRow = null;
		boolean afterCurrent = true; // no hairline above the first row, nor beside the current one
		for (Entry e : boxed) {
			boolean on = e.stored.equals(current);
			if (!on && !afterCurrent) {
				View hairline = new View(c);
				hairline.setBackgroundColor(ChizuRoles.color(c, "dialog_line"));
				LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
				lp.setMarginStart(dp(c, 14));
				lp.setMarginEnd(dp(c, 14));
				list.addView(hairline, lp);
			}
			View row = line(c, e, on, false, font, pick);
			list.addView(row, wide());
			if (on) {
				currentRow = row;
			}
			afterCurrent = on;
		}
		ScrollView scroller = new ScrollView(c);
		scroller.setScrollbarFadingEnabled(false);
		scroller.addView(list);
		FrameLayout box = new FrameLayout(c);
		GradientDrawable frame = new GradientDrawable();
		frame.setColor(Color.TRANSPARENT);
		frame.setCornerRadius(dp(c, 14));
		frame.setStroke(Math.max(1, dp(c, ChizuPills.REGULAR_DP)), ChizuRoles.color(c, "dialog_frame"));
		box.setBackground(frame);
		box.setPadding(dp(c, 5), dp(c, 5), dp(c, 5), dp(c, 5));
		box.addView(scroller);
		LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		boxParams.topMargin = dp(c, 4);
		content.addView(box, boxParams);

		Drawable globe = androidx.appcompat.content.res.AppCompatResources.getDrawable(c, R.drawable.ic_action_map_language);
		if (globe != null) {
			globe = globe.mutate();
			globe.setTint(ChizuTheme.getColor(c, ChizuTheme.Slot.SECTION_WORDS));
		}
		dialog[0] = new AlertDialog.Builder(c)
				.setTitle(R.string.chizu_section_language)
				.setIcon(globe)
				.setView(content)
				.setNegativeButton(R.string.shared_string_cancel, null)
				.show();
		ChizuPills.styleDialog(dialog[0]);
		if (currentRow != null) {
			View row = currentRow;
			scroller.post(() -> scroller.scrollTo(0, Math.max(0, row.getTop() - dp(c, 60))));
		}
	}

	@NonNull
	private static LinearLayout.LayoutParams wide() {
		return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
	}

	/** One language: the mark, the flag, the name over its country, the tag in a column at the right. */
	@NonNull
	private static View line(@NonNull Context c, @NonNull Entry e, boolean on, boolean pill, @Nullable Typeface font,
			@NonNull Listener pick) {
		int note = ChizuRoles.color(c, "dialog_note");
		Typeface face = font == null ? Typeface.DEFAULT : font;
		LinearLayout row = new LinearLayout(c);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); // the tag column is at the right for every language
		int frame = ChizuRoles.color(c, "pill_frame");
		row.setBackground(on || pill
				? ChizuPills.drawable(c, frame, ChizuRoles.color(c, "pill_ground"), on)
				: ChizuPills.pressed(c, frame));
		row.setPadding(dp(c, 14), dp(c, 7), dp(c, 16), dp(c, 7));

		View mark = new View(c);
		mark.setBackground(mark(c, on));
		LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22));
		markParams.rightMargin = dp(c, 12);
		row.addView(mark, markParams);

		ImageView flag = new ImageView(c);
		flag.setImageResource(e.flag);
		flag.setScaleType(ImageView.ScaleType.FIT_CENTER);
		LinearLayout.LayoutParams flagParams = new LinearLayout.LayoutParams(dp(c, 28), dp(c, 26));
		flagParams.rightMargin = dp(c, 12);
		row.addView(flag, flagParams);

		LinearLayout words = new LinearLayout(c);
		words.setOrientation(LinearLayout.VERTICAL);
		words.addView(text(c, e.name, 16, ChizuRoles.color(c, "dialog_text"),
				Typeface.create(face, on ? Typeface.BOLD : Typeface.NORMAL)));
		if (!e.country.isEmpty()) {
			words.addView(text(c, e.country, 12, note, face));
		}
		row.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		if (!e.shownTag.isEmpty()) {
			TextView tag = text(c, e.shownTag, 13, note, Typeface.MONOSPACE); // a tag is an identifier: monospace by the skill
			tag.setPadding(dp(c, 10), 0, 0, 0);
			row.addView(tag);
		}
		row.setSelected(on);
		row.setOnClickListener(v -> pick.onPicked(e.stored));
		return row;
	}

	@NonNull
	private static TextView text(@NonNull Context c, @NonNull String s, int sp, int color, @NonNull Typeface face) {
		TextView t = new TextView(c);
		t.setText(s);
		t.setTextSize(sp);
		t.setTextColor(color);
		t.setTypeface(face);
		t.setTextDirection(View.TEXT_DIRECTION_LTR);
		return t;
	}

	/** The selection mark: a ring, with a dot in it on the chosen line. */
	@NonNull
	static Drawable mark(@NonNull Context c, boolean on) {
		int color = ChizuRoles.color(c, on ? "mark_on" : "mark_off");
		GradientDrawable ring = new GradientDrawable();
		ring.setShape(GradientDrawable.OVAL);
		ring.setColor(Color.TRANSPARENT);
		ring.setStroke(dp(c, 2), color);
		if (!on) {
			return ring;
		}
		GradientDrawable dot = new GradientDrawable();
		dot.setShape(GradientDrawable.OVAL);
		dot.setColor(color);
		LayerDrawable both = new LayerDrawable(new Drawable[] {ring, dot});
		int inset = dp(c, 6);
		both.setLayerInset(1, inset, inset, inset, inset);
		return both;
	}

	private static int dp(@NonNull Context c, float value) {
		return Math.round(value * c.getResources().getDisplayMetrics().density);
	}
}
