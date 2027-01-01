package net.osmand.plus.chizu;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import net.osmand.plus.R;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 白い熊 地図 5.6.0+014: what the search field of the UI page looks through (black-yellow skill, “Search”).
 * The index is written, not gathered: a folded section has no rows to read. Rows made from tables — the
 * colour roles, the diagnostics groups, the driving speeds — come from those tables; every other row is
 * listed here by its strings, so <b>a row added to the page is added here in the same change</b>
 * ({@code tools/chizu/check_search.py} compares the two).
 * <p>
 * The fork's strings exist in English and Japanese; both are searched, whatever language is set.
 */
final class ChizuSearch {

	private interface Text {
		@NonNull
		String in(@NonNull Resources r);
	}

	/** One item of the page. {@code label} is the text its row carries, {@code more} what else finds it. */
	static final class Item {
		final String section;
		final String group; // a folding group inside the section, or null
		private final Text label;
		private final Text[] more;
		private final int rank;

		private Item(@NonNull String section, @Nullable String group, int rank, @NonNull Text label, @NonNull Text... more) {
			this.section = section;
			this.group = group;
			this.rank = rank;
			this.label = label;
			this.more = more;
		}

		boolean isHeading() {
			return rank == 0;
		}

		/** The row's text in this language, up to where a value is filled in. */
		@NonNull
		String label(@NonNull Resources r) {
			String text = label.in(r);
			int value = text.indexOf('%');
			return value > 0 ? text.substring(0, value).trim() : text;
		}
	}

	/** An item found, and the text it was found by when that is not the label on the screen. */
	static final class Hit {
		final Item item;
		final String foundIn;
		private final int order;

		Hit(@NonNull Item item, @Nullable String foundIn, int order) {
			this.item = item;
			this.foundIn = foundIn;
			this.order = order;
		}
	}

