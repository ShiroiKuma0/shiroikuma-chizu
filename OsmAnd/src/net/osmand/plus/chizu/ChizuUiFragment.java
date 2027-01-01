package net.osmand.plus.chizu;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import net.osmand.plus.R;
import net.osmand.plus.base.BaseOsmAndFragment;
import net.osmand.plus.quickaction.MapButtonsHelper;
import net.osmand.plus.utils.AndroidUtils;

import java.util.Locale;

/**
 * shiroikuma fork: the 白い熊 地図 UI page.
 *
 * One tight, deeply indented page: bold underlined section headings, every item
 * significantly indented per level, every control with a live preview. Opened from
 * Settings ("白い熊 地図 UI") or by long-pressing the drawer (hamburger) map button.
 */
public class ChizuUiFragment extends BaseOsmAndFragment {

	public static final String TAG = ChizuUiFragment.class.getName();
	private static final String ARG_SPEEDS = "speeds";
	private static final String ARG_WIFI = "wifi";
	private static final String ARG_GNSS = "gnss";

	// kxkb indent ladder: section heading 36, its rows 72, sub-heading 54, sub-rows 90
	private static final int SECTION_INSET_DP = 36;
	private static final int SUBHEAD_INSET_DP = 54;
	private static final int BASE_INSET_DP = 14;

	private LinearLayout holder;
	private LinearLayout body; // 白い熊 地図 +103: the current section's row target (holder for the pinned top rows)
	private int sectionCount;
	private final java.util.Map<String, View> sectionWrappers = new java.util.HashMap<>();
	private final java.util.Map<String, View> sectionBodies = new java.util.HashMap<>();
	private final java.util.Map<String, TextView> sectionChevrons = new java.util.HashMap<>();
	// 5.6.0+003: every section's icon and colour, read by its heading and by its chip alike
	private final java.util.Map<String, Integer> sectionIcons = new java.util.HashMap<>();
	private final java.util.Map<String, ChizuTheme.Slot> sectionTones = new java.util.HashMap<>();
	private java.util.Map<String, ChizuRowIcons.Spec> rowIcons = new java.util.HashMap<>();
	// 5.6.0+004: the rows of a folded section are built when it is first opened, so the page opens fast
	private final java.util.Map<String, Runnable> pendingContent = new java.util.HashMap<>();
	private float density;
	// 5.6.0+014: the search field and where its hits lead
	private static final String ROWS = "rows"; // the tag of a folding group's own rows
	private final java.util.Map<String, Integer> searchSections = new java.util.LinkedHashMap<>();
	private final java.util.Map<String, View> sectionHeaders = new java.util.HashMap<>();
	private final java.util.Map<String, View> speedHeaders = new java.util.HashMap<>();
	private final java.util.concurrent.ExecutorService searcher = java.util.concurrent.Executors.newSingleThreadExecutor();
	private String searchText = "";
	private int searchRun;
	private ActivityResultLauncher<String[]> fontImportLauncher;
	private ChizuExim exim;
	private ActivityResultLauncher<Uri> diagExportLauncher;
	private ActivityResultLauncher<String[]> tagListLauncher; // 5.6.0+017
	private boolean diagCleanupDue;
	/** When the drawer button's touch began (uptime), for “first frame N ms after the touch”. */
	public static volatile long chizuTouchUptime;
	/** 5.6.0+003: the default order of the sections — “App language” first, no two neighbours of one colour. */
	private static final String[] DEFAULT_ORDER = {ChizuPageState.FIRST_KEY, "exim", "page", "foundation", "text", "buttons",
			"lists", "controls", "topbar", "mapbuttons", "mapw", "menus", "dialogs", "fonts", "filters", "files", "car", "tabs", "speeds",
			"traffic", "nav", "charts", "gnss", "voice", "scheme", "keys", "wifi", "diag", "extras", "msgs", "maint"};
	/** The same touch, kept by the page it opened: every step of the opening is logged against it. */
	private long chizuOpenTouch;

	/** One step of the page's opening, counted from the drawer button's touch; nothing without one. */
	private static void logOpenStep(@NonNull String step, long touch) {
		if (touch > 0) {
			ChizuDriveLog.log("ui page: " + step + ", "
					+ (android.os.SystemClock.uptimeMillis() - touch) + " ms after the touch");
		}
	}

