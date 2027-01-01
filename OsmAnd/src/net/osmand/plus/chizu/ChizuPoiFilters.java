package net.osmand.plus.chizu;

import static net.osmand.data.Amenity.OPENING_HOURS;

import android.content.Context;
import android.os.AsyncTask;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import net.osmand.data.Amenity;
import net.osmand.data.QuadRect;
import net.osmand.osm.AbstractPoiType;
import net.osmand.osm.MapPoiTypes;
import net.osmand.osm.PoiAdditionalLabels;
import net.osmand.osm.PoiCategory;
import net.osmand.osm.PoiFilter;
import net.osmand.osm.PoiType;
import net.osmand.plus.OsmAndTaskManager;
import net.osmand.plus.OsmandApplication;
import net.osmand.plus.R;
import net.osmand.plus.poi.PoiUIFilter;
import net.osmand.plus.render.RenderingIcons;
import net.osmand.search.core.SearchPhrase;
import net.osmand.util.Algorithms;
import net.osmand.util.MapUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 白い熊 地図 5.6.0+016: what the places of one search can be narrowed by — open now, cuisine, dish, what a
 * place offers — as chips of the filter head, with the number of places around that have each. It takes
 * over from OsmAnd's own filter page ({@code QuickSearchPoiFilterFragment}), and keeps its way of storing
 * a choice: the values' keys in {@link PoiUIFilter#getFilterByName()}, behind the text typed.
 */
public final class ChizuPoiFilters {

	/** The search under the head. */
	public interface Host {
		/** The filter of the present search, or null when it is not a search for a kind of place. */
		@Nullable
		PoiUIFilter currentFilter();

		/** Run the present search again with these keys behind the text. */
		void applyKeys(@NonNull Set<String> keys);

		void refreshHead();
	}

	/** Every value of one property (“cuisine”), as the map data has it. */
	private static final class Property {
		final String key;
		final String label;
		@DrawableRes
		final int icon;
		final List<PoiType> values = new ArrayList<>();
		final Map<PoiType, String> labels = new HashMap<>();
		boolean single;

		Property(@NonNull String key, @NonNull String label, @DrawableRes int icon) {
			this.key = key;
			this.label = label;
			this.icon = icon;
		}
	}

	private static final String OPEN = "open";
	private static final String OFFERS = "offers";
	private static final String PROPERTY = "prop:";
	// The radius of the first search, see SearchAmenityByTypeAPI
	private static final int COUNT_RADIUS = 10000;
	private static final int MAX_LINE_VALUES = 20;

	private final OsmandApplication app;
	private final ChizuFilterHead head;
	private final Host host;

	@Nullable
	private String filterId;
	private final Map<String, Property> properties = new LinkedHashMap<>();
	private boolean hoursKnown;
	/** Places around with a value, and with any value of a property; null until counted. */
	@Nullable
	private Map<String, Integer> valueCounts;
	private Map<String, Integer> propertyCounts = new HashMap<>();
	@Nullable
	private String countKey;

	public ChizuPoiFilters(@NonNull OsmandApplication app, @NonNull ChizuFilterHead head, @NonNull Host host) {
		this.app = app;
		this.head = head;
		this.host = host;
	}

	// ---- keys

	@NonNull
	private static String key(@NonNull PoiType type) {
		return type.getKeyName().replace('_', ':').toLowerCase(Locale.ROOT);
	}

	@NonNull
	private String openKey(int stringId) {
		return app.getString(stringId).replace(' ', '_').toLowerCase(Locale.ROOT);
	}

	/** The keys that are on, out of the filter's text. */
	@NonNull
	public Set<String> selectedKeys(@Nullable PoiUIFilter filter) {
		Set<String> selected = new LinkedHashSet<>();
		if (filter == null || Algorithms.isBlank(filter.getFilterByName())) {
			return selected;
		}
		load(filter);
		Set<String> known = new LinkedHashSet<>();
		known.add(openKey(R.string.shared_string_is_open));
		known.add(openKey(R.string.shared_string_is_open_24_7));
		for (Property p : properties.values()) {
			for (PoiType type : p.values) {
				known.add(key(type));
			}
		}
		for (String word : filter.getFilterByName().trim().split("\\s+")) {
			if (known.contains(word)) {
				selected.add(word);
			}
		}
		return selected;
	}

