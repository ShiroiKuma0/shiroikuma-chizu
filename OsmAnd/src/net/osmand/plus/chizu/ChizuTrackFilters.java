package net.osmand.plus.chizu;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentManager;

import net.osmand.plus.OsmandApplication;
import net.osmand.plus.R;
import net.osmand.plus.myplaces.tracks.MeasureUnitsFormatter;
import net.osmand.plus.myplaces.tracks.TracksSearchFilter;
import net.osmand.plus.myplaces.tracks.filters.FilterParamsAdapter;
import net.osmand.plus.myplaces.tracks.filters.viewholders.FilterDateViewHolder;
import net.osmand.plus.myplaces.tracks.filters.viewholders.FilterRangeViewHolder;
import net.osmand.plus.settings.enums.TracksSortMode;
import net.osmand.plus.utils.OsmAndFormatter;
import net.osmand.plus.utils.UiUtilities;
import net.osmand.shared.gpx.GpxParameter;
import net.osmand.shared.gpx.TrackItem;
import net.osmand.shared.gpx.filters.BaseTrackFilter;
import net.osmand.shared.gpx.filters.DateTrackFilter;
import net.osmand.shared.gpx.filters.ListTrackFilter;
import net.osmand.shared.gpx.filters.MeasureUnitType;
import net.osmand.shared.gpx.filters.OtherTrackFilter;
import net.osmand.shared.gpx.filters.OtherTrackParam;
import net.osmand.shared.gpx.filters.RangeTrackFilter;
import net.osmand.shared.gpx.filters.TrackFilterType;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 白い熊 地図 5.6.0+016: the filter look over the track search. The filters themselves stay OsmAnd's
 * ({@link TracksSearchFilter}), so a smart directory saved here is an ordinary one; this class shows them
 * as chips and panels. The directories are the exclusive states of the share bar.
 */
public final class ChizuTrackFilters implements ChizuFilterHead.Listener {

	/** The screen under the head. */
	public interface Host {
		@NonNull
		TracksSearchFilter trackFilter();

		int foundTracks();

		@NonNull
		TracksSortMode sortMode();

		void sortBy(@NonNull TracksSortMode mode);

		@NonNull
		FragmentManager pickerManager();

		boolean night();
	}

	private static final String RECORDING = "\u0001recording";
	private static final String ROOT = "\u0001root";
	private static final String SEVERAL = "\u0001several";

	private static final String SHOW_ONLY = "show";
	private static final String RANGE = "range";
	private static final String KIND = "kind";
	private static final String SENSORS = "sensors";
	private static final String SORT = "sort";

	private static final TrackFilterType[] RANGES = {TrackFilterType.LENGTH, TrackFilterType.DURATION,
			TrackFilterType.DATE_CREATION, TrackFilterType.AVERAGE_SPEED, TrackFilterType.MAX_SPEED,
			TrackFilterType.TIME_IN_MOTION, TrackFilterType.UPHILL, TrackFilterType.DOWNHILL,
			TrackFilterType.AVERAGE_ALTITUDE, TrackFilterType.MAX_ALTITUDE};
	private static final TrackFilterType[] KINDS = {TrackFilterType.ACTIVITY, TrackFilterType.CITY,
			TrackFilterType.COLOR, TrackFilterType.WIDTH};
	private static final TrackFilterType[] SENSOR = {TrackFilterType.AVERAGE_SENSOR_HEART_RATE,
			TrackFilterType.MAX_SENSOR_HEART_RATE, TrackFilterType.AVERAGE_SENSOR_CADENCE,
			TrackFilterType.MAX_SENSOR_CADENCE, TrackFilterType.AVERAGE_SENSOR_BICYCLE_POWER,
			TrackFilterType.MAX_SENSOR_BICYCLE_POWER, TrackFilterType.AVERAGE_SENSOR_TEMPERATURE,
			TrackFilterType.MAX_SENSOR_TEMPERATURE, TrackFilterType.AVERAGE_SENSOR_SPEED,
			TrackFilterType.MAX_SENSOR_SPEED};