	/** The hand-written rows: section, label, then the explanation and the note that go with it. */
	private static final Object[][] ROWS = {
			{"language", R.string.chizu_lang_row, R.string.chizu_lang_row_descr, R.string.chizu_lang_system},
			{"language", R.string.chizu_pills_japanese, R.string.chizu_pills_japanese_descr},
			{"exim", R.string.chizu_exim_dir_label},
			{"exim", R.string.chizu_exim_open, R.string.chizu_exim_open_descr},
			{"exim", R.string.chizu_automation, R.string.chizu_automation_descr},
			{"exim", R.string.chizu_automation_require_token, R.string.chizu_automation_require_token_descr},
			{"exim", R.string.chizu_automation_token, R.string.chizu_automation_regenerate},
			{"fonts", R.string.chizu_font_family, R.string.chizu_font_system_default, R.string.chizu_font_monospace, R.string.chizu_font_serif},
			{"fonts", R.string.chizu_font_weight, R.string.chizu_weight_default},
			{"fonts", R.string.chizu_map_text_size},
			{"files", R.string.chizu_files_access, R.string.chizu_files_access_on, R.string.chizu_files_access_off},
			{"files", R.string.chizu_tag_list, R.string.chizu_tag_list_note, R.string.chizu_tag_list_none, R.string.chizu_tag_list_clear},
			{"mapbuttons", R.string.chizu_map_button_size},
			{"mapbuttons", R.string.chizu_map_button_roundness},
			{"mapbuttons", R.string.chizu_map_button_opacity},
			{"car", R.string.chizu_car_tilt, R.string.chizu_car_tilt_note},
			{"wifi", R.string.chizu_wifi_on, R.string.chizu_wifi_on_descr},
			{"wifi", R.string.chizu_wifi_in_car, R.string.chizu_wifi_in_car_descr},
			{"wifi", R.string.chizu_wifi_coverage, R.string.chizu_wifi_coverage_descr},
			{"wifi", R.string.chizu_wifi_forget_all, R.string.chizu_wifi_forget_all_descr},
			{"gnss", R.string.chizu_gnss_finish, R.string.chizu_gnss_finish_descr},
			{"gnss", R.string.chizu_gnss_fresh, R.string.chizu_gnss_fresh_descr},
			{"gnss", R.string.chizu_gnss_open_permissions, R.string.chizu_gnss_open_permissions_descr},
			{"gnss", R.string.chizu_wifi_scan_limit_on, R.string.chizu_wifi_scan_limit_off, R.string.chizu_wifi_scan_limit_descr},
			{"traffic", R.string.chizu_traffic_enabled, R.string.chizu_traffic_enabled_descr},
			{"traffic", R.string.chizu_traffic_chooser, R.string.chizu_traffic_chooser_descr},
			{"traffic", R.string.chizu_traffic_interval},
			{"traffic", R.string.chizu_traffic_min_saving},
			{"traffic", R.string.chizu_traffic_long_yellow},
			{"traffic", R.string.chizu_traffic_chosen_delay, R.string.chizu_traffic_chosen_delay_descr},
			{"traffic", R.string.chizu_shimmer, R.string.chizu_shimmer_descr},
			{"traffic", R.string.chizu_shimmer_loop},
			{"traffic", R.string.chizu_shimmer_band},
			{"traffic", R.string.chizu_shimmer_length},
			{"traffic", R.string.chizu_shimmer_sparkles},
			{"traffic", R.string.chizu_shimmer_sparkle_size},
			{"speeds", R.string.chizu_speeds_enabled, R.string.chizu_speeds_enabled_descr},
			{"speeds", R.string.chizu_speeds_slowest},
			{"speeds", R.string.chizu_speeds_unknown},
			{"speeds", R.string.chizu_speeds_traffic_light, R.string.chizu_speeds_extra_note},
			{"speeds", R.string.chizu_speeds_turn, R.string.chizu_speeds_extra_note},
			{"speeds", R.string.chizu_speeds_eta_follows, R.string.chizu_speeds_eta_follows_descr},
			{"speeds", R.string.chizu_speeds_eta_minutes},
			{"voice", R.string.chizu_voice_prerender, R.string.chizu_voice_prerender_descr},
			{"diag", R.string.chizu_diag_keep, R.string.chizu_diag_keep_note},
			{"diag", R.string.chizu_diag_export, R.string.chizu_diag_export_descr},
			{"diag", R.string.chizu_diag_share, R.string.chizu_diag_share_descr},
			{"diag", R.string.chizu_diag_purge, R.string.chizu_diag_purge_descr},
			{"maint", R.string.chizu_reset_all, R.string.chizu_reset_all_confirm},
			{"maint", R.string.chizu_reset_colors, R.string.chizu_reset_colors_descr},
			{"maint", R.string.chizu_reset_order, R.string.chizu_reset_order_descr},
			{"maint", R.string.chizu_fl_reset_order, R.string.chizu_fl_reset_order_descr},
			{"filters", R.string.chizu_fl_m_frame_off},
			{"filters", R.string.chizu_fl_m_frame_on},
			{"filters", R.string.chizu_fl_m_glow},
			{"filters", R.string.chizu_fl_m_glow_strength},
			{"filters", R.string.chizu_fl_m_chip_height},
			{"filters", R.string.chizu_fl_m_chip_text},
			{"filters", R.string.chizu_fl_m_field_height},
			{"filters", R.string.chizu_fl_m_field_frame},
			{"filters", R.string.chizu_fl_m_bar_height},
			{"filters", R.string.chizu_fl_m_bar_chosen},
			{"filters", R.string.chizu_fl_m_bar_dim},
			{"filters", R.string.chizu_fl_m_bar_min},
			{"filters", R.string.chizu_fl_m_round_button},
			{"filters", R.string.chizu_fl_m_badge},
			{"filters", R.string.chizu_fl_m_panel_frame},
			{"filters", R.string.chizu_fl_m_panel_radius},
			{"filters", R.string.chizu_fl_reset_sizes, R.string.chizu_fl_reset_sizes_descr},
	};

	/** The foundation colours, by the section that shows them; the rest are in “Foundation”. */
	@NonNull
	private static String sectionOf(@NonNull ChizuTheme.Slot slot) {
		switch (slot) {
			case TOOLBAR_BACKGROUND:
				return "topbar";
			case MAP_BUTTON_BACKGROUND:
			case MAP_BUTTON_ICON:
				return "mapbuttons";
			default:
				return "foundation";
		}
	}

	private static List<Resources> languages; // English and Japanese: every language the fork's strings have

	private final List<Item> items = new ArrayList<>();