	/** What is left of the filter's text without the keys: a name to look for. */
	@NonNull
	public String nameText(@NonNull PoiUIFilter filter) {
		if (Algorithms.isBlank(filter.getFilterByName())) {
			return "";
		}
		Set<String> selected = selectedKeys(filter);
		StringBuilder name = new StringBuilder();
		for (String word : filter.getFilterByName().trim().split("\\s+")) {
			if (!selected.contains(word)) {
				name.append(name.length() > 0 ? " " : "").append(word);
			}
		}
		return name.toString();
	}

	// ---- what the kind of place can have

	private void load(@NonNull PoiUIFilter filter) {
		String id = filter.getFilterId() + "|" + filter.getAcceptedTypes().hashCode();
		if (id.equals(filterId)) {
			return;
		}
		filterId = id;
		properties.clear();
		valueCounts = null;
		propertyCounts = new HashMap<>();
		countKey = null;
		head.closePanel();
		Set<String> excluded = excludedProperties(filter);
		hoursKnown = !excluded.contains(OPENING_HOURS);
		if (filter.getPoiAdditionals() != null) {
			addProperties(filter.getPoiAdditionals().values(), excluded);
			addProperties(app.getPoiTypes().getOtherMapCategory().getPoiAdditionalsCategorized(), excluded);
		}
		for (Property p : properties.values()) {
			List<String> names = new ArrayList<>();
			List<String> osmValues = new ArrayList<>();
			for (PoiType type : p.values) {
				names.add(type.getTranslation());
				osmValues.add(type.getOsmValue());
			}
			p.single = !p.key.isEmpty() && PoiAdditionalLabels.isSingleYes(osmValues);
			if (p.single) {
				p.labels.put(p.values.get(0), PoiAdditionalLabels.getSwitchLabel(names.get(0), p.label));
			} else {
				List<String> labels = p.key.isEmpty() ? names : PoiAdditionalLabels.getGroupLabels(names, osmValues);
				for (int i = 0; i < labels.size(); i++) {
					p.labels.put(p.values.get(i), labels.get(i));
				}
			}
		}
	}

	private void addProperties(@NonNull Collection<PoiType> types, @NonNull Set<String> excluded) {
		for (PoiType type : types) {
			String category = type.getPoiAdditionalCategory();
			if (category == null) {
				category = "";
			}
			if (excluded.contains(category)) {
				continue;
			}
			Property p = properties.get(category);
			if (p == null) {
				p = new Property(category, category.isEmpty() ? "" : app.getPoiTypes().getPoiTranslation(category), icon(category));
				properties.put(category, p);
			}
			if (!p.values.contains(type)) {
				p.values.add(type);
			}
		}
	}

	@DrawableRes
	private int icon(@NonNull String category) {
		String name = category.isEmpty() ? null : app.getPoiTypes().getPoiAdditionalCategoryIconName(category);
		int id = Algorithms.isEmpty(name) ? 0 : RenderingIcons.getBigIconResourceId(name);
		if (id == 0 && !category.isEmpty()) {
			id = app.getResources().getIdentifier("mx_" + category, "drawable", app.getPackageName());
		}
		return id != 0 ? id : R.drawable.ic_action_additional_option;
	}

	/** The properties that make no sense for every one of the accepted kinds. */
	@NonNull
	private Set<String> excludedProperties(@NonNull PoiUIFilter filter) {
		Set<String> result = new LinkedHashSet<>();
		MapPoiTypes poiTypes = app.getPoiTypes();
		PoiCategory top = null;
		boolean first = true;
		for (Map.Entry<PoiCategory, LinkedHashSet<String>> entry : filter.getAcceptedTypes().entrySet()) {
			if (top == null) {
				top = entry.getKey();
			}
			if (entry.getValue() == null) {
				continue;
			}
			for (String keyName : entry.getValue()) {
				Set<String> excluded = new LinkedHashSet<>();
				PoiType type = poiTypes.getPoiTypeByKeyInCategory(entry.getKey(), keyName);
				if (type != null) {
					addExcluded(type, excluded);
					if (!type.isReference()) {
						PoiFilter poiFilter = type.getFilter();
						if (poiFilter != null) {
							addExcluded(poiFilter, excluded);
						}
						if (type.getCategory() != null) {
							addExcluded(type.getCategory(), excluded);
						}
					}
				}
				if (first) {
					result.addAll(excluded);
					first = false;
				} else {
					result.retainAll(excluded);
				}
			}
		}
		if (top != null) {
			addExcluded(top, result);
		}
		return result;
	}