	private static final Map<TrackFilterType, Integer> ICONS = new EnumMap<>(TrackFilterType.class);

	static {
		ICONS.put(TrackFilterType.LENGTH, R.drawable.ic_action_length);
		ICONS.put(TrackFilterType.DURATION, R.drawable.ic_action_time_span);
		ICONS.put(TrackFilterType.TIME_IN_MOTION, R.drawable.ic_action_time_span);
		ICONS.put(TrackFilterType.DATE_CREATION, R.drawable.ic_action_sort_date_1);
		ICONS.put(TrackFilterType.AVERAGE_SPEED, R.drawable.ic_action_speed);
		ICONS.put(TrackFilterType.MAX_SPEED, R.drawable.ic_action_speed);
		ICONS.put(TrackFilterType.UPHILL, R.drawable.ic_action_altitude_average);
		ICONS.put(TrackFilterType.DOWNHILL, R.drawable.ic_action_altitude_average);
		ICONS.put(TrackFilterType.AVERAGE_ALTITUDE, R.drawable.ic_action_altitude_average);
		ICONS.put(TrackFilterType.MAX_ALTITUDE, R.drawable.ic_action_altitude_average);
		ICONS.put(TrackFilterType.ACTIVITY, R.drawable.ic_action_activity);
		ICONS.put(TrackFilterType.CITY, R.drawable.ic_action_street_name);
		ICONS.put(TrackFilterType.COLOR, R.drawable.ic_action_appearance);
		ICONS.put(TrackFilterType.WIDTH, R.drawable.ic_action_width_limit);
		ICONS.put(TrackFilterType.AVERAGE_SENSOR_HEART_RATE, R.drawable.ic_action_sensor_heart_rate_outlined);
		ICONS.put(TrackFilterType.MAX_SENSOR_HEART_RATE, R.drawable.ic_action_sensor_heart_rate_outlined);
		ICONS.put(TrackFilterType.AVERAGE_SENSOR_CADENCE, R.drawable.ic_action_sensor_cadence_outlined);
		ICONS.put(TrackFilterType.MAX_SENSOR_CADENCE, R.drawable.ic_action_sensor_cadence_outlined);
		ICONS.put(TrackFilterType.AVERAGE_SENSOR_BICYCLE_POWER, R.drawable.ic_action_sensor_bicycle_power_outlined);
		ICONS.put(TrackFilterType.MAX_SENSOR_BICYCLE_POWER, R.drawable.ic_action_sensor_bicycle_power_outlined);
		ICONS.put(TrackFilterType.AVERAGE_SENSOR_TEMPERATURE, R.drawable.ic_action_sensor_temperature_outlined);
		ICONS.put(TrackFilterType.MAX_SENSOR_TEMPERATURE, R.drawable.ic_action_sensor_temperature_outlined);
	}

	private final OsmandApplication app;
	private final ChizuFilterHead head;
	private final Host host;
	/** The state that is not one of OsmAnd's own filters: the top directory alone, or the recording. */
	@Nullable
	private String ownState;
	private final Runnable refilter = this::filterNow;

	public ChizuTrackFilters(@NonNull OsmandApplication app, @NonNull ChizuFilterHead head, @NonNull Host host) {
		this.app = app;
		this.head = head;
		this.host = host;
		head.setListener(this);
	}

	/** Whether a smart directory can say what is on: it cannot hold the fork's own two states. */
	public boolean canSave() {
		return ownState == null;
	}

	/** A filter changed: the list follows a moment later, so that a dragged slider does not queue passes. */
	public void onFilterChanged() {
		head.removeCallbacks(refilter);
		head.postDelayed(refilter, 80);
	}

	private void filterNow() {
		host.trackFilter().filter();
		update();
	}

	// ---- the model

