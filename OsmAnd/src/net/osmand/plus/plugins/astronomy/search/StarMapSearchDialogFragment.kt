package net.osmand.plus.plugins.astronomy.search

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.search.SearchBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.osmand.plus.R
import net.osmand.plus.base.BaseFullScreenDialogFragment
import net.osmand.plus.chizu.ChizuFilterHead
import net.osmand.plus.chizu.ChizuFilterModel
import net.osmand.plus.chizu.ChizuFilterPrefs
import net.osmand.plus.chizu.ChizuFilterStyle
import net.osmand.plus.helpers.AndroidUiHelper
import net.osmand.plus.plugins.PluginsHelper
import net.osmand.plus.plugins.astronomy.AstroDataProvider
import net.osmand.plus.plugins.astronomy.AstronomyPlugin
import net.osmand.plus.plugins.astronomy.AstronomyPluginSettings
import net.osmand.plus.plugins.astronomy.SkyObject
import net.osmand.plus.plugins.astronomy.StarMapFragment
import net.osmand.plus.settings.enums.ThemeUsageContext
import net.osmand.plus.utils.AndroidUtils
import net.osmand.plus.utils.ColorUtilities
import net.osmand.plus.utils.InsetTarget
import net.osmand.plus.utils.InsetTargetsCollection
import net.osmand.plus.utils.InsetsUtils
import net.osmand.plus.widgets.dialogbutton.DialogButton
import java.util.Locale

class StarMapSearchDialogFragment : BaseFullScreenDialogFragment() {

	private enum class ScreenMode {
		EXPLORE,
		FULL_SEARCH
	}

	private data class CatalogsBackState(
		val query: String,
		val sortMode: StarMapSearchSortMode
	)

	private data class ExploreKind(
		val category: StarMapSearchCategoryFilter,
		@StringRes val titleRes: Int,
		val iconRes: Int,
		val colorKey: String
	)

	private data class ExploreRowConfig(
		val quickPresetType: StarMapSearchQuickPresetType,
		val iconRes: Int,
		@StringRes val titleRes: Int,
		@StringRes val subtitleRes: Int? = null
	)

	private lateinit var searchAdapter: StarMapSearchResultsAdapter
	private lateinit var catalogsAdapter: StarMapCatalogsAdapter
	private lateinit var searchState: StarMapSearchState
	private val preparedEntries = mutableListOf<StarMapSearchEntry>()
	private val visibleEntries = mutableListOf<StarMapSearchEntry>()
	private val preparedCatalogEntries = mutableListOf<StarMapCatalogEntry>()
	private val visibleCatalogEntries = mutableListOf<StarMapCatalogEntry>()
	private val searchPreparedDataFactory by lazy {
		StarMapSearchPreparedDataFactory(dataProvider, nightMode)
	}
	private val searchHelper by lazy {
		StarMapSearchHelper(requireContext(), app.uiUtilities, nightMode)
	}

	private lateinit var searchResultsPanel: View
	private lateinit var searchRecycler: RecyclerView
	private lateinit var exploreContainer: View
	private lateinit var fullSearchContainer: LinearLayout
	private lateinit var filterHead: ChizuFilterHead
	private lateinit var exploreSearchBar: SearchBar
	private lateinit var sortProgress: View
	private lateinit var emptyStateContainer: View
	private lateinit var emptyStateIcon: ImageView
	private lateinit var emptyStateTitle: TextView
	private lateinit var emptyStateDescription: TextView
	private lateinit var emptyStateResetButton: DialogButton
	private lateinit var recentChipsContainer: LinearLayout
	private lateinit var recentChipsScroll: View
	private lateinit var watchNowRow: View
	private lateinit var solarEclipseRow: View
	private lateinit var lunarEclipseRow: View
	private lateinit var categoriesContainer: LinearLayout
	private lateinit var myDataContainer: LinearLayout
	private lateinit var catalogsContainer: LinearLayout
	private lateinit var catalogsViewAllRow: View
	private lateinit var catalogsViewAllCount: TextView

	private var filterAndSortJob: Job? = null
	private var filterAndSortRequestId = 0
	private var catalogDescriptions: Map<String, String>? = null
	private var catalogDescriptionsJob: Job? = null

	private var currentMode: ScreenMode = ScreenMode.EXPLORE
	private var wasInfoHeaderVisible = false
	private val widToDisplayName = mutableMapOf<String, String>()
	private var previousSoftInputMode: Int? = null
	private var catalogsBackState: CatalogsBackState? = null
	private var dismissOnBrowseBack = false
	private var pendingInitialCatalogWid: String? = null

	private val dataProvider: AstroDataProvider by lazy {
		PluginsHelper.requirePlugin(AstronomyPlugin::class.java).dataProvider
	}

	private val plugin: AstronomyPlugin by lazy {
		PluginsHelper.requirePlugin(AstronomyPlugin::class.java)
	}

	private val astroSettings: AstronomyPluginSettings by lazy {
		plugin.astroSettings
	}

	var onObjectSelected: ((SkyObject) -> Unit)? = null

	companion object {
		const val TAG = "StarMapSearchDialog"
		private const val FEATURED_CATALOGS_COUNT = 5

		private const val ARG_INITIAL_CATALOG_WID = "initial_catalog_wid"
		private const val KEY_MODE = "mode"

		private const val GROUP_VISIBLE = "visible"
		private const val GROUP_MY_DATA = "mydata"
		private const val GROUP_SORT = "sort"
		private const val NAKED_EYE = "eye"
		private const val SORT_NAME = "name"
		private const val SORT_ADDED = "added"

		private const val KEY_CATALOGS_BACK_QUERY = "catalogs_back_query"
		private const val KEY_CATALOGS_BACK_SORT = "catalogs_back_sort"
		private const val KEY_DISMISS_ON_BROWSE_BACK = "dismiss_on_browse_back"
		private val FEATURED_CATALOG_WIDS = listOf(
			"Q14530",    // Messier
			"Q857461",   // Caldwell
			"Q2661779",  // Collinder
			"Q55712879", // Supernova Catalog
			"Q3247327",  // Barnard
			"Q91442269", // Trumpler catalogue
			"Q4999741"   // Burnham
		)

		fun newInstance(initialCatalogWid: String? = null): StarMapSearchDialogFragment {
			return StarMapSearchDialogFragment().apply {
				arguments = Bundle().apply {
					initialCatalogWid?.takeIf { it.isNotEmpty() }?.let {
						putString(ARG_INITIAL_CATALOG_WID, it)
					}
				}
			}
		}
	}