	private static void addExcluded(@NonNull AbstractPoiType type, @NonNull Set<String> excluded) {
		if (type.getExcludedPoiAdditionalCategories() != null) {
			excluded.addAll(type.getExcludedPoiAdditionalCategories());
		}
	}

	// ---- how many places have it

	/** Counts the places around, once for each kind and middle; the head is asked to redraw when it is done. */
	public void count(@NonNull PoiUIFilter filter) {
		load(filter);
		SearchPhrase phrase = app.getSearchUICore().getCore().getPhrase();
		QuadRect rect = phrase != null ? phrase.getRadiusBBoxToSearch(COUNT_RADIUS) : null;
		if (rect == null || filter.isEmpty() || properties.isEmpty()) {
			return;
		}
		String wanted = filterId + "|" + (int) rect.left + "|" + (int) rect.top;
		if (wanted.equals(countKey)) {
			return;
		}
		countKey = wanted;
		List<Property> counted = new ArrayList<>(properties.values());
		Map<String, Integer> values = new HashMap<>();
		Map<String, Integer> all = new HashMap<>();
		OsmAndTaskManager.executeTask(new AsyncTask<Void, Void, Integer>() {
			@Override
			protected Integer doInBackground(Void... params) {
				List<Amenity> places = app.getResourceManager().getAmenitySearcher().searchAmenities(filter, filter.getAdditionalFilter(),
						MapUtils.get31LatitudeY((int) rect.top), MapUtils.get31LongitudeX((int) rect.left),
						MapUtils.get31LatitudeY((int) rect.bottom), MapUtils.get31LongitudeX((int) rect.right),
						-1, false, null, null);
				List<PoiType> types = new ArrayList<>();
				for (Property p : counted) {
					types.addAll(p.values);
				}
				Map<PoiType, PoiType> text = filter.getTextPoiAdditionals(types);
				for (Amenity place : places) {
					for (Property p : counted) {
						boolean any = false;
						for (PoiType type : p.values) {
							if (filter.acceptedPoiAdditional(place, type, text)) {
								values.merge(key(type), 1, Integer::sum);
								any = true;
							}
						}
						if (any) {
							all.merge(p.key, 1, Integer::sum);
						}
					}
				}
				return places.size();
			}

			@Override
			protected void onPostExecute(Integer places) {
				if (places > 0 && wanted.equals(countKey)) {
					valueCounts = values;
					propertyCounts = all;
					host.refreshHead();
				}
			}
		});
	}

	private int placesWith(@NonNull PoiType type) {
		Integer n = valueCounts != null ? valueCounts.get(key(type)) : null;
		return n != null ? n : 0;
	}

	private int placesWith(@NonNull Property p) {
		Integer n = propertyCounts.get(p.key);
		return n != null ? n : 0;
	}

	// ---- the lines