	public void update() {
		Context c = head.getContext();
		TracksSearchFilter filter = host.trackFilter();
		ChizuFilterModel m = new ChizuFilterModel();
		m.found = host.foundTracks();
		m.total = filter.getAllItems().size();
		addStates(c, filter, m);

		int green = ChizuFilterStyle.color(c, ChizuFilterStyle.GREEN);
		int lightBlue = ChizuFilterStyle.color(c, ChizuFilterStyle.LIGHT_BLUE);
		int orange = ChizuFilterStyle.color(c, ChizuFilterStyle.ORANGE);
		int rose = ChizuFilterStyle.color(c, ChizuFilterStyle.ROSE);
		int base = ChizuFilterStyle.color(c, ChizuFilterStyle.BASE);

		ChizuFilterModel.Group show = new ChizuFilterModel.Group(SHOW_ONLY, c.getString(R.string.chizu_fl_g_show_only),
				R.drawable.ic_action_folder_visible, green);
		addOther(c, filter, show, OtherTrackParam.VISIBLE_ON_MAP, R.string.chizu_fl_visible_on_map, R.drawable.ic_action_folder_visible);
		addOther(c, filter, show, OtherTrackParam.WITH_WAYPOINTS, R.string.chizu_fl_with_waypoints, R.drawable.ic_action_waypoint);
		addOther(c, filter, show, OtherTrackParam.HAS_VEHICLE_METRICS, R.string.chizu_fl_vehicle_data, R.drawable.ic_action_car_obd2);
		m.groups.add(show);
		addTypes(c, filter, m, RANGE, R.string.chizu_fl_g_range, R.drawable.ic_action_length, lightBlue, RANGES);
		addTypes(c, filter, m, KIND, R.string.chizu_fl_g_kind, R.drawable.ic_action_activity, orange, KINDS);
		addTypes(c, filter, m, SENSORS, R.string.chizu_fl_g_sensors, R.drawable.ic_action_sensor, rose, SENSOR);

		ChizuFilterModel.Group sort = new ChizuFilterModel.Group(SORT, c.getString(R.string.chizu_fl_group_sort),
				R.drawable.ic_action_sort, base);
		sort.sort = true;
		sort.defaultChip = "modified";
		TracksSortMode mode = host.sortMode();
		addSort(c, sort, "modified", R.string.sort_last_modified, R.drawable.ic_action_time, mode, TracksSortMode.LAST_MODIFIED, null);
		addSort(c, sort, "nearest", R.string.chizu_fl_sort_nearest, R.drawable.ic_action_nearby, mode, TracksSortMode.NEAREST, null);
		addSort(c, sort, "centre", R.string.chizu_fl_sort_map_centre, R.drawable.ic_action_nearest_map_center, mode, TracksSortMode.NEAREST_TO_MAP_CENTER, null);
		addSort(c, sort, "name", R.string.shared_string_name, R.drawable.ic_action_sort_by_name_ascending, mode, TracksSortMode.NAME_ASCENDING, TracksSortMode.NAME_DESCENDING);
		addSort(c, sort, "length", R.string.routing_attr_length_name, R.drawable.ic_action_length, mode, TracksSortMode.DISTANCE_DESCENDING, TracksSortMode.DISTANCE_ASCENDING);
		addSort(c, sort, "duration", R.string.duration, R.drawable.ic_action_time_span, mode, TracksSortMode.DURATION_DESCENDING, TracksSortMode.DURATION_ASCENDING);
		addSort(c, sort, "date", R.string.chizu_fl_sort_created, R.drawable.ic_action_sort_date_31, mode, TracksSortMode.DATE_DESCENDING, TracksSortMode.DATE_ASCENDING);
		m.groups.add(sort);

		m.defaultPins.add(ChizuFilterPrefs.pin(SHOW_ONLY, OtherTrackParam.VISIBLE_ON_MAP.name()));
		m.defaultPins.add(ChizuFilterPrefs.pin(SHOW_ONLY, OtherTrackParam.WITH_WAYPOINTS.name()));
		m.defaultPins.add(ChizuFilterPrefs.pin(RANGE, TrackFilterType.LENGTH.name()));
		m.defaultPins.add(ChizuFilterPrefs.pin(RANGE, TrackFilterType.DATE_CREATION.name()));
		m.defaultPins.add(ChizuFilterPrefs.pin(KIND, TrackFilterType.ACTIVITY.name()));
		head.setModel(m);
	}