	override fun getThemeId(): Int = if (nightMode) R.style.OsmandMaterialDarkTheme else R.style.OsmandMaterialLightTheme

	override fun getDialogThemeId(): Int = getThemeId()

	override fun getStatusBarColorId(): Int = android.R.color.transparent

	override fun getThemeUsageContext(): ThemeUsageContext = ThemeUsageContext.APP

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		searchState = StarMapSearchState(savedInstanceState)
		syncRecentChipsWithSession()
		restoreUiState(savedInstanceState)
		if (savedInstanceState == null) {
			pendingInitialCatalogWid = arguments?.getString(ARG_INITIAL_CATALOG_WID)?.takeIf { it.isNotEmpty() }
			dismissOnBrowseBack = pendingInitialCatalogWid != null
		}
	}

	override fun isBackPressedCallbackEnabled(): Boolean = true

	override fun handleBackPressed() {
		if (!handleBackPressedInternal()) {
			super.handleBackPressed()
		}
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putString(KEY_MODE, currentMode.name)
		catalogsBackState?.let {
			outState.putString(KEY_CATALOGS_BACK_QUERY, it.query)
			outState.putString(KEY_CATALOGS_BACK_SORT, it.sortMode.name)
		}
		outState.putBoolean(KEY_DISMISS_ON_BROWSE_BACK, dismissOnBrowseBack)
		searchState.save(outState)
	}

	override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
		return themedInflater.inflate(R.layout.dialog_star_map_search, container, false)
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		AndroidUiHelper.setStatusBarContentColor(view, nightMode)
		applyRedFilter(isRedFilterEnabled())
		bindViews(view)
		refreshPreparedEntries()
		setupSearchRecycler()
		setupExploreContent()
		setupListeners()
		applySearchSoftInputMode()
		renderRecentChips()
		pendingInitialCatalogWid?.let { initialCatalogWid ->
			pendingInitialCatalogWid = null
			clearCatalogsBackState()
			openFullSearch(StarMapSearchQuickPresetType.CATALOG_WID, initialCatalogWid)
			return
		}
		applyMode(currentMode, requestKeyboard = false)
		applyFiltersAndSort(scrollToTop = false)
	}

	override fun onStart() {
		super.onStart()
		syncDialogVisibilityWithFragmentState()
	}

	fun applyRedFilter(enabled: Boolean) {
		StarMapFragment.applyRedFilterToViews(enabled, view)
	}

	private fun isRedFilterEnabled(): Boolean {
		return (parentFragment as? StarMapFragment)?.starView?.showRedFilter
			?: astroSettings.getStarMapConfig().showRedFilter
	}

	override fun onHiddenChanged(hidden: Boolean) {
		super.onHiddenChanged(hidden)
		syncDialogVisibilityWithFragmentState()
		if (!hidden) {
			refreshPreparedEntries()
			setupMyDataRows()
			setupCatalogRows()
			applyFiltersAndSort(scrollToTop = false)
		}
	}

	override fun onDestroyView() {
		filterAndSortJob?.cancel()
		filterAndSortJob = null
		if (::sortProgress.isInitialized) {
			sortProgress.isVisible = false
		}
		restoreSearchSoftInputMode()
		super.onDestroyView()
	}

	override fun getInsetTargets(): InsetTargetsCollection {
		val collection = super.getInsetTargets()
		collection.removeType(InsetTarget.Type.ROOT_INSET)
		collection.add(InsetTarget.createScrollable(R.id.search_results))
		collection.add(InsetTarget.createScrollable(R.id.explore_container))
		collection.add(
			InsetTarget.createCustomBuilder(R.id.explore_mode_container)
				.portraitSides(InsetsUtils.InsetSide.TOP)
				.landscapeSides(InsetsUtils.InsetSide.TOP, InsetsUtils.InsetSide.LEFT, InsetsUtils.InsetSide.RIGHT)
				.applyPadding(true)
				.build()
		)
		collection.add(
			InsetTarget.createCustomBuilder(R.id.full_search_container)
				.portraitSides(InsetsUtils.InsetSide.TOP)
				.landscapeSides(InsetsUtils.InsetSide.TOP, InsetsUtils.InsetSide.LEFT, InsetsUtils.InsetSide.RIGHT)
				.applyPadding(true)
				.build()
		)
		return collection
	}

	private fun bindViews(root: View) {
		exploreContainer = root.findViewById(R.id.explore_mode_container)
		fullSearchContainer = root.findViewById(R.id.full_search_container)
		exploreSearchBar = root.findViewById(R.id.explore_search_bar)
		recentChipsContainer = root.findViewById(R.id.recent_chips_container)
		recentChipsScroll = root.findViewById(R.id.recent_chips_scroll)
		watchNowRow = root.findViewById(R.id.watch_now_row)
		solarEclipseRow = root.findViewById(R.id.solar_eclipse_row)
		lunarEclipseRow = root.findViewById(R.id.lunar_eclipse_row)
		categoriesContainer = root.findViewById(R.id.categories_rows_container)
		myDataContainer = root.findViewById(R.id.my_data_rows_container)
		catalogsContainer = root.findViewById(R.id.catalogs_rows_container)
		catalogsViewAllRow = root.findViewById(R.id.catalogs_view_all_row)
		catalogsViewAllCount = root.findViewById(R.id.catalogs_view_all_count)

		searchResultsPanel = themedInflater.inflate(R.layout.view_star_search_results_panel, fullSearchContainer, false)
		sortProgress = searchResultsPanel.findViewById(R.id.sort_progress)
		emptyStateContainer = searchResultsPanel.findViewById(R.id.empty_state_container)
		emptyStateIcon = searchResultsPanel.findViewById(R.id.empty_state_icon)
		emptyStateTitle = searchResultsPanel.findViewById(R.id.empty_state_title)
		emptyStateDescription = searchResultsPanel.findViewById(R.id.empty_state_description)
		emptyStateResetButton = searchResultsPanel.findViewById(R.id.empty_state_reset_button)
		applyEmptyStateButtonStyle()
		searchRecycler = searchResultsPanel.findViewById(R.id.search_results)
		fullSearchContainer.addView(
			searchResultsPanel,
			LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
		)
	}

	private fun setupSearchRecycler() {
		searchAdapter = StarMapSearchResultsAdapter(
			uiUtilities = app.uiUtilities,
			nightMode = nightMode,
			visibleEntries = visibleEntries,
			widToDisplayName = widToDisplayName,
			shouldShowInfoHeader = ::shouldShowInfoHeader,
			useExploreRowLayout = ::isMyDataMode,
			categoryPresetProvider = searchState::categoryPreset,
			eventTextProvider = searchHelper::resolveEventText,
			onEntrySelected = ::onSearchEntrySelected
		)
		catalogsAdapter = StarMapCatalogsAdapter(
			uiUtilities = app.uiUtilities,
			nightMode = nightMode,
			visibleEntries = visibleCatalogEntries,
			onCatalogSelected = ::onCatalogSelected
		)
		searchRecycler.layoutManager = LinearLayoutManager(context)
		searchRecycler.adapter = searchAdapter
		searchRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
			override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
				if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
					filterHead.ownField?.let { AndroidUtils.hideSoftKeyboard(requireActivity(), it) }
				}
			}
		})
	}

	private fun setupExploreContent() {
		setupWatchNowRow()
		setupSolarEclipseRow()
		setupLunarEclipseRow()
		setupCategoryRows()
		setupMyDataRows()
		setupCatalogRows()
	}

	private fun setupWatchNowRow() {
		watchNowRow.setOnClickListener {
			openFullSearch(StarMapSearchQuickPresetType.WATCH_NOW, null)
		}
	}

	private fun setupSolarEclipseRow() {
		solarEclipseRow.setOnClickListener {
			(parentFragment as? StarMapFragment)?.toggleSolarEclipseMode()
			dismiss()
		}
	}

	private fun setupLunarEclipseRow() {
		lunarEclipseRow.setOnClickListener {
			(parentFragment as? StarMapFragment)?.toggleLunarEclipseMode()
			dismiss()
		}
	}

	private fun applySearchSoftInputMode() {
		val window = activity?.window ?: return
		if (previousSoftInputMode == null) {
			previousSoftInputMode = window.attributes.softInputMode
		}
		window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
	}

	private fun restoreSearchSoftInputMode() {
		val window = activity?.window ?: return
		val softInputMode = previousSoftInputMode ?: return
		window.setSoftInputMode(softInputMode)
		previousSoftInputMode = null
	}

	private fun syncDialogVisibilityWithFragmentState() {
		if (isHidden) {
			restoreSearchSoftInputMode()
			dialog?.hide()
			return
		}
		val rootView = view ?: return
		applySearchSoftInputMode()
		dialog?.show()
		AndroidUiHelper.setStatusBarContentColor(rootView, nightMode)
	}

	private fun restoreUiState(savedInstanceState: Bundle?) {
		if (savedInstanceState == null) {
			return
		}
		currentMode = savedInstanceState.getString(KEY_MODE)?.let { runCatching { ScreenMode.valueOf(it) }.getOrNull() }
			?: ScreenMode.EXPLORE
		val catalogsBackSort = savedInstanceState.getString(KEY_CATALOGS_BACK_SORT)?.let {
			runCatching { StarMapSearchSortMode.valueOf(it) }.getOrNull()
		}
		val catalogsBackQuery = savedInstanceState.getString(KEY_CATALOGS_BACK_QUERY)
		catalogsBackState = if (catalogsBackSort != null && catalogsBackQuery != null) {
			CatalogsBackState(catalogsBackQuery, catalogsBackSort)
		} else {
			null
		}
		dismissOnBrowseBack = savedInstanceState.getBoolean(KEY_DISMISS_ON_BROWSE_BACK, false)
	}

	private fun setupCategoryRows() {
		categoriesContainer.removeAllViews()
		val categories = listOf(
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.CATEGORY_SOLAR_SYSTEM,
				iconRes = R.drawable.ic_action_planet_outlined,
				titleRes = R.string.astro_solar_system
			),
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.CATEGORY_CONSTELLATIONS,
				iconRes = R.drawable.ic_action_constellations,
				titleRes = R.string.astro_constellations
			),
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.CATEGORY_STARS,
				iconRes = R.drawable.ic_action_stars,
				titleRes = R.string.astro_stars
			),
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.CATEGORY_NEBULAS,
				iconRes = R.drawable.ic_action_nebulas,
				titleRes = R.string.astro_nebulas
			),
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.CATEGORY_STAR_CLUSTERS,
				iconRes = R.drawable.ic_action_star_clusters,
				titleRes = R.string.astro_star_clusters
			),
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.CATEGORY_DEEP_SKY,
				iconRes = R.drawable.ic_action_galaxy,
				titleRes = R.string.astro_deep_sky,
				subtitleRes = R.string.astro_explore_deep_sky_subtitle
			)
		)
		categories.forEachIndexed { index, config ->
			addExploreRow(
				container = categoriesContainer,
				iconRes = config.iconRes,
				title = getString(config.titleRes),
				subtitle = config.subtitleRes?.let(::getString),
				count = null,
				showDivider = index != categories.lastIndex
			) {
				openFullSearch(config.quickPresetType, null)
			}
		}
	}

	private fun setupListeners() {
		bindExploreSearchBarListeners()
		val iconColor = ColorUtilities.getDefaultIconColor(requireContext(), nightMode)
		exploreSearchBar.navigationIcon?.setTint(iconColor)
		exploreSearchBar.menu.findItem(R.id.action_search)?.icon?.setTint(iconColor)
		emptyStateResetButton.setOnClickListener { handleEmptyStateAction() }
		setupFilterHead()
	}

	// ---- 白い熊 地図 5.6.0+016: one list under the filter head, in place of the browse page, the two
	// search views, the tabs of “my data” and the sort and filter popups

	private fun setupFilterHead() {
		filterHead = ChizuFilterHead(fullSearchContainer.context, "stars")
		filterHead.id = R.id.chizu_filter_head
		filterHead.setBack { handleBrowseBackNavigation() }
		filterHead.useOwnField(getString(R.string.chizu_fl_hint_stars))
		filterHead.setListener(filterListener)
		filterHead.attachScrolling(searchRecycler)
		fullSearchContainer.addView(
			filterHead, 0,
			LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
		)
		filterHead.setQueryText(searchState.query)
	}

	private val filterListener = object : ChizuFilterHead.Listener {
		override fun onQuery(text: String) {
			if (text != searchState.query) {
				searchState.query = text
				applyFiltersAndSort(scrollToTop = true)
			}
		}

		override fun onClearAll() {
			searchState.clearFilters()
			applyFiltersAndSort(scrollToTop = true)
		}

		override fun onState(stateId: String?) {
			searchState.selectCategory(stateId?.let(StarMapSearchCategoryFilter::valueOf))
			applyFiltersAndSort(scrollToTop = true)
		}

		override fun onChip(group: ChizuFilterModel.Group, chip: ChizuFilterModel.Chip) {
			val on = chip.on != ChizuFilterModel.Chip.OFF
			when (group.id) {
				GROUP_SORT -> searchState.sortMode = when (chip.id) {
					SORT_NAME -> if (searchState.sortMode == StarMapSearchSortMode.NAME_ASC) {
						StarMapSearchSortMode.NAME_DESC
					} else {
						StarMapSearchSortMode.NAME_ASC
					}
					SORT_ADDED -> if (searchState.sortMode == StarMapSearchSortMode.NEWEST_FIRST) {
						StarMapSearchSortMode.OLDEST_FIRST
					} else {
						StarMapSearchSortMode.NEWEST_FIRST
					}
					else -> StarMapSearchSortMode.valueOf(chip.id)
				}
				GROUP_MY_DATA -> {
					searchState.myData = if (on) null else StarMapSearchQuickPresetType.valueOf(chip.id)
					if (searchState.myData == null && (searchState.sortMode == StarMapSearchSortMode.NEWEST_FIRST ||
							searchState.sortMode == StarMapSearchSortMode.OLDEST_FIRST)) {
						searchState.sortMode = StarMapSearchSortMode.NAME_ASC // nothing was “added” to the whole sky
					}
				}
				GROUP_VISIBLE -> if (chip.id == NAKED_EYE) {
					searchState.nakedEyeOnly = !on
				} else {
					searchState.typeFilter = if (on) StarMapSearchTypeFilter.SHOW_ALL else StarMapSearchTypeFilter.valueOf(chip.id)
				}
			}
			applyFiltersAndSort(scrollToTop = true)
		}

		override fun onTokenRemoved(group: ChizuFilterModel.Group, chip: ChizuFilterModel.Chip) {
			if (group.id == GROUP_SORT) {
				searchState.sortMode = StarMapSearchSortMode.NAME_ASC
				applyFiltersAndSort(scrollToTop = true)
			} else {
				onChip(group, chip)
			}
		}
	}

	private fun updateFilterHead() {
		if (!::filterHead.isInitialized) {
			return
		}
		val c = filterHead.context
		val model = ChizuFilterModel()
		filterHead.ownField?.hint = getListTitle()
		if (shouldShowCatalogEntries()) {
			model.total = getBrowsableCatalogEntries().size
		} else {
			// what the list one is in holds, before any filter
			val scope = preparedEntries.filter {
				searchState.quickPresetType.matches(it, searchState.quickPresetCatalogWid)
			}
			model.total = scope.size
			addKinds(c, model, scope)
			addVisibility(c, model)
			addMyData(c, model, scope)
		}
		model.found = getCurrentResultsCount()
		addSorting(c, model)
		filterHead.setModel(model)
	}

	private fun addKinds(c: Context, model: ChizuFilterModel, scope: List<StarMapSearchEntry>) {
		model.stateLabel = getString(R.string.chizu_fl_g_kind)
		model.stateIcon = R.drawable.ic_action_telescope
		model.allIcon = R.drawable.ic_action_telescope
		val counts = scope.groupingBy { it.category }.eachCount()
		val kinds = listOf(
			ExploreKind(StarMapSearchCategoryFilter.SOLAR_SYSTEM, R.string.astro_solar_system, R.drawable.ic_action_planet_outlined, ChizuFilterStyle.ORANGE),
			ExploreKind(StarMapSearchCategoryFilter.CONSTELLATIONS, R.string.astro_constellations, R.drawable.ic_action_constellations, ChizuFilterStyle.LIGHT_BLUE),
			ExploreKind(StarMapSearchCategoryFilter.STARS, R.string.astro_stars, R.drawable.ic_action_stars, ChizuFilterStyle.BASE),
			ExploreKind(StarMapSearchCategoryFilter.NEBULAS, R.string.astro_nebulas, R.drawable.ic_action_nebulas, ChizuFilterStyle.ROSE),
			ExploreKind(StarMapSearchCategoryFilter.STAR_CLUSTERS, R.string.astro_star_clusters, R.drawable.ic_action_star_clusters, ChizuFilterStyle.GREEN),
			ExploreKind(StarMapSearchCategoryFilter.DEEP_SKY, R.string.astro_deep_sky, R.drawable.ic_action_galaxy, ChizuFilterStyle.BLUE)
		)
		val chosen = searchState.categoryPreset()
		val present = kinds.filter { (counts[it.category] ?: 0) > 0 || it.category == chosen }
		if (present.size > 1 || chosen != null) {
			present.forEach {
				model.states.add(
					ChizuFilterModel.State(
						it.category.name, getString(it.titleRes), it.iconRes,
						ChizuFilterStyle.color(c, it.colorKey), counts[it.category] ?: 0
					)
				)
			}
			model.chosenState = chosen?.name
		}
	}

	private fun addVisibility(c: Context, model: ChizuFilterModel) {
		val group = ChizuFilterModel.Group(
			GROUP_VISIBLE, getString(R.string.chizu_fl_g_visible), R.drawable.ic_action_moon,
			ChizuFilterStyle.color(c, ChizuFilterStyle.GREEN)
		)
		group.add(chip(group, StarMapSearchTypeFilter.VISIBLE_NOW.name, R.string.chizu_fl_visible_now, R.drawable.ic_action_time,
			searchState.typeFilter == StarMapSearchTypeFilter.VISIBLE_NOW))
		group.add(chip(group, StarMapSearchTypeFilter.VISIBLE_TONIGHT.name, R.string.chizu_fl_visible_tonight, R.drawable.ic_action_moon,
			searchState.typeFilter == StarMapSearchTypeFilter.VISIBLE_TONIGHT))
		group.add(chip(group, NAKED_EYE, R.string.chizu_fl_naked_eye, R.drawable.ic_action_view, searchState.nakedEyeOnly))
		model.groups.add(group)
		group.chips.forEach { model.defaultPins.add(ChizuFilterPrefs.pin(GROUP_VISIBLE, it.id)) }
	}

	private fun addMyData(c: Context, model: ChizuFilterModel, scope: List<StarMapSearchEntry>) {
		val group = ChizuFilterModel.Group(
			GROUP_MY_DATA, getString(R.string.chizu_fl_g_my_data), R.drawable.ic_action_bookmark,
			ChizuFilterStyle.color(c, ChizuFilterStyle.LIGHT_BLUE)
		)
		fun add(type: StarMapSearchQuickPresetType, @StringRes titleRes: Int, iconRes: Int) {
			group.add(chip(group, type.name, titleRes, iconRes, searchState.myData == type)
				.count(scope.count { type.matches(it, null) }))
		}
		add(StarMapSearchQuickPresetType.MY_DATA_FAVORITES, R.string.favorites_item, R.drawable.ic_action_bookmark)
		add(StarMapSearchQuickPresetType.MY_DATA_DAILY_PATH, R.string.astro_daily_path, R.drawable.ic_action_target_path_on)
		add(StarMapSearchQuickPresetType.MY_DATA_DIRECTIONS, R.string.astro_directions, R.drawable.ic_action_target_direction_on)
		model.groups.add(group)
		model.defaultPins.add(ChizuFilterPrefs.pin(GROUP_MY_DATA, StarMapSearchQuickPresetType.MY_DATA_FAVORITES.name))
	}

	private fun addSorting(c: Context, model: ChizuFilterModel) {
		val mode = searchState.sortMode
		val group = ChizuFilterModel.Group(
			GROUP_SORT, getString(R.string.chizu_fl_group_sort), R.drawable.ic_action_sort,
			ChizuFilterStyle.color(c, ChizuFilterStyle.BASE)
		)
		group.sort = true
		group.defaultChip = SORT_NAME
		group.reversed = mode == StarMapSearchSortMode.NAME_DESC
		fun add(id: String, @StringRes titleRes: Int, iconRes: Int, on: Boolean, up: Boolean? = null) {
			val chip = chip(group, id, titleRes, iconRes, on)
			chip.pinnable = false
			val name = getString(titleRes)
			chip.help = getString(if (up != null) R.string.chizu_fl_sort_flip_help else R.string.chizu_fl_sort_help, name)
			if (on && up != null) {
				val shown = name + if (up) " ↑" else " ↓"
				chip.chipLabel = shown
				chip.tokenLabel = shown
			}
			group.add(chip)
		}
		add(SORT_NAME, R.string.shared_string_name, R.drawable.ic_action_sort_by_name_ascending,
			mode == StarMapSearchSortMode.NAME_ASC || mode == StarMapSearchSortMode.NAME_DESC, mode != StarMapSearchSortMode.NAME_DESC)
		if (!shouldShowCatalogEntries()) {
			fun add(sort: StarMapSearchSortMode, @StringRes titleRes: Int, iconRes: Int) = add(sort.name, titleRes, iconRes, mode == sort)
			add(StarMapSearchSortMode.BRIGHTEST_FIRST, R.string.chizu_fl_sort_brightest, R.drawable.ic_action_sort_brightest)
			add(StarMapSearchSortMode.FAINTEST_FIRST, R.string.chizu_fl_sort_faintest, R.drawable.ic_action_sort_faintest)
			add(StarMapSearchSortMode.RISES_SOONEST, R.string.chizu_fl_sort_rises, R.drawable.ic_action_sort_rises)
			add(StarMapSearchSortMode.SETS_SOONEST, R.string.chizu_fl_sort_sets, R.drawable.ic_action_sort_sets)
			if (isMyDataMode()) {
				add(SORT_ADDED, R.string.chizu_fl_sort_date, R.drawable.ic_action_sort_date_31,
					mode == StarMapSearchSortMode.NEWEST_FIRST || mode == StarMapSearchSortMode.OLDEST_FIRST,
					mode == StarMapSearchSortMode.OLDEST_FIRST)
			}
		}
		model.groups.add(group)
	}

	private fun chip(group: ChizuFilterModel.Group, id: String, @StringRes titleRes: Int, iconRes: Int, on: Boolean): ChizuFilterModel.Chip {
		return ChizuFilterModel.Chip(id, getString(titleRes), iconRes, group.color).on(on)
	}

	/** Which list this is, in the empty field: the whole sky, the catalogues, or one catalogue by name. */
	private fun getListTitle(): String {
		return when (searchState.quickPresetType) {
			StarMapSearchQuickPresetType.CATALOGS -> getString(R.string.astro_catalogs)
			StarMapSearchQuickPresetType.CATALOG_WID ->
				preparedCatalogEntries.firstOrNull { it.catalog.wid == searchState.quickPresetCatalogWid }?.displayName
					?: getString(R.string.chizu_fl_hint_stars)
			else -> getString(R.string.chizu_fl_hint_stars)
		}
	}

	private fun openFullSearch(quickPresetType: StarMapSearchQuickPresetType, catalogWid: String?, query: String = "") {
		searchState.prepareForExploreEntry(quickPresetType, catalogWid)
		searchState.query = query
		applyMode(ScreenMode.FULL_SEARCH, requestKeyboard = quickPresetType == StarMapSearchQuickPresetType.NONE && query.isEmpty())
		applyFiltersAndSort(scrollToTop = true)
	}

	private fun applyMode(mode: ScreenMode, requestKeyboard: Boolean) {
		currentMode = mode
		val fullSearch = mode == ScreenMode.FULL_SEARCH
		exploreContainer.isVisible = !fullSearch
		fullSearchContainer.isVisible = fullSearch
		filterHead.setQueryText(searchState.query)
		filterHead.ownField?.let { field ->
			if (fullSearch && requestKeyboard) {
				field.requestFocus()
				AndroidUtils.softKeyboardDelayed(requireActivity(), field)
			} else {
				field.clearFocus()
				AndroidUtils.hideSoftKeyboard(requireActivity(), field)
			}
		}
		updateInfoCard()
		updateEmptyStateContent()
		updateEmptyStateVisibility()
	}

	private fun handleBackPressedInternal(): Boolean {
		if (!::fullSearchContainer.isInitialized || currentMode != ScreenMode.FULL_SEARCH) {
			return false
		}
		handleBrowseBackNavigation()
		return true
	}

	private fun shouldShowInfoHeader(): Boolean {
		return currentMode == ScreenMode.FULL_SEARCH &&
			!shouldShowCatalogEntries() &&
			searchState.query.isBlank() &&
			searchState.categoryPreset() != null
	}

	/** Whether “my data” itself holds nothing, not only what the other filters leave of it. */
	private fun isMyDataEmpty(): Boolean {
		val type = searchState.myData ?: return false
		return preparedEntries.none { type.matches(it, null) }
	}

	private fun updateEmptyStateContent() {
		if (!::emptyStateTitle.isInitialized || !::emptyStateDescription.isInitialized || !::emptyStateResetButton.isInitialized) {
			return
		}
		if (isMyDataEmpty()) {
			val (iconRes, titleRes, descriptionRes) = when (searchState.myData) {
				StarMapSearchQuickPresetType.MY_DATA_DIRECTIONS -> Triple(
					R.drawable.ic_action_bookmark,
					R.string.astro_my_data_no_directions_title,
					R.string.astro_my_data_no_directions_description
				)
				StarMapSearchQuickPresetType.MY_DATA_DAILY_PATH -> Triple(
					R.drawable.ic_action_target_path_off,
					R.string.astro_my_data_no_daily_paths_title,
					R.string.astro_my_data_no_daily_paths_description
				)
				else -> Triple(
					R.drawable.ic_action_bookmark,
					R.string.astro_my_data_no_favorites_title,
					R.string.astro_my_data_no_favorites_description
				)
			}
			emptyStateIcon.setImageDrawable(app.uiUtilities.getIcon(iconRes, ColorUtilities.getDefaultIconColorId(nightMode)))
			emptyStateTitle.setText(titleRes)
			emptyStateDescription.setText(descriptionRes)
			emptyStateResetButton.setTitleId(R.string.astro_go_to_map)
		} else {
			emptyStateIcon.setImageDrawable(app.uiUtilities.getIcon(R.drawable.ic_action_ufo, ColorUtilities.getDefaultIconColorId(nightMode)))
			emptyStateTitle.setText(R.string.nothing_found)
			emptyStateDescription.setText(R.string.astro_search_empty_description)
			emptyStateResetButton.setTitleId(R.string.shared_string_reset)
		}
	}

	private fun handleEmptyStateAction() {
		if (isMyDataEmpty()) {
			dismiss()
			return
		}
		searchState.clearFilters()
		searchState.query = ""
		filterHead.setQueryText("")
		applyFiltersAndSort(scrollToTop = true)
	}

	private fun bindExploreSearchBarListeners() {
		exploreSearchBar.setNavigationOnClickListener { dismiss() }
		exploreSearchBar.setOnClickListener { openFullSearch(StarMapSearchQuickPresetType.NONE, null) }
		exploreSearchBar.setOnMenuItemClickListener { item ->
			if (item.itemId == R.id.action_search) {
				openFullSearch(StarMapSearchQuickPresetType.NONE, null)
				true
			} else {
				false
			}
		}
	}

	private fun setupMyDataRows() {
		myDataContainer.removeAllViews()
		val config = astroSettings.getStarMapConfig()
		val items = listOf(
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.MY_DATA_FAVORITES,
				iconRes = R.drawable.ic_action_bookmark_filled,
				titleRes = R.string.favorites_item
			) to config.favorites.size,
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.MY_DATA_DAILY_PATH,
				iconRes = R.drawable.ic_action_target_path_on,
				titleRes = R.string.astro_daily_path
			) to config.celestialPaths.size,
			ExploreRowConfig(
				quickPresetType = StarMapSearchQuickPresetType.MY_DATA_DIRECTIONS,
				iconRes = R.drawable.ic_action_target_direction_on,
				titleRes = R.string.astro_directions
			) to config.directions.size
		)
		items.forEachIndexed { index, (rowConfig, count) ->
			addExploreRow(
				container = myDataContainer,
				iconRes = rowConfig.iconRes,
				title = getString(rowConfig.titleRes),
				subtitle = null,
				count = count,
				showDivider = index != items.lastIndex
			) {
				openFullSearch(rowConfig.quickPresetType, null)
			}
		}
	}

	private fun setupCatalogRows() {
		catalogsContainer.removeAllViews()
		val featuredCatalogs = getFeaturedCatalogEntries()
		featuredCatalogs.forEachIndexed { index, entry ->
			addExploreRow(
				container = catalogsContainer,
				iconRes = R.drawable.ic_action_book_info,
				iconColorRes = ColorUtilities.getDefaultIconColorId(nightMode),
				title = entry.displayName,
				subtitle = null,
				count = null,
				showDivider = index != featuredCatalogs.lastIndex
			) {
				clearCatalogsBackState()
				openFullSearch(StarMapSearchQuickPresetType.CATALOG_WID, entry.catalog.wid)
			}
		}
		catalogsViewAllCount.text = getBrowsableCatalogEntries().size.toString()
		catalogsViewAllRow.setOnClickListener {
			openFullSearch(StarMapSearchQuickPresetType.CATALOGS, null)
		}
	}

	private fun getBrowsableCatalogEntries(): List<StarMapCatalogEntry> {
		return preparedCatalogEntries.filter { it.objectCount > 0 }
	}

	private fun getFeaturedCatalogEntries(): List<StarMapCatalogEntry> {
		val entriesByWid = preparedCatalogEntries.associateBy { it.catalog.wid }
		val prioritizedEntries = FEATURED_CATALOG_WIDS.mapNotNull(entriesByWid::get)
		if (prioritizedEntries.size >= FEATURED_CATALOGS_COUNT) {
			return prioritizedEntries.take(FEATURED_CATALOGS_COUNT)
		}
		val selectedWids = prioritizedEntries.mapTo(linkedSetOf()) { it.catalog.wid }
		val fallbackEntries = preparedCatalogEntries.filter { it.catalog.wid !in selectedWids }
		return (prioritizedEntries + fallbackEntries).take(FEATURED_CATALOGS_COUNT)
	}

	private fun addExploreRow(
		container: LinearLayout,
		iconRes: Int,
		iconColorRes: Int = ColorUtilities.getActiveIconColorId(nightMode),
		title: String,
		subtitle: String?,
		count: Int?,
		showDivider: Boolean = true,
		onClick: (() -> Unit)?
	) {
		val row = themedInflater.inflate(R.layout.item_astro_explore_row, container, false)
		val icon = row.findViewById<ImageView>(R.id.row_icon)
		val titleView = row.findViewById<TextView>(R.id.row_title)
		val subtitleView = row.findViewById<TextView>(R.id.row_subtitle)
		val countView = row.findViewById<TextView>(R.id.row_count)
		val divider = row.findViewById<View>(R.id.row_divider)

		icon.setImageDrawable(app.uiUtilities.getIcon(iconRes, iconColorRes))
		titleView.text = title
		subtitleView.text = subtitle
		subtitleView.isVisible = !subtitle.isNullOrEmpty()

		if (count != null) {
			countView.isVisible = true
			countView.text = count.toString()
		} else {
			countView.isVisible = false
		}
		divider.isVisible = showDivider

		if (onClick != null) {
			row.setOnClickListener { onClick.invoke() }
		} else {
			row.setOnClickListener(null)
			row.isClickable = false
			row.isFocusable = false
		}
		container.addView(row)
	}

	private fun isMyDataMode(): Boolean = searchState.myData != null

	private fun handleBrowseBackNavigation() {
		if (!restoreCatalogsListIfNeeded()) {
			if (dismissOnBrowseBack) {
				dismiss()
			} else {
				applyMode(ScreenMode.EXPLORE, requestKeyboard = false)
			}
		}
	}

	private fun restoreCatalogsListIfNeeded(): Boolean {
		val backState = catalogsBackState ?: return false
		if (searchState.quickPresetType != StarMapSearchQuickPresetType.CATALOG_WID) {
			return false
		}
		searchState.prepareForExploreEntry(StarMapSearchQuickPresetType.CATALOGS, null)
		searchState.query = backState.query
		searchState.sortMode = backState.sortMode
		clearCatalogsBackState()
		applyMode(ScreenMode.FULL_SEARCH, requestKeyboard = false)
		applyFiltersAndSort(scrollToTop = true)
		return true
	}

	private fun clearCatalogsBackState() {
		catalogsBackState = null
	}

	private fun refreshPreparedEntries() {
		val parent = parentFragment as? StarMapFragment
		val preparedData = searchPreparedDataFactory.create(requireContext(), parent, catalogDescriptions.orEmpty())
		preparedEntries.clear()
		preparedEntries.addAll(preparedData.entries)
		preparedCatalogEntries.clear()
		preparedCatalogEntries.addAll(preparedData.catalogEntries)
		widToDisplayName.clear()
		widToDisplayName.putAll(preparedData.widToDisplayName)
		searchHelper.updateComputationContext(preparedData.computationContext)
		loadCatalogDescriptions()
	}

	private fun loadCatalogDescriptions() {
		if (view == null || catalogDescriptions != null || catalogDescriptionsJob?.isActive == true) {
			return
		}
		catalogDescriptionsJob = viewLifecycleOwner.lifecycleScope.launch {
			val descriptions = searchPreparedDataFactory.loadCatalogDescriptions(app)
			catalogDescriptions = descriptions
			val updatedEntries = preparedCatalogEntries.map { it.copy(description = descriptions[it.catalog.wid]) }
			preparedCatalogEntries.clear()
			preparedCatalogEntries.addAll(updatedEntries)
			if (shouldShowCatalogEntries()) {
				applyFiltersAndSort(scrollToTop = false)
			}
		}
	}

	private fun shouldShowCatalogEntries(): Boolean {
		return searchState.quickPresetType == StarMapSearchQuickPresetType.CATALOGS
	}

	private fun updateResultsAdapter() {
		if (!::searchRecycler.isInitialized) {
			return
		}
		val expectedAdapter = if (shouldShowCatalogEntries()) catalogsAdapter else searchAdapter
		if (searchRecycler.adapter !== expectedAdapter) {
			searchRecycler.adapter = expectedAdapter
		}
	}

	private fun getCurrentResultsCount(): Int {
		return if (shouldShowCatalogEntries()) visibleCatalogEntries.size else visibleEntries.size
	}

	private fun updateInfoCard() {
		if (!::searchAdapter.isInitialized) {
			return
		}
		val isInfoHeaderVisible = shouldShowInfoHeader()
		when {
			wasInfoHeaderVisible && isInfoHeaderVisible -> searchAdapter.notifyItemChanged(0)
			wasInfoHeaderVisible -> searchAdapter.notifyItemRemoved(0)
			isInfoHeaderVisible -> searchAdapter.notifyItemInserted(0)
		}
		wasInfoHeaderVisible = isInfoHeaderVisible
	}

	@SuppressLint("NotifyDataSetChanged")
	private fun applyFiltersAndSort(scrollToTop: Boolean) {
		if (view == null) {
			return
		}
		filterAndSortJob?.cancel()
		val requestId = ++filterAndSortRequestId
		val stateSnapshot = searchState.snapshot()
		val isCatalogsMode = shouldShowCatalogEntries()
		val preparedEntriesSnapshot = preparedEntries.toList()
		val preparedCatalogEntriesSnapshot = preparedCatalogEntries.toList()
		updateResultsAdapter()
		updateInfoCard()
		updateFilterHead()
		updateEmptyStateContent()
		updateSortProgressVisibility(true)
		if (::emptyStateContainer.isInitialized) {
			emptyStateContainer.isVisible = false
		}
		filterAndSortJob = viewLifecycleOwner.lifecycleScope.launch {
			try {
				if (isCatalogsMode) {
					val filteredCatalogs = withContext(Dispatchers.Default) {
						filterAndSortCatalogs(stateSnapshot, preparedCatalogEntriesSnapshot)
					}
					if (requestId != filterAndSortRequestId || view == null) {
						return@launch
					}
					visibleCatalogEntries.clear()
					visibleCatalogEntries.addAll(filteredCatalogs)
					catalogsAdapter.notifyDataSetChanged()
				} else {
					val insertionOrderById = getMyDataInsertionOrderMap(stateSnapshot.myData)
					val filteredEntries = withContext(Dispatchers.Default) {
						stateSnapshot.filterAndSort(
							preparedEntries = preparedEntriesSnapshot.map { it.copy() },
							visibleTonightProvider = searchHelper::getVisibleTonight,
							riseSortValueProvider = searchHelper::getRiseSortValue,
							setSortValueProvider = searchHelper::getSetSortValue,
							insertionOrderProvider = { entry -> insertionOrderById[entry.objectRef.id] }
						)
					}
					if (requestId != filterAndSortRequestId || view == null) {
						return@launch
					}
					visibleEntries.clear()
					visibleEntries.addAll(filteredEntries)
					searchAdapter.notifyDataSetChanged()
				}
				if (scrollToTop && ::searchRecycler.isInitialized && getCurrentResultsCount() > 0) {
					searchRecycler.scrollToPosition(0)
				}
				updateFilterHead()
				updateEmptyStateVisibility()
			} finally {
				if (requestId == filterAndSortRequestId && view != null) {
					updateSortProgressVisibility(false)
				}
			}
		}
	}

	private fun filterAndSortCatalogs(
		stateSnapshot: StarMapSearchStateSnapshot,
		preparedCatalogEntries: List<StarMapCatalogEntry>
	): List<StarMapCatalogEntry> {
		val queryLower = stateSnapshot.query.trim().lowercase(Locale.getDefault())
		val filteredEntries = preparedCatalogEntries.filter { entry ->
			if (entry.objectCount <= 0) {
				return@filter false
			}
			if (queryLower.isEmpty()) {
				true
			} else {
				entry.displayName.lowercase(Locale.getDefault()).contains(queryLower) ||
					entry.description.orEmpty().lowercase(Locale.getDefault()).contains(queryLower)
			}
		}
		return when (stateSnapshot.sortMode) {
			StarMapSearchSortMode.NAME_DESC -> filteredEntries.sortedByDescending { it.displayName.lowercase(Locale.getDefault()) }
			else -> filteredEntries.sortedBy { it.displayName.lowercase(Locale.getDefault()) }
		}
	}

	private fun updateSortProgressVisibility(isVisible: Boolean) {
		if (::sortProgress.isInitialized) {
			sortProgress.isVisible = isVisible
		}
	}

	private fun applyEmptyStateButtonStyle() {
		val context = emptyStateResetButton.context
		AndroidUtils.setBackground(
			context,
			emptyStateResetButton.buttonView,
			nightMode,
			R.drawable.dlg_btn_secondary_light,
			R.drawable.dlg_btn_secondary_dark
		)
		AndroidUtils.setBackground(
			context,
			emptyStateResetButton.findViewById(R.id.button_container),
			nightMode,
			R.drawable.ripple_solid_light,
			R.drawable.ripple_solid_dark
		)
		emptyStateResetButton.findViewById<TextView>(R.id.button_text)?.setTextColor(
			AppCompatResources.getColorStateList(
				context,
				if (nightMode) R.color.dlg_btn_secondary_text_dark else R.color.dlg_btn_secondary_text_light
			)
		)
	}

	private fun updateEmptyStateVisibility() {
		if (!::emptyStateContainer.isInitialized) return
		emptyStateContainer.isVisible = currentMode == ScreenMode.FULL_SEARCH && getCurrentResultsCount() == 0
	}

	private fun addRecentChip(entry: StarMapSearchEntry) {
		searchState.addRecentChip(entry.displayName, entry.objectRef.id)
		plugin.recentSearchChips.apply {
			clear()
			addAll(searchState.recentChips)
		}
		renderRecentChips()
	}

	private fun syncRecentChipsWithSession() {
		if (plugin.recentSearchChips.isEmpty()) {
			plugin.recentSearchChips.addAll(searchState.recentChips)
		} else {
			searchState.replaceRecentChips(plugin.recentSearchChips)
		}
	}

	private fun renderRecentChips() {
		if (!::recentChipsContainer.isInitialized) return
		recentChipsContainer.removeAllViews()
		recentChipsScroll.isVisible = searchState.recentChips.isNotEmpty()
		if (searchState.recentChips.isEmpty()) return

		searchState.recentChips.forEach { recentChip ->
			val chipCard = MaterialCardView(requireContext()).apply {
				radius = resources.getDimension(R.dimen.content_padding)
				cardElevation = 0f
				setCardBackgroundColor(
					ColorUtilities.getColorWithAlpha(
						ColorUtilities.getActiveColor(app, nightMode),
						0.12f
					)
				)
			}
			val chipText = TextView(requireContext()).apply {
				text = recentChip.label
				setTextColor(ColorUtilities.getActiveColor(app, nightMode))
				setPadding(
					resources.getDimensionPixelSize(R.dimen.content_padding),
					resources.getDimensionPixelSize(R.dimen.content_padding_small),
					resources.getDimensionPixelSize(R.dimen.content_padding),
					resources.getDimensionPixelSize(R.dimen.content_padding_small)
				)
				setTextSize(TypedValue.COMPLEX_UNIT_PX,
					resources.getDimensionPixelSize(R.dimen.default_desc_text_size).toFloat()
				)
			}
			chipCard.addView(chipText)
			chipCard.setOnClickListener {
				val selectedEntry = recentChip.objectId?.let { objectId ->
					preparedEntries.firstOrNull { it.objectRef.id == objectId }
				} ?: preparedEntries.firstOrNull {
					it.displayName.equals(recentChip.label, ignoreCase = true) ||
						it.objectRef.name.equals(recentChip.label, ignoreCase = true)
				}
				if (selectedEntry != null) {
					onSearchEntrySelected(selectedEntry)
				} else {
					openFullSearch(StarMapSearchQuickPresetType.NONE, null, recentChip.label)
				}
			}
			val lp = LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
			)
			lp.marginEnd = resources.getDimensionPixelSize(R.dimen.content_padding_small)
			recentChipsContainer.addView(chipCard, lp)
		}
	}

	private fun onSearchEntrySelected(entry: StarMapSearchEntry) {
		addRecentChip(entry)
		onObjectSelected?.invoke(entry.objectRef)
		parentFragmentManager.beginTransaction()
			.hide(this)
			.addToBackStack(TAG)
			.commit()
	}

	private fun onCatalogSelected(entry: StarMapCatalogEntry) {
		catalogsBackState = CatalogsBackState(
			query = searchState.query,
			sortMode = searchState.sortMode
		)
		openFullSearch(StarMapSearchQuickPresetType.CATALOG_WID, entry.catalog.wid)
	}

	private fun getMyDataInsertionOrderMap(quickPresetType: StarMapSearchQuickPresetType?): Map<String, Int> {
		val ids = when (quickPresetType) {
			StarMapSearchQuickPresetType.MY_DATA_FAVORITES -> astroSettings.getStarMapConfig().favorites.map { it.id }
			StarMapSearchQuickPresetType.MY_DATA_DAILY_PATH -> astroSettings.getStarMapConfig().celestialPaths.map { it.id }
			StarMapSearchQuickPresetType.MY_DATA_DIRECTIONS -> astroSettings.getStarMapConfig().directions.map { it.id }
			else -> emptyList()
		}
		return ids.withIndex().associate { indexedValue -> indexedValue.value to indexedValue.index }
	}

	override fun getAnalyticsScreen() = "star_map_search"
}
