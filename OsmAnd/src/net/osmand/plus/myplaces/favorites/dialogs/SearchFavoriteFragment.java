package net.osmand.plus.myplaces.favorites.dialogs;

import static net.osmand.CollatorStringMatcher.StringMatcherMode.CHECK_CONTAINS;
import static net.osmand.plus.myplaces.favorites.dialogs.FavoriteFoldersAdapter.TYPE_EMPTY_SEARCH;

import android.os.Bundle;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.Filter;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.RecyclerView.OnScrollListener;

import net.osmand.Location;
import net.osmand.data.FavouritePoint;
import net.osmand.data.LatLon;
import net.osmand.data.PointDescription;
import net.osmand.plus.OsmAndLocationProvider.OsmAndCompassListener;
import net.osmand.plus.OsmAndLocationProvider.OsmAndLocationListener;
import net.osmand.plus.R;
import net.osmand.plus.activities.MapActivity;
import net.osmand.plus.base.BaseFullScreenDialogFragment;
import net.osmand.plus.chizu.ChizuFilterHead;
import net.osmand.plus.chizu.ChizuFilterModel;
import net.osmand.plus.chizu.ChizuFilterPrefs;
import net.osmand.plus.chizu.ChizuFilterStyle;
import net.osmand.plus.helpers.AndroidUiHelper;
import net.osmand.plus.mapcontextmenu.editors.SelectPointsCategoryBottomSheet.CategorySelectionListener;
import net.osmand.plus.myplaces.MyPlacesActivity;
import net.osmand.plus.myplaces.favorites.FavoriteGroup;
import net.osmand.plus.myplaces.favorites.FavoritesListener;
import net.osmand.plus.myplaces.favorites.FavouritesHelper;
import net.osmand.plus.myplaces.favorites.dialogs.FavoriteFoldersAdapter.FavoriteAdapterListener;
import net.osmand.plus.myplaces.favorites.dialogs.FavoriteMenu.FavoriteActionListener;
import net.osmand.plus.myplaces.favorites.dialogs.SortFavoriteViewHolder.SortFavoriteListener;
import net.osmand.plus.myplaces.tracks.ItemsSelectionHelper;
import net.osmand.plus.myplaces.tracks.ItemsSelectionHelper.SelectionHelperProvider;
import net.osmand.plus.settings.enums.FavoriteListSortMode;
import net.osmand.plus.utils.AndroidUtils;
import net.osmand.plus.utils.ColorUtilities;
import net.osmand.plus.utils.InsetTarget;
import net.osmand.plus.utils.InsetTargetsCollection;
import net.osmand.plus.widgets.tools.SimpleTextWatcher;
import net.osmand.search.core.SearchPhrase.NameStringMatcher;
import net.osmand.shared.favorites.FavoriteFolderPath;
import net.osmand.shared.gpx.GpxUtilities.PointsGroup;
import net.osmand.util.Algorithms;
import net.osmand.util.MapUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SearchFavoriteFragment extends BaseFullScreenDialogFragment implements
		SortFavoriteListener, FragmentStateHolder, FavoriteActionListener,
		FavoritesListener, OsmAndCompassListener, OsmAndLocationListener {

	public static final String TAG = SearchFavoriteFragment.class.getSimpleName();

	public static final String FAVORITE_SEARCH_QUERY_KEY = "favorite_search_query_key";
	public static final String FAVORITE_SEARCH_GROUP_KEY = "favorite_search_group_key";
	public static final String FAVORITE_SEARCH_INCLUDE_ALL_KEY = "favorite_search_include_all_key";
	private static final String CHOSEN_GROUP_KEY = "chizu_chosen_group";

	protected final ItemsSelectionHelper<FavouritePoint> selectionHelper = new ItemsSelectionHelper<>(true);
	private FavouritesHelper helper;

	private String groupKey;
	private boolean includeAllGroups;
	private List<FavouritePoint> points = new ArrayList<>();

	protected boolean selectionMode;

	private FavoriteFoldersAdapter adapter;
	protected View clearSearchQuery;
	protected EditText searchEditText;
	private Filter myFilter;
	private Set<?> filter;
	private View searchContainer;
	private TextView selectedCountTv;
	private String searchQuery;
	private ImageButton actionButton;

	private ImageButton selectButton;
	private ImageButton backButton;
	private View appbar;

	// 白い熊 地図 5.6.0+016: the filter look, with the groups as the share bar
	private ChizuFilterHead filterHead;
	@Nullable
	private String chosenGroup;

	private Location lastLocation;
	private float lastHeading;
	private boolean compassUpdateAllowed = true;
	private boolean locationUpdateStarted;

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (!selectionHelper.hasAnyItems()) {
			setupSelectionHelper();
		}
		helper = app.getFavoritesHelper();

		Bundle arguments = getArguments();
		if (savedInstanceState != null) {
			searchQuery = savedInstanceState.getString(FAVORITE_SEARCH_QUERY_KEY);
			groupKey = savedInstanceState.getString(FAVORITE_SEARCH_GROUP_KEY);
			includeAllGroups = savedInstanceState.getBoolean(FAVORITE_SEARCH_INCLUDE_ALL_KEY, false);
			chosenGroup = savedInstanceState.getString(CHOSEN_GROUP_KEY);
		}
		if (arguments != null) {
			if (searchQuery == null) {
				searchQuery = arguments.getString(FAVORITE_SEARCH_QUERY_KEY);
			}
			if (groupKey == null) {
				groupKey = arguments.getString(FAVORITE_SEARCH_GROUP_KEY);
			}
			if (arguments.containsKey(FAVORITE_SEARCH_INCLUDE_ALL_KEY)) {
				includeAllGroups = arguments.getBoolean(FAVORITE_SEARCH_INCLUDE_ALL_KEY);
			}
		}
		if (searchQuery == null) {
			searchQuery = "";
		}
		if (groupKey == null) {
			groupKey = "";
		}
		if (savedInstanceState == null && (arguments == null || !arguments.containsKey(FAVORITE_SEARCH_INCLUDE_ALL_KEY))) {
			includeAllGroups = groupKey.isEmpty();
		}

		updatePoints();
	}

	@Override
	public void onSaveInstanceState(@NonNull Bundle outState) {
		super.onSaveInstanceState(outState);
		outState.putString(FAVORITE_SEARCH_QUERY_KEY, searchQuery);
		outState.putString(FAVORITE_SEARCH_GROUP_KEY, groupKey);
		outState.putBoolean(FAVORITE_SEARCH_INCLUDE_ALL_KEY, includeAllGroups);
		outState.putString(CHOSEN_GROUP_KEY, chosenGroup);
	}

	private void updatePoints(){
		points.clear();
		for (FavoriteGroup group : helper.getFavoriteGroups()) {
			if (includeAllGroups) {
				points.addAll(group.getPoints());
			} else if (groupKey.isEmpty()) {
				if (group.getName().isEmpty()) {
					points.addAll(group.getPoints());
				}
			} else if (FavoriteFolderPath.isDescendantOrSelf(group.getName(), groupKey)) {
				points.addAll(group.getPoints());
			}
		}
	}

	public void setupSelectionHelper() {
		Fragment fragment = getTargetFragment();
		if (fragment instanceof ItemsSelectionHelper.SelectionHelperProvider) {
			SelectionHelperProvider<FavouritePoint> helperProvider = (SelectionHelperProvider<FavouritePoint>) fragment;
			ItemsSelectionHelper<FavouritePoint> originalHelper = helperProvider.getSelectionHelper();
			selectionHelper.syncWith(originalHelper);
		}
	}

	@Nullable
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
		updateNightMode();
		View view = inflate(R.layout.search_myplaces_tracks_fragment, container, false);
		view.setBackgroundColor(ContextCompat.getColor(app, nightMode ? R.color.activity_background_color_dark : R.color.list_background_color_light));

		setHasOptionsMenu(true);
		if (!selectionHelper.hasAnyItems()) {
			setupSelectionHelper();
		}
		helper = app.getFavoritesHelper();

		adapter = new FavoriteFoldersAdapter(requireMyPlacesActivity(), nightMode, true, getFavoriteFolderListener());
		adapter.setSortFavoriteListener(this);

		RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
		recyclerView.setLayoutManager(new LinearLayoutManager(app));
		recyclerView.setAdapter(adapter);
		recyclerView.addOnScrollListener(new OnScrollListener() {
			@Override
			public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
				super.onScrollStateChanged(recyclerView, newState);
				compassUpdateAllowed = newState == AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
			}
		});

		setupToolbar(view);
		setupSearch(view);

		updateContent();
		updateToolbar();
		return view;
	}

	@Override
	public InsetTargetsCollection getInsetTargets() {
		InsetTargetsCollection collection = super.getInsetTargets();
		collection.replace(InsetTarget.createScrollable(R.id.recycler_view));
		return collection;
	}

	@Override
	public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
		super.onViewCreated(view, savedInstanceState);

		if (!Algorithms.isEmpty(searchQuery)) {
			searchEditText.setText(searchQuery);
		}
	}

	@Override
	public void onResume() {
		super.onResume();
		helper.addListener(this);
		startLocationUpdate();
	}

	@Override
	public void onPause() {
		super.onPause();
		helper.removeListener(this);
		stopLocationUpdate();
	}

	private void startLocationUpdate() {
		if (!locationUpdateStarted) {
			locationUpdateStarted = true;
			app.getLocationProvider().resumeAllUpdates();
			app.getLocationProvider().removeCompassListener(app.getLocationProvider().getNavigationInfo());
			app.getLocationProvider().addCompassListener(this);
			app.getLocationProvider().addLocationListener(this);
			updateLocationUi();
		}
	}

	private void stopLocationUpdate() {
		if (locationUpdateStarted) {
			locationUpdateStarted = false;
			app.getLocationProvider().removeLocationListener(this);
			app.getLocationProvider().removeCompassListener(this);
			app.getLocationProvider().addCompassListener(app.getLocationProvider().getNavigationInfo());
			app.getLocationProvider().pauseAllUpdates();
		}
	}

	FavoriteAdapterListener getFavoriteFolderListener() {
		return new FavoriteAdapterListener() {

			@Override
			public boolean isItemSelected(@NonNull Object object) {
				return object instanceof FavouritePoint favouritePoint && selectionHelper.isItemSelected(favouritePoint);
			}

			@Override
			public void onItemSingleClick(@NonNull Object object) {
				if (selectionMode) {
					selectItem(object);
				} else if (object instanceof FavouritePoint point) {
					showOnMap(point);
				}
			}

			@Override
			public void onItemLongClick(@NonNull Object object) {
				if (!selectionMode) {
					setSelectionMode(true);
					adapter.setSelectionMode(true);
				}
				if (object instanceof FavouritePoint favouritePoint && !selectionHelper.isItemSelected(favouritePoint)) {
					selectItem(object);
				}
			}

			@Override
			public void onActionButtonClick(@NonNull Object object, @NonNull View anchor) {
				if (object instanceof FavouritePoint point) {
					FavoriteMenu menu = new FavoriteMenu(app, app.getUIUtilities(), requireMyPlacesActivity());
					menu.showPointOptionsMenu(anchor, point, nightMode,
							createCategorySelectionListener(point, null),
							SearchFavoriteFragment.this, SearchFavoriteFragment.this);
				}
			}

			@Override
			public void onEmptyStateClick() {
				if (!searchEditText.getText().toString().isEmpty()) {
					searchEditText.setText("");
					searchEditText.setSelection(0);
				}
			}
		};
	}

	@Override
	public void onDestroy() {
		super.onDestroy();
		Fragment fragment = getTargetFragment();
		if (fragment instanceof FavoriteFoldersFragment foldersFragment) {
			foldersFragment.updateContent();
		}
	}

	private void setSelectionMode(boolean selectionMode) {
		this.selectionMode = selectionMode;
		if (!selectionMode) {
			selectionHelper.clearSelectedItems();
		}
		hideKeyboard();
		adapter.setSelectionMode(selectionMode);
		updateToolbar();
		updateStatusBar();
	}

	private void updateStatusBar() {
		AndroidUiHelper.updateVisibility(appbar, selectionMode);
		AndroidUiHelper.updateVisibility(filterHead, !selectionMode);
		appbar.setBackgroundColor(selectionMode
				? ColorUtilities.getToolbarActiveColor(app, nightMode)
				: ColorUtilities.getAppBarColor(app, nightMode));
		setStatusBarBackgroundColor(selectionMode
				? ColorUtilities.getColor(app, ColorUtilities.getStatusBarActiveColorId(nightMode))
				: ColorUtilities.getStatusBarColor(app, nightMode));
	}

	public void hideKeyboard() {
		if (searchEditText.hasFocus()) {
			AndroidUtils.hideSoftKeyboard(requireActivity(), searchEditText);
		}
	}

	public void showOnMap(FavouritePoint point) {
		settings.FAVORITES_TAB.set(MyPlacesActivity.FAV_TAB);

		LatLon location = new LatLon(point.getLatitude(), point.getLongitude());
		settings.setMapLocationToShow(location.getLatitude(), location.getLongitude(),
				settings.getLastKnownMapZoom(),
				new PointDescription(PointDescription.POINT_TYPE_FAVORITE, point.getName()),
				true,
				point);

		Bundle bundle = new Bundle();
		bundle.putString(FAVORITE_SEARCH_QUERY_KEY, searchQuery);
		bundle.putString(FAVORITE_SEARCH_GROUP_KEY, groupKey);
		bundle.putBoolean(FAVORITE_SEARCH_INCLUDE_ALL_KEY, includeAllGroups);
		MapActivity.launchMapActivityMoveToTop(requireActivity(), bundle, null, null);
	}

	private void selectItem(Object object) {
		if (object instanceof FavouritePoint favouritePoint && selectionMode) {
			selectionHelper.onItemsSelected(Collections.singleton(favouritePoint), !selectionHelper.isItemSelected(favouritePoint));
			updateToolbar();
			adapter.selectItem(object);
		}
	}

	private void updateToolbar() {
		AndroidUiHelper.setVisibility(selectionMode ? View.VISIBLE : View.GONE, selectButton, actionButton, selectedCountTv);
		AndroidUiHelper.setVisibility(!selectionMode ? View.VISIBLE : View.GONE, searchContainer);
		backButton.setImageDrawable(AppCompatResources.getDrawable(app, selectionMode ? R.drawable.ic_action_close : R.drawable.ic_arrow_back));
		if (selectionMode) {
			boolean allTracksSelected = selectionHelper.isAllItemsSelected();

			int iconId = allTracksSelected ? R.drawable.ic_action_deselect_all : R.drawable.ic_action_select_all;
			selectButton.setImageDrawable(getIcon(iconId));
			selectButton.setContentDescription(getString(allTracksSelected ? R.string.shared_string_deselect_all : R.string.shared_string_select_all));

			String count = String.valueOf(selectionHelper.getSelectedItems().size());
			selectedCountTv.setText(count);
		}
	}

	public void updateContent() {
		List<Object> items = getAdapterItems();
		FavoriteListSortMode sortMode = getTracksSortMode();
		sortItems(items, sortMode);

		adapter.setSortMode(sortMode);
		adapter.setItems(items);
		updateFilterHead(items);
	}

	private void sortItems(@NonNull List<Object> items, @NonNull FavoriteListSortMode sortMode) {
		items.sort(new FavoriteComparator(sortMode, app));
	}

	private List<Object> getAdapterItems() {
		List<Object> items = new ArrayList<>();
		List<FavouritePoint> list = new ArrayList<>();

		if (Algorithms.isEmpty(filter)) {
			if (Algorithms.isEmpty(searchQuery)) {
				addChosen(list, points);
			} else if (filter == null) {
				getFilter().filter(searchQuery);
			}
		} else {
			addChosen(list, filter);
		}

		if (list.isEmpty()) {
			items.add(TYPE_EMPTY_SEARCH);
		} else {
			selectionHelper.setAllItems(list);
			items.addAll(list);
		}
		return items;
	}

	/** Of these, the favourites of the chosen group; all of them while none is chosen. */
	private void addChosen(@NonNull List<FavouritePoint> list, @NonNull Iterable<?> from) {
		for (Object object : from) {
			if (object instanceof FavouritePoint point
					&& (chosenGroup == null || chosenGroup.equals(point.getCategory()))) {
				list.add(point);
			}
		}
	}

	private static final String SORT = "sort";

	private void updateFilterHead(@NonNull List<Object> items) {
		if (filterHead == null) {
			return;
		}
		android.content.Context c = filterHead.getContext();
		ChizuFilterModel m = new ChizuFilterModel();
		int found = 0;
		for (Object item : items) {
			if (item instanceof FavouritePoint) {
				found++;
			}
		}
		m.found = found;
		m.total = points.size();
		m.stateLabel = getString(R.string.chizu_fl_g_group);
		m.stateIcon = R.drawable.ic_action_folder_favorites;
		java.util.Map<String, Integer> counts = new java.util.HashMap<>();
		for (FavouritePoint point : points) {
			counts.merge(point.getCategory(), 1, Integer::sum);
		}
		List<FavoriteGroup> groups = new ArrayList<>();
		for (FavoriteGroup group : helper.getFavoriteGroups()) {
			if (counts.containsKey(group.getName())) {
				groups.add(group);
			}
		}
		groups.sort((a, b) -> Integer.compare(counts.get(b.getName()), counts.get(a.getName())));
		if (chosenGroup != null && !counts.containsKey(chosenGroup)) {
			chosenGroup = null; // the group was emptied or renamed
			app.runInUIThread(this::updateContent);
		}
		if (groups.size() > 1) {
			int pins = 0;
			for (FavoriteGroup group : groups) {
				int color = group.getColor();
				if (color == 0) {
					color = ContextCompat.getColor(app, R.color.color_favorite);
				}
				m.states.add(new ChizuFilterModel.State(group.getName(), group.getDisplayName(app),
						R.drawable.ic_action_favorite, color | 0xFF000000, counts.get(group.getName())));
				if (pins++ < 6) {
					m.defaultPins.add(ChizuFilterPrefs.pin(ChizuFilterHead.GROUP_STATE, group.getName()));
				}
			}
			m.chosenState = chosenGroup;
		}
		FavoriteListSortMode mode = getTracksSortMode();
		ChizuFilterModel.Group sort = new ChizuFilterModel.Group(SORT, getString(R.string.chizu_fl_group_sort),
				R.drawable.ic_action_sort, ChizuFilterStyle.color(c, ChizuFilterStyle.BASE));
		sort.sort = true;
		sort.defaultChip = "name";
		sort.reversed = mode == FavoriteListSortMode.NAME_DESCENDING;
		addSort(sort, "name", R.string.shared_string_name, R.drawable.ic_action_sort_by_name_ascending, mode,
				FavoriteListSortMode.NAME_ASCENDING, FavoriteListSortMode.NAME_DESCENDING);
		addSort(sort, "nearest", R.string.chizu_fl_sort_nearest, R.drawable.ic_action_nearby, mode, FavoriteListSortMode.NEAREST, null);
		addSort(sort, "centre", R.string.chizu_fl_sort_map_centre, R.drawable.ic_action_nearest_map_center, mode,
				FavoriteListSortMode.NEAREST_TO_MAP_CENTER, null);
		addSort(sort, "date", R.string.chizu_fl_sort_date, R.drawable.ic_action_sort_date_31, mode,
				FavoriteListSortMode.DATE_DESCENDING, FavoriteListSortMode.DATE_ASCENDING);
		m.groups.add(sort);
		filterHead.setModel(m);
	}

	private void addSort(@NonNull ChizuFilterModel.Group group, @NonNull String id, int label, int icon,
			@NonNull FavoriteListSortMode now, @NonNull FavoriteListSortMode first, @Nullable FavoriteListSortMode second) {
		String name = getString(label);
		boolean on = now == first || now == second;
		ChizuFilterModel.Chip chip = new ChizuFilterModel.Chip(id, name, icon, group.color).on(on);
		chip.pinnable = false;
		chip.help = getString(second != null ? R.string.chizu_fl_sort_flip_help : R.string.chizu_fl_sort_help, name);
		if (on && second != null) {
			String shown = name + (now.name().endsWith("_ASCENDING") ? " ↑" : " ↓");
			chip.chipLabel = shown;
			chip.tokenLabel = shown;
		}
		group.add(chip);
	}

	private final ChizuFilterHead.Listener filterListener = new ChizuFilterHead.Listener() {
		@Override
		public void onClearAll() {
			chosenGroup = null;
			setTracksSortMode(FavoriteListSortMode.getDefaultSortMode(), false);
		}

		@Override
		public void onState(@Nullable String group) {
			chosenGroup = group;
			updateContent();
		}

		@Override
		public void onChip(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
			FavoriteListSortMode now = getTracksSortMode();
			setTracksSortMode(switch (chip.id) {
				case "nearest" -> FavoriteListSortMode.NEAREST;
				case "centre" -> FavoriteListSortMode.NEAREST_TO_MAP_CENTER;
				case "date" -> now == FavoriteListSortMode.DATE_DESCENDING
						? FavoriteListSortMode.DATE_ASCENDING : FavoriteListSortMode.DATE_DESCENDING;
				default -> now == FavoriteListSortMode.NAME_ASCENDING
						? FavoriteListSortMode.NAME_DESCENDING : FavoriteListSortMode.NAME_ASCENDING;
			}, false);
		}

		@Override
		public void onTokenRemoved(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
			setTracksSortMode(FavoriteListSortMode.getDefaultSortMode(), false);
		}
	};

	@NonNull
	public Filter getFilter() {
		if (myFilter == null) {
			myFilter = new FavoritesFilter();
		}
		return myFilter;
	}

	protected void setupToolbar(@NonNull View view) {
		appbar = view.findViewById(R.id.appbar);
		ViewCompat.setElevation(appbar, 5.0f);
		appbar.setBackgroundColor(ColorUtilities.getAppBarColor(app, nightMode));
		setStatusBarBackgroundColor(ColorUtilities.getStatusBarColor(app, nightMode));

		selectedCountTv = view.findViewById(R.id.selected_count);
		selectedCountTv.setTextColor(ContextCompat.getColor(app, R.color.card_and_list_background_light));

		searchContainer = view.findViewById(R.id.search_container);
		selectButton = view.findViewById(R.id.select_all_button);
		actionButton = view.findViewById(R.id.action_button);

		selectButton.setOnClickListener(v -> {
			if (selectionMode) {
				if (selectionHelper.isAllItemsSelected()) {
					selectionHelper.clearSelectedItems();
				} else {
					selectionHelper.selectAllItems();
				}
				adapter.updateSelectionAllItems();
				updateToolbar();
			}
		});

		actionButton.setOnClickListener(v -> {
			if (selectionMode) {
				Set<FavouritePoint> selectedPoints = selectionHelper.getSelectedItems();
				FavoriteMenu favoriteMenu = new FavoriteMenu(app, app.getUIUtilities(), requireMyPlacesActivity());
				favoriteMenu.showPointsSelectOptionsMenu(actionButton, selectedPoints, null, nightMode,
						createCategorySelectionListener(null, selectedPoints),
						SearchFavoriteFragment.this, null, SearchFavoriteFragment.this);
			}
		});

		backButton = view.findViewById(R.id.back_button);
		backButton.setVisibility(View.VISIBLE);
		backButton.setOnClickListener((v) -> dismiss());

		View bottomButtons = view.findViewById(R.id.buttons_container);
		AndroidUiHelper.updateVisibility(bottomButtons, false);
	}

	@Override
	public void dismiss() {
		if (selectionMode) {
			setSelectionMode(false);
		} else {
			super.dismiss();
		}
	}

	protected void setStatusBarBackgroundColor(@ColorInt int color) {
		Window window = requireDialog().getWindow();
		if (window != null) {
			AndroidUiHelper.setStatusBarContentColor(window.getDecorView(), true);
			AndroidUiHelper.setStatusBarColor(window, color);
		}
	}

	protected void setupSearch(@NonNull View view) {
		View searchContainer = view.findViewById(R.id.search_container);
		clearSearchQuery = searchContainer.findViewById(R.id.clearButton);
		clearSearchQuery.setVisibility(View.GONE);
		// 白い熊 地図 5.6.0+016: the head stands in the toolbar's place; the toolbar comes back for a selection
		filterHead = new ChizuFilterHead(view.getContext(), "favourites");
		filterHead.setId(R.id.chizu_filter_head);
		filterHead.setBack(v -> dismiss());
		filterHead.setListener(filterListener);
		searchEditText = filterHead.useOwnField(getString(R.string.chizu_fl_hint_favourites));
		ViewGroup parent = (ViewGroup) appbar.getParent();
		parent.addView(filterHead, parent.indexOfChild(appbar) + 1, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		filterHead.attachScrolling((RecyclerView) view.findViewById(R.id.recycler_view));
		AndroidUiHelper.updateVisibility(appbar, selectionMode);
		AndroidUiHelper.updateVisibility(filterHead, !selectionMode);
		searchEditText.addTextChangedListener(new SimpleTextWatcher() {
			@Override
			public void afterTextChanged(Editable query) {
				String newQueryText = query.toString();
				if (!searchQuery.equalsIgnoreCase(newQueryText)) {
					searchQuery = newQueryText;
					getFilter().filter(newQueryText);
				}
			}
		});
	}


	@NonNull
	protected MyPlacesActivity requireMyPlacesActivity() {
		return (MyPlacesActivity) requireActivity();
	}

	@Override
	public void showSortByDialog() {
		FragmentManager manager = getParentFragmentManager();
		FavoriteSortByBottomSheet.showInstance(manager, getTracksSortMode(), this, isUsedOnMap(), false, true);
	}

	@Override
	public void showFiltersDialog() {
		SortFavoriteListener.super.showFiltersDialog();
	}

	@NonNull
	@Override
	public FavoriteListSortMode getTracksSortMode() {
		return settings.SEARCH_FAVORITE_SORT_MODE.get();
	}

	@Override
	public void setTracksSortMode(@NonNull FavoriteListSortMode sortMode, boolean sortSubFolders) {
		if (sortSubFolders) {
			//sortSubFolder(sortMode);
		} else {
			settings.SEARCH_FAVORITE_SORT_MODE.set(sortMode);
			updateContent();
		}
	}

	@Override
	public Bundle storeState() {
		return null;
	}

	@Override
	public void restoreState(Bundle bundle) {

	}

	@Override
	public void onActionFinish() {
		updatePoints();
		updateContent();
		selectionHelper.clearSelectedItems();
		updateToolbar();
	}

	@NonNull
	private CategorySelectionListener createCategorySelectionListener(@Nullable FavouritePoint pointToMove,
	                                                                 @Nullable Set<FavouritePoint> pointsToMove) {
		return new CategorySelectionListener() {
			@Override
			public void onCategorySelected(PointsGroup pointsGroup) {
				String category = FavoriteGroup.getCategoryFromPointGroup(app, pointsGroup);
				if (pointsToMove != null) {
					if (!pointsToMove.isEmpty()) {
						helper.editFavouritesGroup(new ArrayList<>(pointsToMove), category);
					}
					selectionHelper.clearSelectedItems();
				} else if (pointToMove != null) {
					helper.editFavouriteName(pointToMove, pointToMove.getName(), category,
							pointToMove.getDescription(), pointToMove.getAddress());
				}
				updateAfterMove();
			}

			@Override
			public void onAddGroupOpened() {
				if (isAdded()) {
					dismissAllowingStateLoss();
				}
			}
		};
	}

	private void updateAfterMove() {
		if (isAdded() && getView() != null && adapter != null) {
			updatePoints();
			updateContent();
			updateToolbar();
		} else {
			Fragment fragment = getTargetFragment();
			if (fragment instanceof BaseFavoriteListFragment favoriteListFragment
					&& favoriteListFragment.isAdded() && favoriteListFragment.getView() != null) {
				favoriteListFragment.reloadData();
			}
		}
	}

	@Override
	public void updateCompassValue(float heading) {
		if (Math.abs(MapUtils.degreesDiff(lastHeading, heading)) > 5) {
			lastHeading = heading;
			updateLocationUi();
		}
	}

	@Override
	public void updateLocation(Location location) {
		if (!MapUtils.areLatLonEqual(lastLocation, location)) {
			lastLocation = location;
			updateLocationUi();
		}
	}

	private void updateLocationUi() {
		if (!compassUpdateAllowed) {
			return;
		}
		if (adapter != null) {
			adapter.updateLocationAllItems();
		}
	}

	private class FavoritesFilter extends Filter {

		@Override
		protected FilterResults performFiltering(CharSequence constraint) {
			FilterResults results = new FilterResults();
			if (Algorithms.isEmpty(constraint)) {
				results.values = null;
				results.count = 1;
			} else {
				Set<Object> filter = new HashSet<>();
				String query = constraint.toString().toLowerCase().trim();
				NameStringMatcher matcher = new NameStringMatcher(query, CHECK_CONTAINS);

				for (FavouritePoint point : points) {
					if (matcher.matches(point.getName()) || matcher.matches(point.getDisplayName(app))) {
						filter.add(point);
					}
				}

				results.values = filter;
				results.count = filter.size();
			}
			return results;
		}

		@Override
		protected void publishResults(CharSequence constraint, FilterResults results) {
			synchronized (adapter) {
				filter = (Set<?>) results.values;
				updateContent();
			}
		}
	}

	@Override
	public void onSavingFavoritesFinished(boolean success) {
		updateContent();
	}

	public static void showInstance(@NonNull FragmentManager manager, @Nullable Fragment target, List<FavouritePoint> points, String groupKey, String searchQuery) {
		showInstance(manager, target, points, groupKey, searchQuery, Algorithms.isEmpty(groupKey));
	}

	public static void showInstance(@NonNull FragmentManager manager, @Nullable Fragment target, List<FavouritePoint> points,
	                                String groupKey, String searchQuery, boolean includeAllGroups) {
		if (AndroidUtils.isFragmentCanBeAdded(manager, TAG)) {
			SearchFavoriteFragment fragment = new SearchFavoriteFragment();
			Bundle bundle = new Bundle();
			if (!Algorithms.isEmpty(searchQuery)) {
				bundle.putString(FAVORITE_SEARCH_QUERY_KEY, searchQuery);
			}
			if (groupKey != null) {
				bundle.putString(FAVORITE_SEARCH_GROUP_KEY, groupKey);
			}
			bundle.putBoolean(FAVORITE_SEARCH_INCLUDE_ALL_KEY, includeAllGroups);
			fragment.setArguments(bundle);
			fragment.points.addAll(points);
			fragment.setTargetFragment(target, 0);
			fragment.show(manager, TAG);
		}
	}

	@Override
	public String getAnalyticsScreen() {
		return "search_favorite";
	}
}