	/** The first directory under the tracks' own, "" for a track that lies in none. */
	@NonNull
	private static String directory(@NonNull TrackItem item) {
		String dir = item.getDataItem() != null ? item.getDataItem().getParameter(GpxParameter.FILE_DIR) : null;
		return dir != null ? dir : "";
	}

	@NonNull
	private static String topDirectory(@NonNull TrackItem item) {
		String dir = directory(item);
		int cut = dir.indexOf('/');
		return cut > 0 ? dir.substring(0, cut) : dir;
	}

	private void addStates(@NonNull Context c, @NonNull TracksSearchFilter filter, @NonNull ChizuFilterModel m) {
		m.stateLabel = c.getString(R.string.chizu_fl_g_directory);
		m.stateIcon = R.drawable.ic_action_folder;
		int root = 0;
		int recording = 0;
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (TrackItem item : new ArrayList<>(filter.getAllItems())) {
			if (item.isShowCurrentTrack()) {
				recording++;
			} else {
				String dir = topDirectory(item);
				if (dir.isEmpty()) {
					root++;
				} else {
					counts.merge(dir, 1, Integer::sum);
				}
			}
		}
		List<String> selected = selectedDirectories(filter);
		String only = selected.size() == 1 ? selected.get(0) : null;
		if (only != null && !counts.containsKey(only)) {
			// the search was opened inside a deeper directory
			int inside = 0;
			for (TrackItem item : new ArrayList<>(filter.getAllItems())) {
				String dir = directory(item);
				if (dir.equals(only) || dir.startsWith(only + "/")) {
					inside++;
				}
			}
			counts.put(only, inside);
		}
		if (counts.isEmpty() && recording == 0) {
			return; // all tracks lie in one place: nothing to divide
		}
		List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
		sorted.sort((a, b) -> {
			int byCount = Integer.compare(b.getValue(), a.getValue());
			return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
		});
		int[] tones = {ChizuFilterStyle.color(c, ChizuFilterStyle.ORANGE), ChizuFilterStyle.color(c, ChizuFilterStyle.BLUE),
				ChizuFilterStyle.color(c, ChizuFilterStyle.GREEN), ChizuFilterStyle.color(c, ChizuFilterStyle.LIGHT_BLUE)};
		int i = 0;
		for (Map.Entry<String, Integer> e : sorted) {
			m.states.add(new ChizuFilterModel.State(e.getKey(), e.getKey().replace("/", " / "), R.drawable.ic_action_folder,
					tones[i++ % tones.length], e.getValue()));
		}
		if (root > 0) {
			m.states.add(new ChizuFilterModel.State(ROOT, c.getString(R.string.chizu_fl_root_directory), R.drawable.ic_action_folder,
					ChizuFilterStyle.color(c, ChizuFilterStyle.BASE), root));
		}
		if (recording > 0) {
			m.states.add(new ChizuFilterModel.State(RECORDING, c.getString(R.string.chizu_fl_recording_now), R.drawable.ic_action_track_recordable,
					ChizuFilterStyle.color(c, ChizuFilterStyle.ROSE), recording));
		}
		if (selected.size() > 1) {
			// a smart directory made of several
			m.states.add(new ChizuFilterModel.State(SEVERAL, c.getString(R.string.chizu_fl_several_directories, selected.size()),
					R.drawable.ic_action_folder, ChizuFilterStyle.color(c, ChizuFilterStyle.BASE), 0));
		}
		m.chosenState = ownState != null ? ownState : only != null ? only : selected.size() > 1 ? SEVERAL : null;
	}