	public void addGroups(@NonNull ChizuFilterModel m, @Nullable PoiUIFilter filter) {
		if (filter == null) {
			filterId = null;
			head.closePanel();
			return;
		}
		load(filter);
		Context c = head.getContext();
		Set<String> selected = selectedKeys(filter);
		boolean counted = valueCounts != null;
		if (hoursKnown) {
			ChizuFilterModel.Group open = new ChizuFilterModel.Group(OPEN, c.getString(R.string.chizu_fl_g_open),
					R.drawable.ic_action_time, ChizuFilterStyle.color(c, ChizuFilterStyle.GREEN));
			for (int id : new int[] {R.string.shared_string_is_open, R.string.shared_string_is_open_24_7}) {
				String key = openKey(id);
				String pin = id == R.string.shared_string_is_open ? "now" : "always";
				open.add(new ChizuFilterModel.Chip(pin, app.getString(id), R.drawable.ic_action_time, open.color).on(selected.contains(key)));
			}
			m.groups.add(open);
			m.defaultPins.add(ChizuFilterPrefs.pin(OPEN, "now"));
		}
		List<Property> sorted = new ArrayList<>(properties.values());
		if (counted) {
			sorted.sort((a, b) -> Integer.compare(placesWith(b), placesWith(a)));
		}
		// The properties that tell these places apart most have a line of their own: for a restaurant the
		// cuisine and the dish. The others share the line “Offers”.
		List<Property> lines = new ArrayList<>();
		for (String key : new String[] {"cuisine", "dish"}) {
			Property p = properties.get(key);
			if (p != null && !p.single && (!counted || placesWith(p) > 0 || isOn(p, selected))) {
				lines.add(p);
			}
		}
		int orange = ChizuFilterStyle.color(c, ChizuFilterStyle.ORANGE);
		for (Property p : lines) {
			ChizuFilterModel.Group group = new ChizuFilterModel.Group(PROPERTY + p.key, p.label, p.icon, orange);
			int shown = 0;
			for (PoiType type : byCount(p)) {
				boolean on = selected.contains(key(type));
				if (on || (shown < MAX_LINE_VALUES && (!counted ? type.isTopVisible() : placesWith(type) > 0))) {
					group.add(valueChip(p, type, orange, on));
					shown++;
				}
			}
			if (shown < p.values.size()) {
				ChizuFilterModel.Chip more = new ChizuFilterModel.Chip(PROPERTY + p.key, c.getString(R.string.chizu_fl_all_size), p.icon, orange).panel();
				more.action = true; // the values chosen in it are chips of the line themselves
				more.pinnable = false;
				more.movable = false;
				more.help = c.getString(R.string.chizu_fl_panel_help, p.label);
				group.chips.add(0, more);
			}
			m.groups.add(group);
		}
		int lightBlue = ChizuFilterStyle.color(c, ChizuFilterStyle.LIGHT_BLUE);
		ChizuFilterModel.Group offers = new ChizuFilterModel.Group(OFFERS, c.getString(R.string.chizu_fl_g_offers),
				R.drawable.ic_action_additional_option, lightBlue);
		for (Property p : sorted) {
			if (lines.contains(p)) {
				continue;
			}
			boolean on = isOn(p, selected);
			if (counted && placesWith(p) == 0 && !on) {
				continue;
			}
			if (p.key.isEmpty() || p.single) {
				for (PoiType type : p.values) {
					boolean valueOn = selected.contains(key(type));
					if (valueOn || (counted ? placesWith(type) > 0 : p.single || type.isTopVisible())) {
						offers.add(valueChip(p, type, lightBlue, valueOn));
					}
				}
			} else {
				ChizuFilterModel.Chip chip = new ChizuFilterModel.Chip(PROPERTY + p.key, p.label, p.icon, lightBlue).on(on).panel();
				if (counted) {
					chip.count(placesWith(p));
				}
				chip.help = c.getString(R.string.chizu_fl_panel_help, p.label);
				if (on) {
					chip.tokenLabel = describe(p, selected);
				}
				offers.add(chip);
			}
		}
		if (!offers.chips.isEmpty()) {
			m.groups.add(offers);
			m.defaultPins.add(ChizuFilterPrefs.pin(OFFERS, PROPERTY + "outdoor_seating"));
		}
	}

	@NonNull
	private ChizuFilterModel.Chip valueChip(@NonNull Property p, @NonNull PoiType type, int color, boolean on) {
		ChizuFilterModel.Chip chip = new ChizuFilterModel.Chip(key(type), label(p, type), p.icon, color).on(on);
		return valueCounts != null ? chip.count(placesWith(type)) : chip;
	}

	@NonNull
	private String label(@NonNull Property p, @NonNull PoiType type) {
		String label = p.labels.get(type);
		return label != null ? label : type.getTranslation();
	}

	private boolean isOn(@NonNull Property p, @NonNull Set<String> selected) {
		for (PoiType type : p.values) {
			if (selected.contains(key(type))) {
				return true;
			}
		}
		return false;
	}

	@NonNull
	private String describe(@NonNull Property p, @NonNull Set<String> selected) {
		if (!usable(p).isEmpty() && selected.containsAll(usable(p))) {
			return p.label;
		}
		String only = null;
		int n = 0;
		for (PoiType type : p.values) {
			if (selected.contains(key(type))) {
				only = label(p, type);
				n++;
			}
		}
		return p.label + ": " + (n == 1 ? only : String.valueOf(n));
	}