	/** @param sections the sections in the order of the page, each with its heading */
	ChizuSearch(@NonNull Context c, @NonNull Map<String, Integer> sections) {
		String languageNames = ChizuLanguage.allNames(c);
		for (Map.Entry<String, Integer> s : sections.entrySet()) {
			String key = s.getKey();
			items.add(new Item(key, null, 0, string(s.getValue())));
			for (ChizuTheme.Slot slot : ChizuTheme.Slot.values()) {
				if (key.equals(sectionOf(slot))) {
					items.add(new Item(key, null, 1, string(slot.labelRes)));
				}
			}
			for (Object[] row : ROWS) {
				if (key.equals(row[0])) {
					List<Text> more = new ArrayList<>();
					for (int i = 2; i < row.length; i++) {
						more.add(string((Integer) row[i]));
					}
					if (row[1].equals(R.string.chizu_lang_row)) {
						more.add(r -> languageNames);
					}
					items.add(new Item(key, null, 1, string((Integer) row[1]), more.toArray(new Text[0])));
				}
			}
			for (ChizuRoles.Role role : ChizuRoles.inSection("topbar".equals(key) ? "bars" : key)) {
				items.add(new Item(key, null, 1, string(role.labelRes)));
			}
			if ("diag".equals(key)) {
				for (ChizuDiag.Group g : ChizuDiag.Group.values()) {
					items.add(new Item(key, null, 1, string(g.titleRes), string(g.descrRes)));
				}
			}
			if ("speeds".equals(key)) {
				String group = null;
				for (ChizuSpeeds.Row row : ChizuSpeeds.ROWS) {
					if (!row.group.equals(group)) {
						group = row.group;
						items.add(new Item(key, null, 1, string(ChizuSpeeds.groupRes(group))));
					}
					int groupRes = ChizuSpeeds.groupRes(row.group);
					items.add(new Item(key, row.group, 1, row::label, r -> r.getString(groupRes) + " " + row.label(r)));
				}
			}
		}
	}

	@NonNull
	private static Text string(int id) {
		return r -> r.getString(id);
	}

	/** Built once and kept; the first call comes from a thread of its own. */
	@NonNull
	static synchronized List<Resources> languages(@NonNull Context c) {
		if (languages == null) {
			List<Resources> all = new ArrayList<>();
			for (Locale locale : new Locale[] {Locale.ENGLISH, Locale.JAPANESE}) {
				Configuration conf = new Configuration(c.getResources().getConfiguration());
				conf.setLocale(locale);
				all.add(c.getApplicationContext().createConfigurationContext(conf).getResources());
			}
			languages = all;
		}
		return languages;
	}

	/** Case and Latin accents do not count. Only those accents go: が must not become か. */
	@NonNull
	static String fold(@NonNull String s) {
		String plain = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("[\\u0300-\\u036F]+", "");
		return Normalizer.normalize(plain, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
	}

	private static boolean holds(@NonNull String text, @NonNull String[] words) {
		String folded = fold(text);
		for (String word : words) {
			if (!folded.contains(word)) {
				return false;
			}
		}
		return true;
	}

	/** Headings first, then labels, then what was found in an explanation; each in the order of the page. */
	@NonNull
	List<Hit> find(@NonNull Context c, @NonNull String query) {
		List<Hit> hits = new ArrayList<>();
		String folded = fold(query).trim();
		if (folded.isEmpty()) {
			return hits;
		}
		String[] words = folded.split("\\s+");
		Resources shown = c.getResources();
		List<Resources> all = languages(c);
		for (Item item : items) {
			if (holds(item.label(shown), words)) {
				hits.add(new Hit(item, null, item.rank));
				continue;
			}
			String found = null;
			int order = item.rank;
			for (Resources r : all) {
				if (found == null && holds(item.label(r), words)) {
					found = item.label(r);
				}
			}
			for (int i = 0; found == null && i < item.more.length; i++) {
				order = 2;
				String here = item.more[i].in(shown);
				if (holds(here, words)) {
					found = here;
				}
				for (Resources r : all) {
					String text = item.more[i].in(r);
					if (found == null && holds(text, words)) {
						found = text;
					}
				}
			}
			if (found != null) {
				hits.add(new Hit(item, found, order));
			}
		}
		hits.sort((a, b) -> Integer.compare(a.order, b.order));
		return hits;
	}
}