	/** The chosen directories; the top one, "", means every track and counts as none. */
	@NonNull
	private static List<String> selectedDirectories(@NonNull TracksSearchFilter filter) {
		BaseTrackFilter f = filter.getFilterByType(TrackFilterType.FOLDER);
		List<String> selected = new ArrayList<>();
		if (f instanceof ListTrackFilter list) {
			selected.addAll(list.getSelectedItems());
			if (selected.contains("")) {
				selected.clear();
			}
		}
		return selected;
	}

	private void addOther(@NonNull Context c, @NonNull TracksSearchFilter filter, @NonNull ChizuFilterModel.Group group,
			@NonNull OtherTrackParam param, @StringRes int label, @DrawableRes int icon) {
		if (filter.getFilterByType(TrackFilterType.OTHER) instanceof OtherTrackFilter other) {
			group.add(new ChizuFilterModel.Chip(param.name(), c.getString(label), icon, group.color).on(other.isParamSelected(param)));
		}
	}

	private void addTypes(@NonNull Context c, @NonNull TracksSearchFilter filter, @NonNull ChizuFilterModel m,
			@NonNull String id, @StringRes int label, @DrawableRes int icon, int color, @NonNull TrackFilterType[] types) {
		ChizuFilterModel.Group group = new ChizuFilterModel.Group(id, c.getString(label), icon, color);
		for (TrackFilterType type : types) {
			BaseTrackFilter f = filter.getFilterByType(type);
			if (f == null || !f.isValid()) {
				continue;
			}
			Integer typeIcon = ICONS.get(type);
			ChizuFilterModel.Chip chip = new ChizuFilterModel.Chip(type.name(), type.getName(),
					typeIcon != null ? typeIcon : R.drawable.ic_action_speed, color).on(f.isEnabled()).panel();
			chip.help = c.getString(R.string.chizu_fl_panel_help, type.getName());
			if (f.isEnabled()) {
				chip.tokenLabel = describe(c, f);
			}
			group.add(chip);
		}
		if (!group.chips.isEmpty()) {
			m.groups.add(group);
		}
	}

	private void addSort(@NonNull Context c, @NonNull ChizuFilterModel.Group group, @NonNull String id, @StringRes int label,
			@DrawableRes int icon, @NonNull TracksSortMode now, @NonNull TracksSortMode first, @Nullable TracksSortMode second) {
		String name = c.getString(label);
		boolean on = now == first || now == second;
		ChizuFilterModel.Chip chip = new ChizuFilterModel.Chip(id, name, icon, group.color).on(on);
		chip.pinnable = false;
		chip.help = c.getString(second != null ? R.string.chizu_fl_sort_flip_help : R.string.chizu_fl_sort_help, name);
		if (on && second != null) {
			String shown = name + (now.name().endsWith("_ASCENDING") ? " ↑" : " ↓");
			chip.chipLabel = shown;
			chip.tokenLabel = shown;
		}
		group.add(chip);
	}

	// ---- what is on, in words

	@NonNull
	private CharSequence describe(@NonNull Context c, @NonNull BaseTrackFilter f) {
		String name = f.getTrackFilterType().getName();
		if (f instanceof RangeTrackFilter<?> range) {
			MeasureUnitType unit = f.getTrackFilterType().getMeasureUnitType();
			String from = value(unit, String.valueOf(range.getValueFrom()));
			String to = value(unit, String.valueOf(range.getValueTo()));
			String text = c.getString(R.string.chizu_fl_range_token, name, from, to);
			String label = unit == MeasureUnitType.TIME_DURATION ? "" : MeasureUnitsFormatter.INSTANCE.getUnitsLabel(app, unit);
			return label.isEmpty() ? text : text + " " + label;
		} else if (f instanceof DateTrackFilter date) {
			DateFormat format = DateFormat.getDateInstance(DateFormat.SHORT);
			return c.getString(R.string.chizu_fl_range_token, name, format.format(new Date(date.getValueFrom())),
					format.format(new Date(date.getValueTo())));
		} else if (f instanceof ListTrackFilter list) {
			List<String> items = list.getSelectedItems();
			FilterParamsAdapter texts = new FilterParamsAdapter(app, list.getCollectionFilterParams());
			return items.size() == 1 ? name + ": " + texts.getItemText(items.get(0)) : name + ": " + items.size();
		}
		return name;
	}