	/** Every value that means “there is one”: all but “no”, for a property that knows a plain “yes”. */
	@NonNull
	private Set<String> usable(@NonNull Property p) {
		Set<String> keys = new LinkedHashSet<>();
		boolean yes = false;
		for (PoiType type : p.values) {
			String value = type.getOsmValue();
			yes |= "yes".equals(value);
			if (!"no".equals(value)) {
				keys.add(key(type));
			}
		}
		return yes ? keys : new LinkedHashSet<>();
	}

	@NonNull
	private List<PoiType> byCount(@NonNull Property p) {
		List<PoiType> types = new ArrayList<>(p.values);
		types.sort((a, b) -> {
			int n = Integer.compare(placesWith(b), placesWith(a));
			return n != 0 ? n : label(p, a).compareTo(label(p, b));
		});
		return types;
	}

	// ---- taps

	/** Whether the group is one of these; then the tap was dealt with. */
	public boolean onChip(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
		if (!owns(group)) {
			return false;
		}
		PoiUIFilter filter = host.currentFilter();
		if (filter == null) {
			return true;
		}
		if (OPEN.equals(group.id)) {
			toggle(filter, openKey("now".equals(chip.id) ? R.string.shared_string_is_open : R.string.shared_string_is_open_24_7));
		} else if (chip.panel) {
			Property p = properties.get(chip.id.substring(PROPERTY.length()));
			if (p != null) {
				head.togglePanel(chip.id, () -> panel(p));
			}
		} else {
			toggle(filter, chip.id);
		}
		return true;
	}

	public boolean onTokenRemoved(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
		if (!owns(group) || !chip.panel) {
			return onChip(group, chip);
		}
		PoiUIFilter filter = host.currentFilter();
		Property p = properties.get(chip.id.substring(PROPERTY.length()));
		if (filter != null && p != null) {
			Set<String> selected = selectedKeys(filter);
			for (PoiType type : p.values) {
				selected.remove(key(type));
			}
			head.closePanel();
			host.applyKeys(selected);
		}
		return true;
	}

	private static boolean owns(@NonNull ChizuFilterModel.Group group) {
		return OPEN.equals(group.id) || OFFERS.equals(group.id) || group.id.startsWith(PROPERTY);
	}

	private void toggle(@NonNull PoiUIFilter filter, @NonNull String key) {
		Set<String> selected = selectedKeys(filter);
		if (!selected.remove(key)) {
			selected.add(key);
		}
		host.applyKeys(selected);
	}

	@NonNull
	private View panel(@NonNull Property p) {
		LinearLayout box = new LinearLayout(head.getContext());
		box.setOrientation(LinearLayout.VERTICAL);
		fill(box, p);
		return head.scrollingPanel(box);
	}

	private void fill(@NonNull LinearLayout box, @NonNull Property p) {
		Context c = box.getContext();
		box.removeAllViews();
		box.addView(head.panelTitle(p.label));
		ChizuFlow flow = new ChizuFlow(c);
		flow.setChildSpacing(ChizuFilterStyle.dp(c, 2));
		box.addView(flow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		Set<String> selected = selectedKeys(host.currentFilter());
		int color = ChizuFilterStyle.color(c, "cuisine".equals(p.key) || "dish".equals(p.key)
				? ChizuFilterStyle.ORANGE : ChizuFilterStyle.LIGHT_BLUE);
		Set<String> usable = usable(p);
		if (usable.size() > 1) {
			boolean on = selected.containsAll(usable);
			TextView any = head.chip(c.getString(R.string.chizu_fl_any), p.icon, color, -1, on);
			any.setOnClickListener(v -> change(box, p, usable, !on));
			flow.addView(any);
		}
		for (PoiType type : byCount(p)) {
			String key = key(type);
			boolean on = selected.contains(key);
			TextView chip = head.chip(label(p, type), p.icon, color, valueCounts != null ? placesWith(type) : -1, on);
			chip.setOnClickListener(v -> change(box, p, java.util.Collections.singleton(key), !on));
			flow.addView(chip);
		}
	}

	private void change(@NonNull LinearLayout box, @NonNull Property p, @NonNull Set<String> keys, boolean on) {
		PoiUIFilter filter = host.currentFilter();
		if (filter == null) {
			return;
		}
		Set<String> selected = selectedKeys(filter);
		if (on) {
			selected.addAll(keys);
		} else {
			selected.removeAll(keys);
		}
		host.applyKeys(selected);
		fill(box, p);
	}
}