	@Override
	public void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		fontImportLauncher = registerForActivityResult(
				new ChizuFiles.OpenFile(R.string.chizu_files_what_font, "ttf", "otf", "ttc"), this::onFontImported);
		exim = new ChizuExim(this, app);
		diagExportLauncher = registerForActivityResult(
				new ChizuFiles.OpenTree(R.string.chizu_files_what_diag), this::onDiagExportDirChosen);
		tagListLauncher = registerForActivityResult(
				new ChizuFiles.OpenPath(R.string.chizu_files_what_tag_list, "org"), this::onTagListChosen);
	}

	@Nullable
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
			@Nullable Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.chizu_ui_fragment, container, false);
		density = view.getResources().getDisplayMetrics().density;
		holder = view.findViewById(R.id.chizu_holder);
		view.findViewById(R.id.chizu_back).setOnClickListener(v -> {
			if (getParentFragment() instanceof ChizuUiDialog dialog) {
				dialog.dismiss();
			} else {
				requireActivity().onBackPressed();
			}
		});
		long touch = chizuOpenTouch;
		chizuOpenTouch = 0; // the opening only, not a view rebuilt later
		if (touch > 0 && ChizuDriveLog.on(ChizuDiag.Group.UI)) {
			logOpenStep("view created", touch);
			view.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
				@Override
				public boolean onPreDraw() {
					view.getViewTreeObserver().removeOnPreDrawListener(this);
					logOpenStep("first draw pass begins", touch);
					if (android.os.Build.VERSION.SDK_INT >= 29) {
						view.getViewTreeObserver().registerFrameCommitCallback(
								() -> logOpenStep("first frame handed to the system", touch));
					}
					return true;
				}
			});
		}
		return view;
	}

	@Override
	public void onResume() {
		super.onResume();
		ChizuDriveLog.log("ui page resumed"); // with the long press line: where the time goes
		buildRows();
		View root = getView();
		if (root != null) {
			long touch = chizuTouchUptime;
			chizuTouchUptime = 0;
			root.post(() -> ChizuDriveLog.log("ui page first frame"
					+ (touch > 0 ? " " + (android.os.SystemClock.uptimeMillis() - touch) + " ms after the touch" : "")));
		}
	}

	@Override
	public void onPause() {
		super.onPause();
		if (diagCleanupDue) {
			diagCleanupDue = false;
			Context c = requireContext().getApplicationContext();
			new Thread(() -> ChizuDiag.cleanup(c), "chizu-diag-cleanup").start();
		}
	}

	private void buildRows() {
		View root = getView();
		if (root == null) {
			return;
		}
		long chizuT0 = System.currentTimeMillis();
		int background = color(ChizuTheme.Slot.BACKGROUND);
		int text = color(ChizuTheme.Slot.TEXT);
		int accent = color(ChizuTheme.Slot.ACCENT);
		int divider = color(ChizuTheme.Slot.DIVIDER);

		root.setBackgroundColor(background);
		TextView title = root.findViewById(R.id.chizu_title);
		title.setTextColor(text);
		applyGlobalFont(title);
		ImageView back = root.findViewById(R.id.chizu_back);
		back.setColorFilter(color(ChizuTheme.Slot.ICON));
		root.findViewById(R.id.chizu_toolbar).setBackgroundColor(color(ChizuTheme.Slot.TOOLBAR_BACKGROUND));
		root.findViewById(R.id.chizu_toolbar_rule).setBackgroundColor(divider);

		holder.removeAllViews();
		sectionCount = 0;
		sectionWrappers.clear();
		sectionBodies.clear();
		sectionChevrons.clear();
		sectionHeaders.clear();
		speedHeaders.clear();
		sectionIcons.clear();
		sectionTones.clear();
		pendingContent.clear();
		ChizuPalette.apply(requireActivity()); // a colour just set reaches what is built from here on
		rowIcons = ChizuRowIcons.byTitle(requireContext());
		body = holder;

		// 白い熊 地図 +067: the page's link to the app's own settings, first and thick (black-yellow skill)
		// over a list that is itself a dialog the app's settings would open behind it: no pill there
		if (!(getParentFragment() instanceof ChizuUiDialog)) {
			addPillRow(getString(R.string.chizu_app_settings), getString(R.string.chizu_app_settings_descr), 0,
					true, true, v -> net.osmand.plus.settings.fragments.BaseSettingsFragment.showInstance(requireActivity(),
							net.osmand.plus.settings.fragments.SettingsScreenType.MAIN_SETTINGS));
		}

		java.util.List<String> keys = new java.util.ArrayList<>();
		java.util.Map<String, Runnable> content = new java.util.HashMap<>();
		java.util.Map<String, Integer> labels = new java.util.HashMap<>();

		// 5.6.0+003: “App language” leads the page — its chip is the first of the index (白い熊, 2026-11-24)
		reg(keys, content, labels, ChizuPageState.FIRST_KEY, R.string.chizu_section_language,
				R.drawable.ic_action_map_language, ChizuTheme.Slot.SECTION_WORDS, this::addLanguageRows);
		reg(keys, content, labels, "exim", R.string.chizu_section_exim, R.drawable.ic_action_export, ChizuTheme.Slot.SECTION_REACH, () -> {
			addEximDirRow(1);
			addEximOpenRow(1);
			addAutomationSwitchRow(1);
			addAutomationRequireTokenRow(1);
			if (ChizuAutomation.isTokenRequired(requireContext())) {
				addAutomationTokenRow(1);
			}
		});
		reg(keys, content, labels, "foundation", R.string.chizu_section_foundation, R.drawable.ic_action_appearance, ChizuTheme.Slot.SECTION_BASE, () -> {
			addColorRow(ChizuTheme.Slot.BACKGROUND, 1);
			addColorRow(ChizuTheme.Slot.CARD_BACKGROUND, 1);
			addColorRow(ChizuTheme.Slot.TEXT, 1);
			addColorRow(ChizuTheme.Slot.TEXT_SECONDARY, 1);
			addColorRow(ChizuTheme.Slot.ACCENT, 1);
			addColorRow(ChizuTheme.Slot.ICON, 1);
			addColorRow(ChizuTheme.Slot.DIVIDER, 1);
			// 5.6.0+003: the roles of the fork's own surfaces, each settable
			addSubgroup(R.string.chizu_subgroup_switches, accent, 1);
			addColorRow(ChizuTheme.Slot.SWITCH_OFF, 2);
			addSubgroup(R.string.chizu_subgroup_row_icons, accent, 1);
			addColorRow(ChizuTheme.Slot.MENU_CONNECT, 2);
			addColorRow(ChizuTheme.Slot.MENU_MESSAGE, 2);
			addColorRow(ChizuTheme.Slot.MENU_CONTACT, 2);
			addColorRow(ChizuTheme.Slot.MENU_SHARE, 2);
			addColorRow(ChizuTheme.Slot.MENU_BLOCK, 2);
			addColorRow(ChizuTheme.Slot.MENU_DELETE, 2);
			addSubgroup(R.string.chizu_subgroup_section_icons, accent, 1);
			addColorRow(ChizuTheme.Slot.SECTION_BASE, 2);
			addColorRow(ChizuTheme.Slot.SECTION_CONTROLS, 2);
			addColorRow(ChizuTheme.Slot.SECTION_WORDS, 2);
			addColorRow(ChizuTheme.Slot.SECTION_FRAME, 2);
			addColorRow(ChizuTheme.Slot.SECTION_REACH, 2);
			addColorRow(ChizuTheme.Slot.SECTION_WARNING, 2);
			addColorRow(ChizuTheme.Slot.SECTION_FLASH, 2);
		});
		reg(keys, content, labels, "fonts", R.string.chizu_section_fonts, R.drawable.ic_action_text_dark, ChizuTheme.Slot.SECTION_WORDS, () -> {
			addSubgroup(R.string.chizu_subgroup_app_font, accent, 1);
			addFontFamilyRow(2);
			addFontWeightRow(2);
			TextView fontSample = addSampleRow(2);
			refreshFontSample(fontSample);
			addSubgroup(R.string.chizu_subgroup_sizes, accent, 1);
			addMapTextSizeRow(2);
		});
		reg(keys, content, labels, "topbar", R.string.chizu_section_top_bar, R.drawable.ic_action_device_topbar, ChizuTheme.Slot.SECTION_FRAME, () -> {
			addColorRow(ChizuTheme.Slot.TOOLBAR_BACKGROUND, 1);
			addRoleRows("bars", 1);
		});
		// 5.6.0+004: the item colour roles, each in the section of its item (black-yellow skill, “Colours”)
		regRoles(keys, content, labels, "page", R.string.chizu_section_r_page, R.drawable.ic_action_device_topbar, ChizuTheme.Slot.SECTION_FRAME);
		regRoles(keys, content, labels, "dialogs", R.string.chizu_section_r_dialogs, R.drawable.ic_action_message, ChizuTheme.Slot.SECTION_FRAME);
		regRoles(keys, content, labels, "tabs", R.string.chizu_section_r_tabs, R.drawable.ic_action_folder_open, ChizuTheme.Slot.SECTION_CONTROLS);
		regRoles(keys, content, labels, "text", R.string.chizu_section_r_text, R.drawable.ic_action_text_preview, ChizuTheme.Slot.SECTION_WORDS);
		regRoles(keys, content, labels, "buttons", R.string.chizu_section_r_buttons, R.drawable.ic_action_button_default, ChizuTheme.Slot.SECTION_CONTROLS);
		regRoles(keys, content, labels, "controls", R.string.chizu_section_r_controls, R.drawable.ic_action_touch_screen_unlock, ChizuTheme.Slot.SECTION_CONTROLS);
		regRoles(keys, content, labels, "lists", R.string.chizu_section_r_lists, R.drawable.ic_action_list_folders, ChizuTheme.Slot.SECTION_FRAME);
		regRoles(keys, content, labels, "menus", R.string.chizu_section_r_menus, R.drawable.ic_action_context_menu, ChizuTheme.Slot.SECTION_REACH);
		regRoles(keys, content, labels, "mapw", R.string.chizu_section_r_mapw, R.drawable.ic_action_device_widget, ChizuTheme.Slot.SECTION_BASE);
		regRoles(keys, content, labels, "nav", R.string.chizu_section_r_nav, R.drawable.ic_action_gdirections_dark, ChizuTheme.Slot.SECTION_BASE);
		regRoles(keys, content, labels, "charts", R.string.chizu_section_r_charts, R.drawable.ic_action_elevation_profile, ChizuTheme.Slot.SECTION_FRAME);
		regRoles(keys, content, labels, "keys", R.string.chizu_section_r_keys, R.drawable.ic_action_keyboard, ChizuTheme.Slot.SECTION_WORDS);
		regRoles(keys, content, labels, "msgs", R.string.chizu_section_r_msgs, R.drawable.ic_action_alert, ChizuTheme.Slot.SECTION_FLASH);
		regRoles(keys, content, labels, "scheme", R.string.chizu_section_r_scheme, R.drawable.ic_action_file_color_palette, ChizuTheme.Slot.SECTION_BASE);
		regRoles(keys, content, labels, "extras", R.string.chizu_section_r_extras, R.drawable.ic_action_additional_option, ChizuTheme.Slot.SECTION_REACH);
		reg(keys, content, labels, "filters", R.string.chizu_section_filters, R.drawable.ic_action_filter_dark, ChizuTheme.Slot.SECTION_CONTROLS, () -> {
			addRoleRows("filters", 1);
			addSubgroup(R.string.chizu_fl_sub_sizes, accent, 1);
			for (ChizuFilterStyle.Measure m : ChizuFilterStyle.MEASURES) {
				addMeasureRow(m);
			}
			addPillRow(getString(R.string.chizu_fl_reset_sizes), getString(R.string.chizu_fl_reset_sizes_descr), 1, false, false, v -> {
				ChizuFilterStyle.resetMeasures(requireContext());
				buildRows();
			});
		});
		// 5.6.0+017: the app's own file dialog
		reg(keys, content, labels, "files", R.string.chizu_section_files, R.drawable.ic_action_folder_open, ChizuTheme.Slot.SECTION_REACH, () -> {
			boolean allowed = ChizuFiles.isOwn();
			addPillRow(getString(R.string.chizu_files_access), getString(allowed ? R.string.chizu_files_access_on : R.string.chizu_files_access_off),
					1, false, true, v -> openAllFilesAccess());
			String list = net.osmand.plus.chizu.files.SkTagStore.path(requireContext());
			addPillRow(getString(R.string.chizu_tag_list), list.isEmpty() ? getString(R.string.chizu_tag_list_none) : list, 1, false, true,
					v -> tagListLauncher.launch(new String[] {"*/*"}));
			if (!list.isEmpty()) {
				addPillRow(getString(R.string.chizu_tag_list_clear), null, 1, false, false, v -> {
					net.osmand.plus.chizu.files.SkTagStore.store(requireContext(), "");
					buildRows();
				});
			}
			addNoteRow(R.string.chizu_tag_list_note, 1);
			addSubgroup(R.string.chizu_subgroup_colors, accent, 1);
			addRoleRows("files", 2);
		});
		reg(keys, content, labels, "mapbuttons", R.string.chizu_section_map_buttons, R.drawable.ic_quick_action, ChizuTheme.Slot.SECTION_CONTROLS, () -> {
			addSubgroup(R.string.chizu_subgroup_colors, accent, 1);
			addColorRow(ChizuTheme.Slot.MAP_BUTTON_BACKGROUND, 2);
			addColorRow(ChizuTheme.Slot.MAP_BUTTON_ICON, 2);
			addSubgroup(R.string.chizu_subgroup_shape, accent, 1);
			addMapButtonSliders(2);
		});
		reg(keys, content, labels, "car", R.string.chizu_section_car_screen, R.drawable.ic_action_car_dark, ChizuTheme.Slot.SECTION_FRAME, () -> {
			addSliderRow(getString(R.string.chizu_car_tilt), 1, 10, 89, ChizuCarView.getTilt(requireContext()), "°",
					(value, preview) -> ChizuCarView.setTilt(requireContext(), value), null);
			addNoteRow(R.string.chizu_car_tilt_note, 1);
		});
		reg(keys, content, labels, "wifi", R.string.chizu_section_wifi, R.drawable.ic_action_signal, ChizuTheme.Slot.SECTION_BASE, this::addWifiRows);
		reg(keys, content, labels, "gnss", R.string.chizu_section_gnss, R.drawable.ic_action_gps_info, ChizuTheme.Slot.SECTION_BASE, this::addGnssRows);
		reg(keys, content, labels, "traffic", R.string.chizu_section_traffic, R.drawable.ic_action_car_running_time, ChizuTheme.Slot.SECTION_REACH, () -> {
			addSwitchRow(R.string.chizu_traffic_enabled, R.string.chizu_traffic_enabled_descr, 1,
					ChizuTrafficPrefs.isEnabled(requireContext()),
					checked -> ChizuTrafficPrefs.setEnabled(requireContext(), checked));
			addSwitchRow(R.string.chizu_traffic_chooser, R.string.chizu_traffic_chooser_descr, 1,
					ChizuTrafficPrefs.isChooserEnabled(requireContext()),
					checked -> ChizuTrafficPrefs.setChooserEnabled(requireContext(), checked));
			addSliderRow(getString(R.string.chizu_traffic_interval), 1, 1, 15,
					ChizuTrafficPrefs.getIntervalMinutes(requireContext()), getString(R.string.chizu_unit_minutes),
					(value, preview) -> ChizuTrafficPrefs.setIntervalMinutes(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_traffic_min_saving), 1, 1, 15,
					ChizuTrafficPrefs.getMinSavingMinutes(requireContext()), getString(R.string.chizu_unit_minutes),
					(value, preview) -> ChizuTrafficPrefs.setMinSavingMinutes(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_traffic_long_yellow), 1, 100, 1000,
					ChizuTrafficPrefs.getLongYellowMeters(requireContext()), getString(R.string.chizu_unit_metres),
					(value, preview) -> ChizuTrafficPrefs.setLongYellowMeters(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_traffic_chosen_delay), 1, 1, 30,
					ChizuTrafficPrefs.getChosenDelayMinutes(requireContext()), getString(R.string.chizu_unit_minutes),
					(value, preview) -> ChizuTrafficPrefs.setChosenDelayMinutes(requireContext(), value), null);
			addNoteRow(getString(R.string.chizu_traffic_chosen_delay_descr), 1);
			addSubgroup(R.string.chizu_subgroup_shimmer, accent, 1);
			ChizuTrafficPrefs.Shimmer shimmer = ChizuTrafficPrefs.getShimmer(requireContext());
			addSwitchRow(R.string.chizu_shimmer, R.string.chizu_shimmer_descr, 2, shimmer.on,
					checked -> ChizuTrafficPrefs.setShimmerOn(requireContext(), checked));
			addSliderRow(getString(R.string.chizu_shimmer_loop), 2, 1, 10, shimmer.loopSeconds, getString(R.string.chizu_unit_seconds),
					(value, preview) -> ChizuTrafficPrefs.setShimmerLoopSeconds(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_shimmer_band), 2, 0, 200, shimmer.bandPercent, "%",
					(value, preview) -> ChizuTrafficPrefs.setShimmerBandPercent(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_shimmer_length), 2, 3, 50, shimmer.lengthPercent, "%",
					(value, preview) -> ChizuTrafficPrefs.setShimmerLengthPercent(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_shimmer_sparkles), 2, 0, 300, shimmer.sparklesPercent, "%",
					(value, preview) -> ChizuTrafficPrefs.setShimmerSparklesPercent(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_shimmer_sparkle_size), 2, 30, 300, shimmer.sparkleSizePercent, "%",
					(value, preview) -> ChizuTrafficPrefs.setShimmerSparkleSizePercent(requireContext(), value), null);
		});
		reg(keys, content, labels, "speeds", R.string.chizu_section_speeds, R.drawable.ic_action_speed, ChizuTheme.Slot.SECTION_BASE, () -> {
			addSwitchRow(R.string.chizu_speeds_enabled, R.string.chizu_speeds_enabled_descr, 1,
					ChizuSpeeds.isEnabled(requireContext()),
					checked -> ChizuSpeeds.setEnabled(requireContext(), checked));
			addSliderRow(getString(R.string.chizu_speeds_slowest), 1, 1, 50,
					ChizuSpeeds.getSlowest(requireContext()), getString(R.string.chizu_unit_kmh),
					(value, preview) -> ChizuSpeeds.setSlowest(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_speeds_unknown), 1, 5, 130,
					ChizuSpeeds.getUnknown(requireContext()), getString(R.string.chizu_unit_kmh),
					(value, preview) -> ChizuSpeeds.setUnknown(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_speeds_traffic_light), 1, 0, 90,
					ChizuSpeeds.getTrafficLightSeconds(requireContext()), getString(R.string.chizu_unit_seconds),
					(value, preview) -> ChizuSpeeds.setTrafficLightSeconds(requireContext(), value), null);
			addSliderRow(getString(R.string.chizu_speeds_turn), 1, 0, 60,
					ChizuSpeeds.getTurnSeconds(requireContext()), getString(R.string.chizu_unit_seconds),
					(value, preview) -> ChizuSpeeds.setTurnSeconds(requireContext(), value), null);
			addSwitchRow(R.string.chizu_speeds_eta_follows, R.string.chizu_speeds_eta_follows_descr, 1,
					ChizuSpeeds.isEtaFollowsSpeed(requireContext()),
					checked -> ChizuSpeeds.setEtaFollowsSpeed(requireContext(), checked));
			addSliderRow(getString(R.string.chizu_speeds_eta_minutes), 1, 1, 60,
					ChizuSpeeds.getEtaMinutes(requireContext()), getString(R.string.chizu_unit_minutes),
					(value, preview) -> ChizuSpeeds.setEtaMinutes(requireContext(), value), null);
			addNoteRow(R.string.chizu_speeds_extra_note, 1);
			addSpeedGroups(accent);
		});
		reg(keys, content, labels, "voice", R.string.chizu_section_voice, R.drawable.ic_action_volume_up, ChizuTheme.Slot.SECTION_WORDS, () ->
				addSwitchRow(R.string.chizu_voice_prerender, R.string.chizu_voice_prerender_descr, 1,
						net.osmand.plus.voice.ChizuVoice.isEnabled(requireContext()),
						checked -> net.osmand.plus.voice.ChizuVoice.setEnabled(requireContext(), checked)));
		reg(keys, content, labels, "diag", R.string.chizu_section_diagnostics, R.drawable.ic_action_bug_outlined, ChizuTheme.Slot.SECTION_WARNING, () -> addDiagRows(accent));
		reg(keys, content, labels, "maint", R.string.chizu_section_maintenance, R.drawable.ic_action_reset, ChizuTheme.Slot.SECTION_WARNING, () -> {
			addResetRow(1);
			addPillRow(getString(R.string.chizu_reset_colors), getString(R.string.chizu_reset_colors_descr), 1, false, false,
					v -> pillDialog(new AlertDialog.Builder(requireActivity())
							.setMessage(R.string.chizu_reset_colors_confirm)
							.setPositiveButton(R.string.shared_string_ok, (dialog, which) -> {
								ChizuTheme.clearAll(requireContext());
								buildRows();
							})
							.setNegativeButton(R.string.shared_string_cancel, null)
							.show()));
			addPillRow(getString(R.string.chizu_reset_order), getString(R.string.chizu_reset_order_descr), 1, false, false, v -> {
				ChizuPageState.resetOrder(requireContext());
				buildRows();
			});
			addPillRow(getString(R.string.chizu_fl_reset_order), getString(R.string.chizu_fl_reset_order_descr), 1, false, false, v -> {
				ChizuFilterPrefs.resetOrder(requireContext());
				android.widget.Toast.makeText(requireContext(), R.string.chizu_fl_reset_order_done, android.widget.Toast.LENGTH_SHORT).show();
			});
			addNoteRow(R.string.chizu_restart_note, 1);
		});

		// 白い熊 地図 +103: the jump index under the app-settings pill, then the sections in the stored order
		// 5.6.0+003: the default order keeps sections of one colour apart (no slabs); a section this list
		// does not name keeps its built place at the end. A stored order is never touched.
		java.util.List<String> defaults = java.util.Arrays.asList(DEFAULT_ORDER);
		java.util.Collections.sort(keys, (a, b) -> {
			int ia = defaults.indexOf(a), ib = defaults.indexOf(b);
			return Integer.compare(ia < 0 ? Integer.MAX_VALUE : ia, ib < 0 ? Integer.MAX_VALUE : ib);
		});
		java.util.List<String> order = ChizuPageState.order(requireContext(), keys);
		java.util.List<ChizuSectionIndex.Item> items = new java.util.ArrayList<>();
		for (String k : order) {
			items.add(new ChizuSectionIndex.Item(k, getString(labels.get(k)), sectionIcons.get(k), color(sectionTones.get(k))));
		}
		searchSections.clear();
		for (String k : order) {
			searchSections.put(k, labels.get(k));
		}
		addSearchField();
		View indexView = ChizuSectionIndex.build(requireContext(), items, role("chip_text"), role("chip_frame"), new ChizuSectionIndex.Listener() {
			@Override
			public void onJump(@NonNull String key) {
				jumpToSection(key);
			}

			@Override
			public void onReordered(@NonNull java.util.List<String> newOrder) {
				ChizuPageState.setOrder(requireContext(), newOrder);
				buildRows();
			}
		});
		LinearLayout indexWrap = new LinearLayout(requireContext());
		indexWrap.setPadding(dp(SECTION_INSET_DP), dp(6), dp(BASE_INSET_DP), dp(2));
		indexWrap.addView(indexView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		holder.addView(indexWrap);
		addAboutBlock();

		for (String k : order) {
			addSection(k, labels.get(k), accent, sectionIcons.get(k), color(sectionTones.get(k)));
			Runnable r = content.get(k);
			if (r != null) {
				if (ChizuPageState.isOpen(requireContext(), k)) {
					r.run();
				} else {
					pendingContent.put(k, r);
				}
			}
		}
		body = holder;

		String jump = null;
		if (getArguments() != null && getArguments().getBoolean(ARG_SPEEDS)) {
			getArguments().remove(ARG_SPEEDS);
			jump = "speeds";
		}
		if (getArguments() != null && getArguments().getBoolean(ARG_GNSS)) {
			getArguments().remove(ARG_GNSS);
			jump = "gnss";
		}
		if (getArguments() != null && getArguments().getBoolean(ARG_WIFI)) {
			getArguments().remove(ARG_WIFI);
			jump = "wifi";
		}
		if (jump != null) {
			final String jj = jump;
			holder.post(() -> jumpToSection(jj));
		}
		ChizuDriveLog.log("ui page rows built in " + (System.currentTimeMillis() - chizuT0) + " ms");
	}

	/**
	 * 5.6.0+003: “App language” — one pill that names the language and opens the list, and the switch for
	 * the pills drawn over the map. The value is OsmAnd's own “Display language” setting: both pickers set
	 * the one stored value, which the app re-asserts at every start.
	 */
	private void addLanguageRows() {
		String tag = settings.PREFERRED_LOCALE.get();
		addPillRow(getString(R.string.chizu_lang_row, ChizuLanguage.currentName(requireContext(), tag)),
				getString(R.string.chizu_lang_row_descr), 1, true, true, ChizuRowIcons.LANGUAGE,
				v -> ChizuLanguage.show(requireActivity(), tag, ChizuFonts.getGlobalTypeface(),
						picked -> pickLanguage(picked, tag == null ? "" : tag)));
		addSwitchRow(R.string.chizu_pills_japanese, R.string.chizu_pills_japanese_descr, 1, ChizuPills.isJapanese(app),
				checked -> ChizuPills.setJapanese(app, checked));
	}

	/** Applies the chosen language at once, for this app only. */
	private void pickLanguage(@NonNull String picked, @NonNull String current) {
		if (picked.equals(current)) {
			return;
		}
		FragmentActivity activity = requireActivity();
		settings.PREFERRED_LOCALE.set(picked);
		if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
			// 地図 takes the language and comes back in it
			app.getLocaleHelper().checkPreferredLocale();
			net.osmand.plus.activities.RestartActivity.doRestartSilent(activity);
		} else {
			// Android 13+ hands the language to the system first, so the restart waits for a tap
			// (as upstream's own picker does — a restart at once would race the system)
			net.osmand.plus.activities.RestartActivity.requestRestart(activity);
		}
	}

	/** 白い熊 地図 +088: the Wi-Fi locator's switches, what it knows, the way to the system's scan limit, and forgetting. */
	private void addWifiRows() {
		net.osmand.plus.OsmandApplication app = (net.osmand.plus.OsmandApplication) requireContext().getApplicationContext();
		addSwitchRow(R.string.chizu_wifi_on, R.string.chizu_wifi_on_descr, 1, ChizuWifiLocator.isOn(app),
				checked -> ChizuWifiLocator.setOn(app, checked));
		addSwitchRow(R.string.chizu_wifi_in_car, R.string.chizu_wifi_in_car_descr, 1, ChizuWifiLocator.isLearningInCar(app),
				checked -> ChizuWifiLocator.setLearningInCar(app, checked));
		addSwitchRow(R.string.chizu_wifi_coverage, R.string.chizu_wifi_coverage_descr, 1, ChizuWifiLocator.isCoverageShown(app),
				checked -> ChizuWifiLocator.setCoverageShown(app, checked));
		addNoteRow(ChizuWifiLocator.describe(app), 1);
		addPillRow(getString(R.string.chizu_wifi_forget_all), getString(R.string.chizu_wifi_forget_all_descr), 1, false, false, v -> {
			AlertDialog dialog = new AlertDialog.Builder(requireContext())
					.setMessage(R.string.chizu_wifi_forget_all_confirm)
					.setNegativeButton(R.string.shared_string_cancel, null)
					.setPositiveButton(R.string.chizu_wifi_forget_do, (d, w) -> {
						ChizuWifiLocator.forgetAll(app);
						buildRows();
					})
					.show();
			pillDialog(dialog, true);
		});
	}

	/** 白い熊 地図 +092/+103: the satellite receiver's switches, the last-fix age, and the way to the scan limit. */
	private void addGnssRows() {
		addSwitchRow(R.string.chizu_gnss_finish, R.string.chizu_gnss_finish_descr, 1, ChizuFixService.isFinishOn(requireContext()),
				checked -> ChizuFixService.setFinishOn(requireContext(), checked));
		addSwitchRow(R.string.chizu_gnss_fresh, R.string.chizu_gnss_fresh_descr, 1, ChizuFixService.isFreshOn(requireContext()),
				checked -> ChizuFixService.setFreshOn(requireContext(), checked));
		String chizuSatAge = ChizuFix.lastSatAge(requireContext());
		addNoteRow(getString(ChizuFixService.hasBackgroundLocation(requireContext()) ? R.string.chizu_gnss_permission_ok
				: R.string.chizu_gnss_permission_missing) + (chizuSatAge == null ? "" : "\n" + getString(R.string.chizu_fix_last_sat, chizuSatAge)), 1);
		addPillRow(getString(R.string.chizu_gnss_open_permissions), getString(R.string.chizu_gnss_open_permissions_descr), 1, false, true, v -> {
			try {
				startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
						Uri.parse("package:" + requireContext().getPackageName())));
			} catch (Exception e) {
				Toast.makeText(requireContext(), String.valueOf(e.getMessage()), Toast.LENGTH_LONG).show();
			}
		});
		addPillRow(getString(ChizuWifiLocator.isScanLimited(requireContext()) ? R.string.chizu_wifi_scan_limit_on : R.string.chizu_wifi_scan_limit_off),
				getString(R.string.chizu_wifi_scan_limit_descr), 1, false, true, v -> {
					try {
						startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
					} catch (Exception e) {
						Toast.makeText(requireContext(), R.string.chizu_wifi_no_developer_options, Toast.LENGTH_LONG).show();
					}
				});
	}

	// ---------- row builders ----------

	// kxkb-style section header: a 1px full-width separator above every group but the
	// first, then a big bold heading with a text-wide underline.
	/** 白い熊 地図 +103: registers a section — a stable key, its heading, and a Runnable that fills its rows. */
	private void reg(@NonNull java.util.List<String> keys, @NonNull java.util.Map<String, Runnable> content,
			@NonNull java.util.Map<String, Integer> labels, @NonNull String key, int labelRes,
			int iconRes, @NonNull ChizuTheme.Slot tone, @NonNull Runnable r) {
		sectionIcons.put(key, iconRes);
		sectionTones.put(key, tone);
		keys.add(key);
		content.put(key, r);
		labels.put(key, labelRes);
	}

	/** 5.6.0+004: a section that holds nothing but the colour roles of its items. */
	private void regRoles(@NonNull java.util.List<String> keys, @NonNull java.util.Map<String, Runnable> content,
			@NonNull java.util.Map<String, Integer> labels, @NonNull String key, int labelRes,
			int iconRes, @NonNull ChizuTheme.Slot tone) {
		reg(keys, content, labels, key, labelRes, iconRes, tone, () -> addRoleRows(key, 1));
	}

	private void addRoleRows(@NonNull String section, int level) {
		for (ChizuRoles.Role role : ChizuRoles.inSection(section)) {
			addRoleRow(role, level);
		}
	}

	/** One item's colour: a swatch that opens the picker, whose reset goes back to the role's rule. */
	private void addRoleRow(@NonNull ChizuRoles.Role role, int level) {
		LinearLayout row = tightRow(level);
		row.addView(itemLabel(getString(role.labelRes), ChizuRowIcons.COLOR));
		View swatch = new View(requireContext());
		swatch.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(22)));
		setSwatch(swatch, ChizuRoles.color(requireContext(), role));
		row.addView(swatch);
		row.setOnClickListener(v -> ChizuColorPickerDialog.show(requireActivity(), ChizuRoles.color(requireContext(), role),
				ChizuRoles.isSet(requireContext(), role), new ChizuColorPickerDialog.Callback() {
					@Override
					public void onColorPicked(int picked) {
						ChizuRoles.set(requireContext(), role, picked);
						buildRows();
					}

					@Override
					public void onReset() {
						ChizuRoles.reset(requireContext(), role);
						buildRows();
					}
				}));
		body.addView(row);
	}

	// ---------- search ----------

	/**
	 * 5.6.0+014: the field that finds any item of the page, above the chip index and always in view
	 * (black-yellow skill, “Search”). Its hits stand right under it while it holds text.
	 */
	private void addSearchField() {
		Context c = requireContext();
		LinearLayout box = new LinearLayout(c);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setPadding(dp(SECTION_INSET_DP), dp(6), dp(BASE_INSET_DP), dp(4));
		LinearLayout field = new LinearLayout(c);
		field.setGravity(Gravity.CENTER_VERTICAL);
		GradientDrawable frame = new GradientDrawable();
		frame.setColor(0);
		frame.setCornerRadius(dp(100));
		frame.setStroke(Math.max(1, dp(ChizuPills.REGULAR_DP)), role("search_frame"));
		field.setBackground(frame);
		field.setPadding(dp(14), 0, dp(4), 0);
		ImageView glass = new ImageView(c);
		glass.setImageResource(R.drawable.ic_action_search_dark);
		glass.setColorFilter(role("search_frame"));
		field.addView(glass, new LinearLayout.LayoutParams(dp(20), dp(20)));
		android.widget.EditText input = new android.widget.EditText(c);
		input.setBackground(null);
		input.setSingleLine(true);
		input.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
		input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
				| android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
		input.setHint(R.string.chizu_search_hint);
		input.setTextSize(16);
		input.setTextColor(role("search_text"));
		input.setHintTextColor(role("search_hint"));
		applyGlobalFont(input);
		input.setPadding(dp(8), dp(8), dp(8), dp(8));
		input.setText(searchText);
		input.setSaveEnabled(false); // the page keeps the text itself
		field.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		ImageView clear = new ImageView(c);
		clear.setImageResource(R.drawable.ic_action_remove_dark);
		clear.setColorFilter(role("search_frame"));
		clear.setPadding(dp(9), dp(9), dp(9), dp(9));
		clear.setContentDescription(getString(R.string.shared_string_clear));
		clear.setVisibility(searchText.isEmpty() ? View.GONE : View.VISIBLE);
		field.addView(clear, new LinearLayout.LayoutParams(dp(38), dp(38)));
		box.addView(field, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		LinearLayout hits = new LinearLayout(c);
		hits.setOrientation(LinearLayout.VERTICAL);
		box.addView(hits, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		holder.addView(box);

		ChizuSearch index = new ChizuSearch(c, searchSections);
		clear.setOnClickListener(v -> input.setText(""));
		input.setOnClickListener(v -> search(index, input, hits));
		input.addTextChangedListener(new android.text.TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence text, int start, int count, int after) {
			}

			@Override
			public void onTextChanged(CharSequence text, int start, int before, int count) {
			}

			@Override
			public void afterTextChanged(android.text.Editable text) {
				searchText = text.toString();
				clear.setVisibility(searchText.isEmpty() ? View.GONE : View.VISIBLE);
				search(index, input, hits);
			}
		});
	}

	@Override
	public void onDestroy() {
		super.onDestroy();
		searcher.shutdownNow();
	}

	/** Looks the text up off the main thread and shows what was found, unless more was typed meanwhile. */
	private void search(@NonNull ChizuSearch index, @NonNull View input, @NonNull LinearLayout hits) {
		int run = ++searchRun;
		String query = searchText;
		if (query.trim().isEmpty()) {
			hits.removeAllViews();
			return;
		}
		Context c = requireContext();
		searcher.execute(() -> {
			java.util.List<ChizuSearch.Hit> found = index.find(c, query);
			app.runInUIThread(() -> {
				if (run == searchRun && isAdded()) {
					showHits(found, input, hits);
				}
			});
		});
	}

	private void showHits(@NonNull java.util.List<ChizuSearch.Hit> found, @NonNull View input, @NonNull LinearLayout hits) {
		hits.removeAllViews();
		if (found.isEmpty()) {
			hits.addView(hitNote(getString(R.string.chizu_search_nothing)));
			return;
		}
		for (ChizuSearch.Hit hit : found) {
			String section = getString(searchSections.get(hit.item.section));
			String title = hit.item.isHeading() ? section : section + " › " + hit.item.label(getResources());
			TextView pill = pill(title, false, true);
			ChizuRowIcons.set(pill, sectionIcons.get(hit.item.section), color(sectionTones.get(hit.item.section)), true);
			pill.setOnClickListener(v -> {
				searchRun++;
				android.view.inputmethod.InputMethodManager keyboard = (android.view.inputmethod.InputMethodManager)
						requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
				if (keyboard != null) {
					keyboard.hideSoftInputFromWindow(input.getWindowToken(), 0);
				}
				input.clearFocus();
				hits.removeAllViews();
				goTo(hit.item);
			});
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lp.topMargin = dp(6);
			hits.addView(pill, lp);
			if (hit.foundIn != null) {
				hits.addView(hitNote(hit.foundIn));
			}
		}
	}

	@NonNull
	private TextView hitNote(@NonNull String text) {
		TextView note = new TextView(requireContext());
		note.setText(text);
		note.setTextSize(13);
		note.setTextColor(role("row_note"));
		applyGlobalFont(note);
		note.setMaxLines(3);
		note.setEllipsize(android.text.TextUtils.TruncateAt.END);
		note.setPadding(dp(16), dp(2), dp(16), 0);
		return note;
	}

	/** Unfolds the item's section, brings the item into view and lets it flash long. */
	private void goTo(@NonNull ChizuSearch.Item item) {
		setSectionOpen(item.section, true);
		View target = sectionHeaders.get(item.section);
		if (!item.isHeading() && sectionBodies.get(item.section) instanceof ViewGroup) {
			View groupHeader = item.group == null ? null : speedHeaders.get(item.group);
			if (groupHeader != null) {
				ViewGroup parent = (ViewGroup) groupHeader.getParent();
				if (parent.getChildAt(parent.indexOfChild(groupHeader) + 1).getVisibility() != View.VISIBLE) {
					groupHeader.performClick();
				}
			}
			ViewGroup rows = (ViewGroup) sectionBodies.get(item.section);
			String label = item.label(getResources());
			View row = findRow(rows, label, true);
			if (row == null) {
				row = findRow(rows, label, false); // a row whose label goes on with its value
			}
			if (row != null) {
				target = row;
			}
		}
		if (target != null) {
			View found = target;
			scrollTo(found, 3);
			holder.postDelayed(() -> flash(found), 250);
		}
	}

	@Nullable
	private static View findRow(@NonNull ViewGroup rows, @NonNull String label, boolean whole) {
		for (int i = 0; i < rows.getChildCount(); i++) {
			View row = rows.getChildAt(i);
			if (ROWS.equals(row.getTag())) {
				View inner = findRow((ViewGroup) row, label, whole);
				if (inner != null) {
					return inner;
				}
			} else if (carries(row, label, whole)) {
				return row;
			}
		}
		return null;
	}

	private static boolean carries(@NonNull View view, @NonNull String label, boolean whole) {
		if (view instanceof TextView) {
			String text = ((TextView) view).getText().toString().replaceAll("^[▸▾] |  ›$", "");
			return whole ? text.equals(label) : text.startsWith(label);
		}
		if (view instanceof ViewGroup) {
			for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
				if (carries(((ViewGroup) view).getChildAt(i), label, whole)) {
					return true;
				}
			}
		}
		return false;
	}

	/** More than once: the section above is still being laid out when the first one runs. */
	private void scrollTo(@NonNull View target, int times) {
		ViewGroup scroller = (ViewGroup) holder.getParent();
		holder.postDelayed(() -> {
			if (!target.isAttachedToWindow()) {
				return;
			}
			android.graphics.Rect place = new android.graphics.Rect(0, 0, target.getWidth(), target.getHeight());
			holder.offsetDescendantRectToMyCoords(target, place);
			scroller.scrollTo(0, Math.max(0, place.top - scroller.getHeight() / 4));
			if (times > 1) {
				scrollTo(target, times - 1);
			}
		}, 60);
	}

	/** Five pulses of the accent over the item, a little over three seconds. */
	private void flash(@NonNull View target) {
		android.graphics.drawable.ColorDrawable light = new android.graphics.drawable.ColorDrawable(color(ChizuTheme.Slot.ACCENT));
		light.setAlpha(0);
		target.setForeground(light);
		android.animation.ValueAnimator pulse = android.animation.ValueAnimator.ofFloat(0f, 5f);
		pulse.setDuration(3200);
		pulse.setInterpolator(new android.view.animation.LinearInterpolator());
		pulse.addUpdateListener(a -> light.setAlpha(Math.round(
				255 * 0.45f * (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * (float) a.getAnimatedValue())))));
		pulse.addListener(new android.animation.AnimatorListenerAdapter() {
			@Override
			public void onAnimationEnd(@NonNull android.animation.Animator animation) {
				target.setForeground(null);
			}
		});
		pulse.start();
	}

	// ---------- about this app ----------

	/** 5.6.0+014: what this app is — under the index, headed by its own launcher icon, folded until opened. */
	private void addAboutBlock() {
		Context c = requireContext();
		View line = new View(c);
		line.setBackgroundColor(role("section_divider"));
		holder.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));

		LinearLayout header = new LinearLayout(c);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding(dp(SECTION_INSET_DP), dp(8), dp(BASE_INSET_DP), dp(4));
		android.content.pm.PackageManager pm = c.getPackageManager();
		LinearLayout words = new LinearLayout(c);
		words.setOrientation(LinearLayout.VERTICAL);
		TextView title = new TextView(c);
		title.setText(c.getApplicationInfo().loadLabel(pm));
		title.setTextSize(20);
		title.setTypeface(currentGlobalOrDefault(), Typeface.BOLD);
		title.setTextColor(role("heading"));
		words.addView(title);
		words.addView(textWideRule(title, role("heading_rule"), 2.5f));
		int size = Math.max(dp(18), Math.round(1.25f * title.getTextSize()));
		ImageView icon = new ImageView(c);
		icon.setImageDrawable(c.getApplicationInfo().loadIcon(pm)); // in its own colours
		LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(size, size);
		iconParams.setMarginEnd(size / 2);
		header.addView(icon, iconParams);
		header.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView chevron = new TextView(c);
		chevron.setTextSize(20);
		chevron.setTextColor(role("heading"));
		chevron.setPadding(dp(10), 0, dp(4), 0);
		header.addView(chevron);
		holder.addView(header);

		LinearLayout inner = new LinearLayout(c);
		inner.setOrientation(LinearLayout.VERTICAL);
		LinearLayout table = ChizuAbout.table(c, currentGlobalOrDefault());
		table.setPadding(dp(SECTION_INSET_DP), dp(2), dp(BASE_INSET_DP), dp(4));
		inner.addView(table);
		body = inner;
		addPillRow(getString(R.string.chizu_about_source), getString(R.string.chizu_about_repository), 0, false, true,
				new ChizuRowIcons.Spec(R.drawable.ic_action_external_link, ChizuRowIcons.Role.VIEW), v -> {
					try {
						startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
								Uri.parse(getString(R.string.chizu_about_repository))));
					} catch (android.content.ActivityNotFoundException e) {
						Toast.makeText(requireContext(), R.string.no_activity_for_intent, Toast.LENGTH_LONG).show();
					}
				});
		body = holder;
		holder.addView(inner);
		boolean open = ChizuPageState.isOpen(c, ChizuAbout.KEY);
		inner.setVisibility(open ? View.VISIBLE : View.GONE);
		chevron.setText(open ? "⌄" : "›");
		header.setOnClickListener(v -> {
			boolean now = inner.getVisibility() != View.VISIBLE;
			ChizuPageState.setOpen(requireContext(), ChizuAbout.KEY, now);
			inner.setVisibility(now ? View.VISIBLE : View.GONE);
			chevron.setText(now ? "⌄" : "›");
		});
	}

	private void toggleSection(@NonNull String key) {
		setSectionOpen(key, !ChizuPageState.isOpen(requireContext(), key));
	}

	private void setSectionOpen(@NonNull String key, boolean open) {
		ChizuPageState.setOpen(requireContext(), key, open);
		View inner = sectionBodies.get(key);
		TextView chev = sectionChevrons.get(key);
		Runnable fill = open ? pendingContent.remove(key) : null;
		if (fill != null && inner instanceof LinearLayout) {
			body = (LinearLayout) inner;
			fill.run();
			body = holder;
		}
		if (inner != null) {
			inner.setVisibility(open ? View.VISIBLE : View.GONE);
		}
		if (chev != null) {
			chev.setText(open ? "⌄" : "›");
		}
	}

	/** A tap on an index chip: unfold the section and scroll to it. */
	private void jumpToSection(@NonNull String key) {
		View wrap = sectionWrappers.get(key);
		if (wrap == null) {
			return;
		}
		setSectionOpen(key, true);
		View scroller = (View) holder.getParent();
		holder.post(() -> scroller.scrollTo(0, wrap.getTop()));
	}

	// 白い熊 地図 +103: a foldable section — the settled heading with a ›/⌄ at its right, the thin section
	// divider kept above it whether folded or open, and its rows in an inner body that folds away.
	private void addSection(@NonNull String key, int labelRes, @ColorInt int accent, int iconRes, @ColorInt int tone) {
		boolean first = sectionCount == 0;
		sectionCount++;

		LinearLayout wrapper = new LinearLayout(requireContext());
		wrapper.setOrientation(LinearLayout.VERTICAL);
		wrapper.setPadding(0, first ? dp(12) : dp(10), 0, dp(2));
		if (!first) {
			View spacer = new View(requireContext());
			spacer.setBackgroundColor(role("section_divider")); // the darker accent, folded or open
			wrapper.addView(spacer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
		}

		LinearLayout header = new LinearLayout(requireContext());
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(android.view.Gravity.CENTER_VERTICAL);
		header.setPadding(dp(SECTION_INSET_DP), first ? 0 : dp(8), dp(BASE_INSET_DP), 0);
		LinearLayout labelCol = new LinearLayout(requireContext());
		labelCol.setOrientation(LinearLayout.VERTICAL);
		TextView label = new TextView(requireContext());
		label.setText(labelRes);
		label.setTextSize(20);
		label.setTypeface(currentGlobalOrDefault(), Typeface.BOLD);
		label.setTextColor(role("heading"));
		// 5.6.0+003: the section's icon in the section's colour — the same pair as on its chip
		int gutter = ChizuRowIcons.set(label, iconRes, tone, true);
		labelCol.addView(label);
		View rule = textWideRule(label, role("heading_rule"), 2.5f);
		LinearLayout.LayoutParams ruleParams = (LinearLayout.LayoutParams) rule.getLayoutParams();
		ruleParams.width = Math.max(0, ruleParams.width - gutter); // under the text, not under the icon
		ruleParams.setMarginStart(gutter);
		labelCol.addView(rule);
		header.addView(labelCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView chev = new TextView(requireContext());
		chev.setTextSize(20);
		chev.setTextColor(role("heading"));
		chev.setPadding(dp(10), 0, dp(4), 0);
		header.addView(chev);
		header.setOnClickListener(v -> toggleSection(key));
		sectionHeaders.put(key, header);
		wrapper.addView(header);

		LinearLayout inner = new LinearLayout(requireContext());
		inner.setOrientation(LinearLayout.VERTICAL);
		wrapper.addView(inner);

		boolean open = ChizuPageState.isOpen(requireContext(), key);
		inner.setVisibility(open ? View.VISIBLE : View.GONE);
		chev.setText(open ? "⌄" : "›");

		holder.addView(wrapper);
		sectionWrappers.put(key, wrapper);
		sectionBodies.put(key, inner);
		sectionChevrons.put(key, chev);
		body = inner;
	}

	private void addSubgroup(int labelRes, @ColorInt int accent, int level) {
		LinearLayout sub = new LinearLayout(requireContext());
		sub.setOrientation(LinearLayout.VERTICAL);
		sub.setPadding(dp(SUBHEAD_INSET_DP), dp(10), dp(BASE_INSET_DP), dp(2));

		TextView label = new TextView(requireContext());
		label.setText(labelRes);
		label.setTextSize(17);
		label.setTypeface(currentGlobalOrDefault(), Typeface.BOLD);
		label.setTextColor(role("subheading"));
		sub.addView(label);
		sub.addView(textWideRule(label, role("subheading"), 1.5f));

		body.addView(sub);
	}

	/** An underline exactly as wide as the label's text. */
	private View textWideRule(@NonNull TextView label, @ColorInt int accent, float heightDp) {
		label.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
		View rule = new View(requireContext());
		rule.setBackgroundColor(accent);
		LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
				label.getMeasuredWidth(), Math.max(1, dp(heightDp)));
		params.topMargin = dp(2);
		rule.setLayoutParams(params);
		return rule;
	}

	// ---------- Export / Import section ----------

	// report-only: red when no backup directory is set, yellow (with the name) once it is;
	// the directory is chosen inside the Export / Import panel
	private void addEximDirRow(int level) {
		LinearLayout box = new LinearLayout(requireContext());
		box.setOrientation(LinearLayout.VERTICAL);
		box.setPadding(indent(level), dp(2), dp(BASE_INSET_DP), dp(2));

		TextView caption = new TextView(requireContext());
		caption.setText(R.string.chizu_exim_dir_label);
		caption.setTextSize(12);
		caption.setTextColor(color(ChizuTheme.Slot.ACCENT));
		applyGlobalFont(caption);
		box.addView(caption);

		ChizuExim.Status status = exim.queryStatus();
		TextView value = new TextView(requireContext());
		value.setTextSize(15);
		value.setTypeface(currentGlobalOrDefault(), Typeface.BOLD);
		if (status.dirName == null) {
			value.setText(R.string.chizu_exim_dir_unset_page);
			value.setTextColor(role("warning_text"));
		} else {
			value.setText(status.dirName);
			value.setTextColor(color(ChizuTheme.Slot.ACCENT));
		}
		rowIcon(value, "", ChizuRowIcons.DIRECTORY);
		box.addView(value);

		TextView statusLine = new TextView(requireContext());
		statusLine.setText(status.message);
		statusLine.setTextSize(13);
		statusLine.setTextColor(status.warn ? role("warning_text") : color(ChizuTheme.Slot.ACCENT));
		applyGlobalFont(statusLine);
		box.addView(statusLine);

		body.addView(box);
	}

	private void addEximOpenRow(int level) {
		// the section's one panel: its main pill (+067)
		addPillRow(getString(R.string.chizu_exim_open), getString(R.string.chizu_exim_open_descr), level,
				true, true, v -> exim.showPanel());
	}

	private interface SwitchListener {
		void onChanged(boolean checked);
	}

	private void addSwitchRow(int titleRes, int descrRes, int level, boolean checked, SwitchListener listener) {
		LinearLayout row = tightRow(level);
		row.addView(stackedLabels(getString(titleRes), getString(descrRes)));
		ruled(row);

		SwitchCompat toggle = flatSwitch();
		toggle.setChecked(checked);
		toggle.setOnCheckedChangeListener((button, isChecked) -> listener.onChanged(isChecked));
		row.addView(toggle);

		row.setOnClickListener(v -> toggle.toggle());
		body.addView(row);
	}

	// the automation gate lives with the backup rows it drives — 保存復元 contract, §2
	private void addAutomationSwitchRow(int level) {
		LinearLayout row = tightRow(level);
		row.addView(stackedLabels(getString(R.string.chizu_automation),
				getString(R.string.chizu_automation_descr)));
		ruled(row);

		SwitchCompat toggle = flatSwitch();
		toggle.setChecked(ChizuAutomation.isEnabled(requireContext()));
		toggle.setOnCheckedChangeListener(
				(button, checked) -> ChizuAutomation.setEnabled(requireContext(), checked));
		row.addView(toggle);

		row.setOnClickListener(v -> toggle.toggle());
		body.addView(row);
	}

	/**
	 * 「Use authorization token?」 — default OFF. Off means any sister app may drive the automation;
	 * on means a caller must also present the token below. The data door checks the caller's package
	 * name, uid and signing certificate either way.
	 */
	private void addAutomationRequireTokenRow(int level) {
		LinearLayout row = tightRow(level);
		row.addView(stackedLabels(getString(R.string.chizu_automation_require_token),
				getString(R.string.chizu_automation_require_token_descr)));
		ruled(row);

		SwitchCompat toggle = flatSwitch();
		toggle.setChecked(ChizuAutomation.isTokenRequired(requireContext()));
		toggle.setOnCheckedChangeListener((button, checked) -> {
			ChizuAutomation.setTokenRequired(requireContext(), checked);
			// the token row appears and disappears with this switch — posted rather than run here,
			// so the rows are not rebuilt underneath the touch that is still being dispatched
			row.post(this::buildRows);
		});
		row.addView(toggle);

		row.setOnClickListener(v -> toggle.toggle());
		body.addView(row);
	}

	private void addAutomationTokenRow(int level) {
		LinearLayout row = tightRow(level);
		String token = ChizuAutomation.getToken(requireContext());

		LinearLayout labels = stackedLabels(getString(R.string.chizu_automation_token),
				ChizuAutomation.abbreviate(token));
		((TextView) labels.getChildAt(1)).setTextColor(color(ChizuTheme.Slot.ACCENT));
		((TextView) labels.getChildAt(1)).setTypeface(Typeface.MONOSPACE);
		row.addView(labels);
		ruled(row);

		// an action in place after a confirmation: a regular pill, no ›
		TextView regenerate = pill(getString(R.string.chizu_automation_regenerate), false, false);
		regenerate.setTextSize(14);
		regenerate.setOnClickListener(v -> pillDialog(new AlertDialog.Builder(requireActivity())
				.setMessage(R.string.chizu_automation_regenerate_confirm)
				.setPositiveButton(R.string.shared_string_ok, (dialog, which) -> {
					ChizuAutomation.regenerate(requireContext());
					buildRows();
					Toast.makeText(requireContext(), R.string.chizu_automation_regenerated,
							Toast.LENGTH_LONG).show();
				})
				.setNegativeButton(R.string.shared_string_cancel, null)
				.show()));
		row.addView(regenerate);

		row.setOnClickListener(v -> copyToken(token));
		body.addView(row);
	}

	private void copyToken(@NonNull String token) {
		ClipboardManager clipboard =
				(ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
		if (clipboard == null) {
			return;
		}
		clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.chizu_automation_token), token));
		Toast.makeText(requireContext(), R.string.chizu_automation_token_copied, Toast.LENGTH_SHORT).show();
	}

	/** A weighted title + description column, as the tappable rows use. */
	private LinearLayout stackedLabels(@NonNull String title, @NonNull String description) {
		LinearLayout labels = new LinearLayout(requireContext());
		labels.setOrientation(LinearLayout.VERTICAL);
		labels.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView titleView = new TextView(requireContext());
		titleView.setText(title);
		titleView.setTextSize(16);
		titleView.setTextColor(role("row_label"));
		titleView.setTypeface(currentGlobalOrDefault(), Typeface.BOLD); // +067: bold label over its explanation
		int gutter = rowIcon(titleView, title, ChizuRowIcons.SETTING);
		labels.addView(titleView);

		TextView descrView = new TextView(requireContext());
		descrView.setText(description);
		descrView.setTextSize(13);
		descrView.setTextColor(role("row_note"));
		applyGlobalFont(descrView);
		descrView.setPaddingRelative(gutter, 0, 0, 0); // under the label's text, not under its icon
		labels.addView(descrView);

		return labels;
	}

	/** Rebuilds the page (directory status changed, colors imported, …). */
	void refreshPage() {
		if (getView() != null) {
			buildRows();
		}
	}

	/** Closes this settings page (the end of the export/import close chain). */
	void closePage() {
		if (getParentFragment() instanceof ChizuUiDialog dialog) {
			dialog.dismiss();
			return;
		}
		FragmentActivity activity = getActivity();
		if (activity != null) {
			activity.getSupportFragmentManager().popBackStack();
		}
	}

	private void addColorRow(ChizuTheme.Slot slot, int level) {
		LinearLayout row = tightRow(level);

		TextView label = itemLabel(getString(slot.labelRes), ChizuRowIcons.COLOR);
		row.addView(label);

		View swatch = new View(requireContext());
		LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(30), dp(22));
		swatch.setLayoutParams(params);
		setSwatch(swatch, color(slot));
		row.addView(swatch);

		row.setOnClickListener(v -> ChizuColorPickerDialog.show(requireActivity(), color(slot),
				ChizuTheme.isOverridden(requireContext(), slot),
				new ChizuColorPickerDialog.Callback() {
					@Override
					public void onColorPicked(int picked) {
						ChizuTheme.setColor(requireContext(), slot, picked);
						buildRows();
					}

					@Override
					public void onReset() {
						ChizuTheme.clearColor(requireContext(), slot);
						buildRows();
					}
				}));
		body.addView(row);
	}

	private void addFontFamilyRow(int level) {
		LinearLayout row = tightRow(level);
		row.addView(itemLabel(getString(R.string.chizu_font_family)));

		TextView value = valueLabel();
		String family = ChizuFonts.getGlobalFamily();
		value.setText(familyDisplayName(family));
		// render the current choice in its own glyphs
		value.setTypeface(ChizuFonts.typefaceFor(requireContext(), family));
		row.addView(value);

		row.setOnClickListener(v -> ChizuFontPickerDialog.show(requireActivity(), ChizuFonts.getGlobalFamily(),
				new ChizuFontPickerDialog.Callback() {
					@Override
					public void onFontPicked(@NonNull String fileName) {
						ChizuFonts.setGlobalFamily(fileName);
						buildRows();
					}

					@Override
					public void onAddFont() {
						fontImportLauncher.launch(new String[] {"*/*"});
					}
				}));
		body.addView(row);
	}

	private void addFontWeightRow(int level) {
		LinearLayout row = tightRow(level);
		row.addView(itemLabel(getString(R.string.chizu_font_weight)));

		TextView value = valueLabel();
		int weight = ChizuFonts.getGlobalWeight();
		value.setText(weight > 0 ? String.valueOf(weight) : getString(R.string.chizu_weight_default));
		row.addView(value);

		row.setOnClickListener(v -> {
			String[] labels = {getString(R.string.chizu_weight_default),
					"100", "200", "300", "400", "500", "600", "700", "800", "900"};
			int[] weights = {0, 100, 200, 300, 400, 500, 600, 700, 800, 900};
			int checked = 0;
			for (int i = 0; i < weights.length; i++) {
				if (weights[i] == weight) {
					checked = i;
				}
			}
			pillDialog(new AlertDialog.Builder(requireActivity())
					.setSingleChoiceItems(labels, checked, (dialog, which) -> {
						ChizuFonts.setGlobalWeight(weights[which]);
						dialog.dismiss();
						buildRows();
					})
					.setNegativeButton(R.string.shared_string_cancel, null)
					.show());
		});
		body.addView(row);
	}

	private TextView addSampleRow(int level) {
		TextView sample = new TextView(requireContext());
		sample.setPadding(indent(level), dp(2), dp(BASE_INSET_DP), dp(6));
		sample.setTextSize(18);
		sample.setText(R.string.chizu_font_sample);
		body.addView(sample);
		return sample;
	}

	private void refreshFontSample(TextView sample) {
		sample.setTextColor(color(ChizuTheme.Slot.TEXT));
		applyGlobalFont(sample);
	}

	private void addMapTextSizeRow(int level) {
		float current = settings.TEXT_SCALE.get();
		TextView sample = new TextView(requireContext());
		sample.setPadding(indent(level), 0, dp(BASE_INSET_DP), dp(4));
		sample.setText(R.string.chizu_font_sample);
		sample.setTextColor(color(ChizuTheme.Slot.TEXT_SECONDARY));
		sample.setTextSize(14 * current);

		addSliderRow(getString(R.string.chizu_map_text_size), level, 50, 200,
				Math.round(current * 100), "%", (value, preview) -> {
					settings.TEXT_SCALE.set(value / 100f);
					sample.setTextSize(14 * (value / 100f));
				}, null);
		body.addView(sample);
	}

	private void addMapButtonSliders(int level) {
		MapButtonsHelper buttonsHelper = app.getMapButtonsHelper();

		int sizeValue = buttonsHelper.getDefaultSizePref().get();
		int cornerValue = buttonsHelper.getDefaultCornerRadiusPref().get();
		float opacityValue = buttonsHelper.getDefaultOpacityPref().get();
		int size = sizeValue > 0 ? sizeValue : 48;
		int corner = cornerValue >= 0 ? cornerValue : 36;
		int opacity = Math.round((opacityValue >= 0 ? opacityValue : 1f) * 100);

		addSliderRow(getString(R.string.chizu_map_button_size), level, 32, 72, size, " dp",
				(value, preview) -> {
					buttonsHelper.getDefaultSizePref().set(value);
					updateButtonPreview(preview);
				}, this::updateButtonPreview);
		addSliderRow(getString(R.string.chizu_map_button_roundness), level, 0, 36, corner, " dp",
				(value, preview) -> {
					buttonsHelper.getDefaultCornerRadiusPref().set(value);
					updateButtonPreview(preview);
				}, this::updateButtonPreview);
		addSliderRow(getString(R.string.chizu_map_button_opacity), level, 0, 100, opacity, "%",
				(value, preview) -> {
					buttonsHelper.getDefaultOpacityPref().set(value / 100f);
					updateButtonPreview(preview);
				}, this::updateButtonPreview);
	}

	private void updateButtonPreview(@NonNull View preview) {
		MapButtonsHelper buttonsHelper = app.getMapButtonsHelper();
		int sizeValue = buttonsHelper.getDefaultSizePref().get();
		int cornerValue = buttonsHelper.getDefaultCornerRadiusPref().get();
		float opacityValue = buttonsHelper.getDefaultOpacityPref().get();
		int sizePx = dp(sizeValue > 0 ? Math.min(sizeValue, 48) : 48);

		GradientDrawable drawable = new GradientDrawable();
		int background = color(ChizuTheme.Slot.MAP_BUTTON_BACKGROUND);
		int alpha = Math.round((opacityValue >= 0 ? opacityValue : 1f) * 255);
		drawable.setColor((background & 0x00FFFFFF) | (alpha << 24));
		drawable.setStroke(dp(1), color(ChizuTheme.Slot.DIVIDER));
		drawable.setCornerRadius(dp(cornerValue >= 0 ? cornerValue : 36));

		ViewGroup.LayoutParams params = preview.getLayoutParams();
		params.width = sizePx;
		params.height = sizePx;
		preview.setLayoutParams(params);
		preview.setBackground(drawable);
	}

	private interface SliderListener {
		void onChanged(int value, @NonNull View preview);
	}

	private interface PreviewConfigurator {
		void configure(@NonNull View preview);
	}

	private void addSliderRow(String label, int level, int min, int max, int current,
			String unit, SliderListener listener, @Nullable PreviewConfigurator previewConfigurator) {
		addSliderRow(label, level, min, max, current, v -> String.format(Locale.US, "%d%s", v, unit), listener, previewConfigurator);
	}

	/** A measure of the filter look: a slider over its steps, shown in its own unit. */
	private void addMeasureRow(@NonNull ChizuFilterStyle.Measure m) {
		addSliderRow(getString(m.labelRes), 1, 0, Math.round((m.max - m.min) / m.step),
				Math.round((ChizuFilterStyle.get(requireContext(), m) - m.min) / m.step),
				v -> {
					float value = m.min + v * m.step;
					String digits = value == Math.rint(value) ? String.valueOf(Math.round(value))
							: String.format(Locale.US, "%.2f", value).replaceAll("0+$", "");
					return digits + ("%".equals(m.unit) ? "%" : " " + m.unit);
				},
				(v, preview) -> ChizuFilterStyle.set(requireContext(), m, m.min + v * m.step), null);
	}

	private void addSliderRow(String label, int level, int min, int max, int current,
			@NonNull java.util.function.IntFunction<String> shown, SliderListener listener,
			@Nullable PreviewConfigurator previewConfigurator) {
		LinearLayout row = tightRow(level);

		TextView labelView = itemLabel(label);
		labelView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.55f));
		row.addView(labelView);

		SeekBar seekBar = new SeekBar(requireContext());
		ChizuPills.styleSlider(seekBar);
		seekBar.setMax(max - min);
		seekBar.setProgress(current - min);
		seekBar.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.45f));
		row.addView(seekBar);

		TextView value = valueLabel();
		value.setMinWidth(dp(52));
		value.setGravity(Gravity.END);
		value.setText(shown.apply(current));
		row.addView(value);

		View preview = new View(requireContext());
		LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(dp(30), dp(30));
		previewParams.setMarginStart(dp(8));
		preview.setLayoutParams(previewParams);
		if (previewConfigurator != null) {
			previewConfigurator.configure(preview);
			row.addView(preview);
		}

		seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
				int newValue = min + progress;
				value.setText(shown.apply(newValue));
				listener.onChanged(newValue, preview);
			}

			@Override
			public void onStartTrackingTouch(SeekBar bar) {
			}

			@Override
			public void onStopTrackingTouch(SeekBar bar) {
			}
		});
		body.addView(row);
	}

	/** One collapsible heading per road type, a slider per limit under it; 0 is OsmAnd's own speed. */
	private void addSpeedGroups(@ColorInt int accent) {
		String group = null;
		LinearLayout rows = null;
		java.util.Map<LinearLayout, java.util.List<ChizuSpeeds.Row>> pending = new java.util.HashMap<>();
		for (ChizuSpeeds.Row r : ChizuSpeeds.ROWS) {
			if (!r.group.equals(group)) {
				group = r.group;
				rows = new LinearLayout(requireContext());
				pending.put(rows, new java.util.ArrayList<>());
				rows.setOrientation(LinearLayout.VERTICAL);
				rows.setVisibility(View.GONE);
				LinearLayout header = tightRow(1);
				String title = getString(ChizuSpeeds.groupRes(group));
				TextView label = itemLabel("▸ " + title, null); // a sub-heading that folds, not a row
				label.setTextColor(role("subheading"));
				label.setTypeface(currentGlobalOrDefault(), Typeface.BOLD);
				header.addView(label);
				speedHeaders.put(group, header);
				// +103: a local for the group's own collapsible container — must not be named "body" (that is the
				// section's row target field; a blanket rename once made this add the container to itself)
				LinearLayout groupRows = rows;
				header.setOnClickListener(v -> {
					// the sliders are made on first opening, so the page itself opens fast
					java.util.List<ChizuSpeeds.Row> todo = pending.remove(groupRows);
					if (todo != null) {
						for (ChizuSpeeds.Row row : todo) {
							groupRows.addView(speedRow(row));
						}
					}
					boolean open = groupRows.getVisibility() != View.VISIBLE;
					groupRows.setVisibility(open ? View.VISIBLE : View.GONE);
					label.setText((open ? "▾ " : "▸ ") + title);
				});
				rows.setTag(ROWS);
				body.addView(header);
				body.addView(rows);
			}
			pending.get(rows).add(r);
		}
	}

	@NonNull
	private View speedRow(@NonNull ChizuSpeeds.Row r) {
		LinearLayout row = tightRow(2);
		TextView labelView = itemLabel(r.label(getResources()), ChizuRowIcons.SPEED);
		labelView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.5f));
		row.addView(labelView);

		SeekBar seekBar = new SeekBar(requireContext());
		ChizuPills.styleSlider(seekBar);
		seekBar.setMax(40); // 0 = OsmAnd, then 5 km/h steps to 200
		seekBar.setProgress(ChizuSpeeds.get(requireContext(), r) / 5);
		seekBar.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.5f));
		row.addView(seekBar);

		TextView value = valueLabel();
		value.setMinWidth(dp(84));
		value.setGravity(Gravity.END);
		value.setText(speedText(r, ChizuSpeeds.get(requireContext(), r)));
		row.addView(value);

		seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
				int kmh = progress * 5;
				value.setText(speedText(r, kmh));
				if (fromUser) {
					ChizuSpeeds.set(requireContext(), r, kmh);
				}
			}

			@Override
			public void onStartTrackingTouch(SeekBar bar) {
			}

			@Override
			public void onStopTrackingTouch(SeekBar bar) {
			}
		});
		// a long press goes back to the speed 白い熊 gave for the row
		row.setOnLongClickListener(v -> {
			ChizuSpeeds.set(requireContext(), r, r.preset);
			seekBar.setProgress(r.preset / 5);
			value.setText(speedText(r, r.preset));
			return true;
		});
		return row;
	}

	@NonNull
	private String speedText(@NonNull ChizuSpeeds.Row r, int kmh) {
		String osmand = r.osmand > 0 ? String.valueOf(r.osmand) : "—";
		if (kmh <= 0) {
			return "OsmAnd " + osmand;
		}
		if (r.limits.length == 0) {
			return kmh + getString(R.string.chizu_unit_kmh);
		}
		int plus = kmh - r.limits[0];
		return kmh + " (" + (plus >= 0 ? "+" : "−") + Math.abs(plus) + ")";
	}

	// ---------- Diagnostics section ----------

	private void addDiagRows(@ColorInt int accent) {
		java.io.File dir = ChizuDiag.dir(requireContext());
		addNoteRow(getString(R.string.chizu_diag_note, dir == null ? "?" : dir.getAbsolutePath()), 1);
		addNoteRow(R.string.chizu_diag_notification_note, 1);
		addDiagSubgroup(R.string.chizu_diag_sub_position, accent,
				ChizuDiag.Group.LOCATION, ChizuDiag.Group.GNSS,
				ChizuDiag.Group.OFF_ROUTE, ChizuDiag.Group.ROADS);
		addDiagSubgroup(R.string.chizu_diag_sub_routing, accent, ChizuDiag.Group.ROUTING, ChizuDiag.Group.TRAFFIC);
		addDiagSubgroup(R.string.chizu_diag_sub_voice, accent, ChizuDiag.Group.VOICE);
		addDiagSubgroup(R.string.chizu_diag_sub_display, accent, ChizuDiag.Group.MAP, ChizuDiag.Group.CAR);
		addDiagSubgroup(R.string.chizu_diag_sub_app, accent, ChizuDiag.Group.UI, ChizuDiag.Group.PERF);

		addSubgroup(R.string.chizu_diag_sub_data, accent, 1);
		// counted off the main thread: reading every file's first line must not slow the page down
		TextView stored = new TextView(requireContext());
		stored.setText(R.string.chizu_diag_counting);
		stored.setTextSize(13);
		stored.setTextColor(role("row_note"));
		applyGlobalFont(stored);
		stored.setPadding(indent(2), dp(6), dp(BASE_INSET_DP), 0);
		body.addView(stored);
		Context c = requireContext().getApplicationContext();
		new Thread(() -> {
			ChizuDiag.Summary s = ChizuDiag.summarize(c);
			String text = s.files == 0 ? c.getString(R.string.chizu_diag_stored_none)
					: c.getString(R.string.chizu_diag_stored, files(app, s.files, s.bytes) + ", " + span(s.first, s.last));
			app.runInUIThread(() -> stored.setText(text));
		}, "chizu-diag-count").start();

		addSliderRow(getString(R.string.chizu_diag_keep), 2, 0, 60, ChizuDiag.getKeepDays(c), getString(R.string.chizu_unit_days),
				(value, preview) -> {
					ChizuDiag.setKeepDays(c, value);
					diagCleanupDue = true;
				}, null);
		addNoteRow(R.string.chizu_diag_keep_note, 2);

		Uri last = ChizuDiag.getExportTree(c);
		addPillRow(getString(R.string.chizu_diag_export),
				getString(R.string.chizu_diag_export_descr, last == null ? "/sdcard/tmp" : treeLabel(last)), 2,
				false, true, v -> {
					if (ChizuDiag.files(requireContext()).isEmpty()) {
						Toast.makeText(requireContext(), R.string.chizu_diag_export_nothing, Toast.LENGTH_SHORT).show();
						return;
					}
					Uri tree = ChizuDiag.getExportTree(requireContext());
					Uri initial = tree != null ? tree
							: Uri.fromFile(new java.io.File(android.os.Environment.getExternalStorageDirectory(), "tmp"));
					diagExportLauncher.launch(initial);
				});
		addPillRow(getString(R.string.chizu_diag_share), getString(R.string.chizu_diag_share_descr), 2,
				false, true, v -> {
			android.content.Intent share = ChizuDiag.shareIntent(requireContext());
			if (share == null) {
				Toast.makeText(requireContext(), R.string.chizu_diag_export_nothing, Toast.LENGTH_SHORT).show();
			} else {
				ChizuShare.show(requireActivity(), share);
			}
		});
		addPillRow(getString(R.string.chizu_diag_purge), getString(R.string.chizu_diag_purge_descr), 2,
				false, false, v -> confirmDiagPurge());
	}

	private void addDiagSubgroup(int labelRes, @ColorInt int accent, ChizuDiag.Group... groups) {
		addSubgroup(labelRes, accent, 1);
		for (ChizuDiag.Group g : groups) {
			addSwitchRow(g.titleRes, g.descrRes, 2, ChizuDiag.isOn(g),
					checked -> ChizuDiag.set(requireContext(), g, checked));
		}
	}

	/**
	 * 白い熊 地図 +067: a row that does something when tapped — an outlined pill as wide as its label (› when it
	 * opens something), its explanation beneath in dim gold, aligned with the label; a left rule spans both.
	 * Level 0: the page-wide row right under the title.
	 */
	private void addPillRow(@NonNull String title, @Nullable String descr, int level, boolean main, boolean opens,
			@NonNull View.OnClickListener listener) {
		addPillRow(title, descr, level, main, opens, null, listener);
	}

	private void addPillRow(@NonNull String title, @Nullable String descr, int level, boolean main, boolean opens,
			@Nullable ChizuRowIcons.Spec spec, @NonNull View.OnClickListener listener) {
		LinearLayout row = new LinearLayout(requireContext());
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setPadding(level == 0 ? dp(SECTION_INSET_DP) : indent(level), dp(3), dp(BASE_INSET_DP), dp(3));

		LinearLayout box = new LinearLayout(requireContext());
		box.setOrientation(LinearLayout.VERTICAL);
		box.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView pill = pill(title, main, opens, spec);
		pill.setOnClickListener(listener);
		box.addView(pill, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		if (descr != null) {
			TextView d = new TextView(requireContext());
			d.setText(descr);
			d.setTextSize(13);
			d.setTextColor(role("row_note"));
			applyGlobalFont(d);
			d.setPadding(pill.getCompoundPaddingLeft(), dp(2), 0, 0); // under the label's text, not the pill's edge or its icon
			box.addView(d);
		}
		row.addView(box);
		if (descr != null && level > 0) {
			ruled(row);
		}
		body.addView(row);
	}

	/** The pill itself: 3 dp + bold for the main action, 1.25 dp + normal otherwise; never filled. */
	@NonNull
	private TextView pill(@NonNull String title, boolean main, boolean opens) {
		return pill(title, main, opens, null);
	}

	/** {@code spec}: the pill's icon when the table does not name its title. A pill that deletes is red. */
	@NonNull
	private TextView pill(@NonNull String title, boolean main, boolean opens, @Nullable ChizuRowIcons.Spec spec) {
		ChizuRowIcons.Spec known = rowIcons.get(title);
		if (known != null) {
			spec = known;
		} else if (spec == null) {
			spec = ChizuRowIcons.SETTING;
		}
		// a destructive action lends its red to frame and label, still unfilled
		boolean deletes = spec.role == ChizuRowIcons.Role.DELETE;
		int ink = deletes ? spec.role.color(requireContext()) : role("pill_text");
		TextView pill = new TextView(requireContext());
		pill.setText(opens ? title + "  ›" : title);
		pill.setTextSize(16);
		pill.setTextColor(ink);
		pill.setTypeface(currentGlobalOrDefault(), main ? Typeface.BOLD : Typeface.NORMAL);
		pill.setPadding(dp(16), dp(9), dp(16), dp(9));
		pill.setBackground(ChizuPills.drawable(requireContext(), deletes ? ink : role("pill_frame"),
				role("pill_ground"), main));
		ChizuRowIcons.set(pill, spec.icon, spec.role.color(requireContext()), true); // the icon inside the pill, at its left
		pill.setClickable(true);
		pill.setFocusable(true);
		return pill;
	}

	/** A thin dim-gold rule down the item's left edge, ~10 dp before its text (rows that carry an explanation). */
	private void ruled(@NonNull LinearLayout row) {
		View rule = new View(requireContext());
		rule.setBackgroundColor(role("row_rule"));
		LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(2), ViewGroup.LayoutParams.MATCH_PARENT);
		params.setMarginEnd(dp(10));
		row.addView(rule, 0, params);
		row.setPadding(Math.max(0, row.getPaddingLeft() - dp(12)), row.getPaddingTop(),
				row.getPaddingRight(), row.getPaddingBottom());
	}

	@NonNull
	private SwitchCompat flatSwitch() {
		// 白い熊 地図 +090: the theme's outlined switch — an outline with a dot, never filled
		return ChizuMenuPills.newSwitch(requireContext(), false);
	}

	/** Shown dialogs get the pill buttons: the positive one the main pill. */
	private void pillDialog(@NonNull AlertDialog dialog) {
		pillDialog(dialog, false);
	}

	/** {@code deletes}: the main pill lends the warning red to frame and label. */
	private void pillDialog(@NonNull AlertDialog dialog, boolean deletes) {
		ChizuPills.styleDialog(dialog);
		ChizuPills.styleButton(dialog.getButton(AlertDialog.BUTTON_POSITIVE), true, deletes);
	}

	private void onDiagExportDirChosen(@Nullable Uri tree) {
		if (tree == null) {
			return;
		}
		Context c = requireContext().getApplicationContext();
		ChizuDiag.setExportTree(c, tree);
		int count = ChizuDiag.files(c).size();
		String where = treeLabel(tree);
		new Thread(() -> {
			String message;
			try {
				String sub = ChizuDiag.export(c, tree);
				message = c.getString(R.string.chizu_diag_export_done, count, where + "/" + sub);
			} catch (Exception e) {
				message = c.getString(R.string.chizu_diag_export_failed, String.valueOf(e.getMessage()));
			}
			String m = message;
			app.runInUIThread(() -> {
				Toast.makeText(c, m, Toast.LENGTH_LONG).show();
				if (isAdded()) {
					buildRows();
				}
			});
		}, "chizu-diag-export").start();
	}

	private void confirmDiagPurge() {
		ChizuDiag.Summary s = ChizuDiag.summarize(requireContext());
		if (s.files == 0) {
			Toast.makeText(requireContext(), R.string.chizu_diag_stored_none, Toast.LENGTH_SHORT).show();
			return;
		}
		StringBuilder msg = new StringBuilder();
		for (java.util.Map.Entry<String, long[]> k : s.kinds.entrySet()) {
			long[] v = k.getValue();
			int label = "drive".equals(k.getKey()) ? R.string.chizu_diag_kind_drive
					: "roads".equals(k.getKey()) ? R.string.chizu_diag_kind_roads : R.string.chizu_diag_kind_other;
			msg.append(getString(label)).append(": ").append(files(app, (int) v[0], v[1])).append(",\n    ")
					.append(span(v[2], v[3])).append("\n");
		}
		msg.append("\n");
		java.text.SimpleDateFormat day = new java.text.SimpleDateFormat("EEE yyyy-MM-dd", app.getLocaleHelper().getPreferredLocale() == null
				? Locale.getDefault() : app.getLocaleHelper().getPreferredLocale());
		java.text.SimpleDateFormat time = new java.text.SimpleDateFormat("HH:mm", Locale.US);
		for (long[] d : s.days.values()) {
			msg.append(day.format(new java.util.Date(d[0]))).append("  ")
					.append(time.format(new java.util.Date(d[0]))).append("–")
					.append(time.format(new java.util.Date(d[1]))).append("\n");
		}
		msg.append("\n").append(files(app, s.files, s.bytes)).append(", ").append(span(s.first, s.last)).append(".");
		pillDialog(new AlertDialog.Builder(requireActivity())
				.setTitle(R.string.chizu_diag_purge_title)
				.setMessage(msg.toString())
				.setPositiveButton(R.string.chizu_diag_purge_button, (dialog, which) -> {
					int n = ChizuDiag.purge(requireContext());
					Toast.makeText(requireContext(), getString(R.string.chizu_diag_purge_done, n), Toast.LENGTH_SHORT).show();
					buildRows();
				})
				.setNegativeButton(R.string.shared_string_cancel, null)
				.show(), true);
	}

	@NonNull
	private static String files(@NonNull Context c, int count, long bytes) {
		return c.getResources().getQuantityString(R.plurals.chizu_diag_files, count, count,
				String.format(Locale.US, "%.1f", bytes / 1048576.0));
	}

	@NonNull
	private static String span(long first, long last) {
		java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
		return f.format(new java.util.Date(first)) + " – " + f.format(new java.util.Date(last));
	}

	/** “/sdcard/tmp” for a tree on the phone's storage, else the tree's own name. */
	@NonNull
	private String treeLabel(@NonNull Uri tree) {
		return ChizuFiles.label(tree);
	}

	private void addResetRow(int level) {
		// acts in place after a confirmation: a regular pill, no ›
		addPillRow(getString(R.string.chizu_reset_all), null, level, false, false,
				v -> pillDialog(new AlertDialog.Builder(requireActivity())
						.setMessage(R.string.chizu_reset_all_confirm)
						.setPositiveButton(R.string.shared_string_ok, (dialog, which) -> {
							ChizuTheme.clearAll(requireContext());
							ChizuFonts.setGlobalFamily("");
							ChizuFonts.setGlobalWeight(0);
							buildRows();
						})
						.setNegativeButton(R.string.shared_string_cancel, null)
						.show()));
	}

	private void addNoteRow(int labelRes, int level) {
		addNoteRow(getString(labelRes), level);
	}

	private void addNoteRow(@NonNull String label, int level) {
		TextView note = new TextView(requireContext());
		note.setText(label);
		note.setTextSize(13);
		note.setTextColor(role("row_note"));
		applyGlobalFont(note);
		note.setPadding(indent(level), dp(6), dp(BASE_INSET_DP), 0);
		body.addView(note);
	}

	// ---------- helpers ----------

	private LinearLayout tightRow(int level) {
		LinearLayout row = new LinearLayout(requireContext());
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		// tight: minimal vertical padding (2 dp, black-yellow skill), deep start indent per level
		row.setPadding(indent(level), dp(2), dp(BASE_INSET_DP), dp(2));
		TypedValue out = new TypedValue();
		requireContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, out, true);
		row.setBackgroundResource(out.resourceId);
		return row;
	}

	private TextView itemLabel(String label) {
		return itemLabel(label, ChizuRowIcons.SETTING);
	}

	/** {@code fallback}: the icon of a row whose title the table does not name; null for a row without one. */
	private TextView itemLabel(String label, @Nullable ChizuRowIcons.Spec fallback) {
		TextView view = new TextView(requireContext());
		view.setText(label);
		view.setTextSize(16);
		view.setTextColor(role("row_label"));
		applyGlobalFont(view);
		rowIcon(view, label, fallback);
		view.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		return view;
	}

	private TextView valueLabel() {
		TextView view = new TextView(requireContext());
		view.setTextSize(15);
		view.setTextColor(role("row_value"));
		applyGlobalFont(view);
		return view;
	}

	private void setSwatch(View view, @ColorInt int fill) {
		GradientDrawable drawable = new GradientDrawable();
		drawable.setColor(fill);
		drawable.setStroke(Math.max(1, dp(1)), role("swatch_frame"));
		drawable.setCornerRadius(dp(4));
		view.setBackground(drawable);
	}

	/**
	 * 5.6.0+003: the row's icon at the start of its label, coloured by what the row does and sized by the
	 * label (black-yellow skill, “Row icons”). Returns the gutter, for what sits under the label's text.
	 */
	private int rowIcon(@NonNull TextView label, @NonNull String title, @Nullable ChizuRowIcons.Spec fallback) {
		ChizuRowIcons.Spec spec = rowIcons.get(title);
		if (spec == null) {
			spec = fallback;
		}
		return spec == null ? 0 : ChizuRowIcons.set(label, spec.icon, spec.role.color(requireContext()), true);
	}

	private void applyGlobalFont(TextView view) {
		Typeface global = ChizuFonts.getGlobalTypeface();
		if (global != null) {
			int style = view.getTypeface() != null ? view.getTypeface().getStyle() : Typeface.NORMAL;
			view.setTypeface(global, style);
		}
	}

	private Typeface currentGlobalOrDefault() {
		Typeface global = ChizuFonts.getGlobalTypeface();
		return global != null ? global : Typeface.DEFAULT;
	}

	private String familyDisplayName(String family) {
		if (family.isEmpty()) {
			return getString(R.string.chizu_font_system_default);
		}
		if (ChizuFonts.MONOSPACE.equals(family)) {
			return getString(R.string.chizu_font_monospace);
		}
		if (ChizuFonts.SERIF.equals(family)) {
			return getString(R.string.chizu_font_serif);
		}
		int dot = family.lastIndexOf('.');
		return dot > 0 ? family.substring(0, dot) : family;
	}

	private void onTagListChosen(@Nullable Uri uri) {
		if (uri == null) {
			return;
		}
		java.io.File file = ChizuFiles.isOwn() ? ChizuFiles.path(uri) : null;
		if (file == null || !file.isFile()) {
			Toast.makeText(requireContext(), R.string.chizu_tag_list_not_here, Toast.LENGTH_LONG).show();
			return;
		}
		net.osmand.plus.chizu.files.SkTagStore.store(requireContext(), file.getPath());
		buildRows();
	}

	/** The system's page where the access to all files is given, or taken back. */
	private void openAllFilesAccess() {
		android.content.Intent own = new android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
				Uri.parse("package:" + requireContext().getPackageName()));
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
			net.osmand.plus.utils.AndroidUtils.startActivityIfSafe(requireContext(), own);
		}
	}

	private void onFontImported(@Nullable Uri uri) {
		if (uri == null) {
			return;
		}
		String name = ChizuFonts.importFont(requireContext(), uri);
		if (name != null) {
			ChizuFonts.setGlobalFamily(name);
			buildRows();
		} else {
			Toast.makeText(requireContext(), R.string.chizu_font_import_failed, Toast.LENGTH_SHORT).show();
		}
	}

	/** The colour of one item, by its key in the role table. */
	@ColorInt
	private int role(@NonNull String key) {
		return ChizuRoles.color(requireContext(), key);
	}

	private int color(ChizuTheme.Slot slot) {
		return ChizuTheme.getColor(requireContext(), slot);
	}

	private int indent(int level) {
		// kxkb ladder: section rows at 72dp, sub-rows at 90dp
		return dp(level >= 2 ? 90 : 72);
	}

	private int dp(float value) {
		return (int) (value * density + 0.5f);
	}

	public static void showInstance(@NonNull FragmentActivity activity) {
		showInstance(activity, false);
	}

	/** 白い熊 地図 +088: opened at the Wi-Fi locator's section, from the position pill's menu. */
	public static void showWifiSection(@NonNull FragmentActivity activity) {
		showInstance(activity, false, true, false);
	}

	/** 白い熊 地図 +094: opened at the satellite receiver's section, from the position pill's menu. */
	public static void showGnssSection(@NonNull FragmentActivity activity) {
		showInstance(activity, false, false, true);
	}

	/** {@code speeds}: opened at “My driving speeds”, from the car profile's greyed-out Travel speed. */
	public static void showInstance(@NonNull FragmentActivity activity, boolean speeds) {
		showInstance(activity, speeds, false, false);
	}

	private static void showInstance(@NonNull FragmentActivity activity, boolean speeds, boolean wifi, boolean gnss) {
		FragmentManager manager = activity.getSupportFragmentManager();
		if (AndroidUtils.isFragmentCanBeAdded(manager, TAG)) {
			ChizuUiFragment fragment = new ChizuUiFragment();
			Bundle args = new Bundle();
			args.putBoolean(ARG_WIFI, wifi);
			args.putBoolean(ARG_GNSS, gnss);
			args.putBoolean(ARG_SPEEDS, speeds);
			fragment.setArguments(args);
			long touch = chizuTouchUptime; // onResume clears it, inside the transaction below
			fragment.chizuOpenTouch = touch;
			logOpenStep("showInstance begins", touch);
			manager.beginTransaction()
					.replace(R.id.fragmentContainer, fragment, TAG)
					.addToBackStack(TAG)
					.commitAllowingStateLoss();
			// at once, in this frame: a queued transaction waits behind the map's own work
			try {
				manager.executePendingTransactions();
			} catch (Exception ignored) {
			}
			logOpenStep("transaction executed", touch);
		}
	}
}