	@NonNull
	private String value(@NonNull MeasureUnitType unit, @NonNull String value) {
		float shown = MeasureUnitsFormatter.INSTANCE.getFormattedValue(app, unit, value, null).valueSrc;
		return unit == MeasureUnitType.TIME_DURATION ? OsmAndFormatter.getFormattedDuration(Math.round(shown) * 60L, app)
				: String.valueOf(Math.round(shown));
	}

	// ---- the panels

	@NonNull
	private View panel(@NonNull BaseTrackFilter f) {
		Context c = head.getContext();
		LayoutInflater inflater = UiUtilities.getInflater(c, host.night());
		if (f instanceof RangeTrackFilter<?> range) {
			View view = inflater.inflate(R.layout.filter_range_item, head, false);
			new FilterRangeViewHolder(view, host.night()).bindView(range);
			return unfolded(view);
		} else if (f instanceof DateTrackFilter date) {
			View view = inflater.inflate(R.layout.filter_date_item, head, false);
			new FilterDateViewHolder(view, host.night()).bindView(date, host.pickerManager());
			return unfolded(view);
		}
		LinearLayout box = new LinearLayout(c);
		box.setOrientation(LinearLayout.VERTICAL);
		fillList(box, (ListTrackFilter) f);
		return head.scrollingPanel(box);
	}

	/** OsmAnd's own range row, always open: the chip above it is what folds it. */
	@NonNull
	private View unfolded(@NonNull View view) {
		View title = view.findViewById(R.id.title_container);
		title.performClick();
		title.setClickable(false);
		view.findViewById(R.id.explicit_indicator).setVisibility(View.GONE);
		view.setBackground(null);
		return view;
	}

	private void fillList(@NonNull LinearLayout box, @NonNull ListTrackFilter list) {
		Context c = box.getContext();
		box.removeAllViews();
		box.addView(head.panelTitle(list.getTrackFilterType().getName()));
		ChizuFlow flow = new ChizuFlow(c);
		flow.setChildSpacing(ChizuFilterStyle.dp(c, 2));
		box.addView(flow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		FilterParamsAdapter texts = new FilterParamsAdapter(app, list.getCollectionFilterParams());
		TrackFilterType type = list.getTrackFilterType();
		int orange = ChizuFilterStyle.color(c, ChizuFilterStyle.ORANGE);
		Integer icon = ICONS.get(type);
		for (String item : new ArrayList<>(list.getAllItems())) {
			int color = orange;
			if (type == TrackFilterType.COLOR && !item.isEmpty()) {
				try {
					color = Color.parseColor(item) | 0xFF000000;
				} catch (IllegalArgumentException ignored) {
					// not a colour written out: the group's own
				}
			}
			boolean on = list.isItemSelected(item);
			TextView chip = head.chip(texts.getItemText(item), icon != null ? icon : 0, color, list.getTracksCountForItem(item), on);
			chip.setOnClickListener(v -> {
				list.setItemSelected(item, !on);
				fillList(box, list);
			});
			flow.addView(chip);
		}
	}

	// ---- the head's calls

	@Override
	public void onClearAll() {
		TracksSearchFilter filter = host.trackFilter();
		for (BaseTrackFilter f : new ArrayList<>(filter.getCurrentFilters())) {
			if (f.getTrackFilterType() != TrackFilterType.NAME) {
				clear(f);
			}
		}
		setOwnState(null);
		host.sortBy(TracksSortMode.LAST_MODIFIED);
		onFilterChanged();
	}

	private static void clear(@NonNull BaseTrackFilter f) {
		if (f instanceof RangeTrackFilter<?> range) {
			range.clearValueFrom(true);
			range.clearValueTo(true);
		} else if (f instanceof DateTrackFilter date) {
			date.setValueFrom(date.getInitialValueFrom());
			date.setValueTo(date.getInitialValueTo());
		} else if (f instanceof ListTrackFilter list) {
			list.setSelectedItems(Collections.emptyList());
		} else if (f instanceof OtherTrackFilter other) {
			for (OtherTrackParam param : new ArrayList<>(other.getSelectedParams())) {
				other.setItemSelected(param, false);
			}
		}
	}

	private void setOwnState(@Nullable String state) {
		ownState = state;
		host.trackFilter().setChizuOnly(ROOT.equals(state) ? item -> !item.isShowCurrentTrack() && directory(item).isEmpty()
				: RECORDING.equals(state) ? TrackItem::isShowCurrentTrack : null);
	}

	@Override
	public void onState(@Nullable String state) {
		if (SEVERAL.equals(state)) {
			return; // it is what is on already
		}
		boolean own = ROOT.equals(state) || RECORDING.equals(state);
		setOwnState(own ? state : null);
		if (host.trackFilter().getFilterByType(TrackFilterType.FOLDER) instanceof ListTrackFilter list) {
			list.setSelectedItems(own || state == null ? Collections.emptyList() : Collections.singletonList(state));
		}
		onFilterChanged();
	}

	@Override
	public void onChip(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
		TracksSearchFilter filter = host.trackFilter();
		if (group.sort) {
			host.sortBy(sortMode(chip.id, host.sortMode()));
			update();
		} else if (SHOW_ONLY.equals(group.id)) {
			if (filter.getFilterByType(TrackFilterType.OTHER) instanceof OtherTrackFilter other) {
				other.setItemSelected(OtherTrackParam.valueOf(chip.id), chip.on == ChizuFilterModel.Chip.OFF);
				onFilterChanged();
			}
		} else {
			BaseTrackFilter f = filter.getFilterByType(TrackFilterType.valueOf(chip.id));
			if (f != null) {
				head.togglePanel(chip.id, () -> panel(f));
			}
		}
	}

	/** The mode behind a sort chip; tapped while it is on, the other way round. */
	@NonNull
	private static TracksSortMode sortMode(@NonNull String chip, @NonNull TracksSortMode now) {
		return switch (chip) {
			case "nearest" -> TracksSortMode.NEAREST;
			case "centre" -> TracksSortMode.NEAREST_TO_MAP_CENTER;
			case "name" -> now == TracksSortMode.NAME_ASCENDING ? TracksSortMode.NAME_DESCENDING : TracksSortMode.NAME_ASCENDING;
			case "length" -> now == TracksSortMode.DISTANCE_DESCENDING ? TracksSortMode.DISTANCE_ASCENDING : TracksSortMode.DISTANCE_DESCENDING;
			case "duration" -> now == TracksSortMode.DURATION_DESCENDING ? TracksSortMode.DURATION_ASCENDING : TracksSortMode.DURATION_DESCENDING;
			case "date" -> now == TracksSortMode.DATE_DESCENDING ? TracksSortMode.DATE_ASCENDING : TracksSortMode.DATE_DESCENDING;
			default -> TracksSortMode.LAST_MODIFIED;
		};
	}

	@Override
	public void onTokenRemoved(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
		if (group.sort) {
			host.sortBy(TracksSortMode.LAST_MODIFIED);
			update();
		} else if (SHOW_ONLY.equals(group.id)) {
			onChip(group, chip);
		} else {
			BaseTrackFilter f = host.trackFilter().getFilterByType(TrackFilterType.valueOf(chip.id));
			if (f != null) {
				clear(f);
			}
			if (chip.id.equals(head.openPanel())) {
				head.closePanel();
			}
			onFilterChanged();
		}
	}

	@Override
	public boolean onTokenTapped(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
		if (chip.panel && !chip.id.equals(head.openPanel())) {
			onChip(group, chip);
			return true;
		}
		return false;
	}
}
