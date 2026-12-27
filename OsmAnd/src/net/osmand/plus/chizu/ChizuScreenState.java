package net.osmand.plus.chizu;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;

import net.osmand.data.LatLon;
import net.osmand.data.RotatedTileBox;
import net.osmand.plus.OsmandApplication;
import net.osmand.plus.R;
import net.osmand.plus.activities.MapActivity;
import net.osmand.plus.base.ContextMenuFragment;
import net.osmand.plus.dashboard.DashBaseFragment;
import net.osmand.plus.mapcontextmenu.MapContextMenu;
import net.osmand.plus.mapcontextmenu.MapContextMenuFragment;
import net.osmand.plus.mapcontextmenu.other.MapMultiSelectionMenuFragment;
import net.osmand.plus.utils.NativeUtilities;
import net.osmand.plus.views.OsmandMapTileView;
import net.osmand.util.MapUtils;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 白い熊 地図 (first built as +013): the {@code screen_state} automation method — what the map on the screen shows,
 * as a link that opens the same spot again.
 * <p>
 * 自由作業盤 takes a screenshot on an edge swipe and asks the app in front what it shows; the answer
 * becomes the link kept with the picture. For 地図 that is {@code geo:<lat>,<lon>?z=<zoom>}: the
 * point whose menu is open, or else the middle of the visible map. 自由作業盤 accepts exactly that
 * form — a decimal point whatever the locale, no query besides {@code z}, no label — so the name of
 * the point travels beside it as {@code title}.
 * <p>
 * It answers from what is on the screen now and starts nothing. When no map is on the screen — the
 * app is in the background, or settings, a list, a dialog or the menu drawer cover the map — the
 * answer is {@code ERROR:<why>}, which the caller reads as “no link”. The present position, the route
 * and the search history are not part of the answer.
 *
 * <h3>Threads</h3>
 * {@code call()} arrives on a binder thread; activities and fragments are read on the main thread.
 * The work is posted there and the binder thread waits at most {@link #TIMEOUT_MS} ms, then answers
 * {@code ERROR:busy} rather than hold the caller.
 */
public final class ChizuScreenState {

	static final String METHOD = "screen_state";

	private static final String KEY_RESULT = "result";
	private static final String KEY_KIND = "kind";
	private static final String KEY_URL = "url";
	private static final String KEY_TITLE = "title";
	private static final long TIMEOUT_MS = 250;

	private ChizuScreenState() {
	}

	/** Runs on the binder thread. */
	@NonNull
	static Bundle call(@NonNull OsmandApplication app) {
		AtomicReference<Bundle> answer = new AtomicReference<>();
		CountDownLatch done = new CountDownLatch(1);
		new Handler(Looper.getMainLooper()).post(() -> {
			try {
				answer.set(read(app));
			} catch (Throwable e) {
				answer.set(error(e.getClass().getSimpleName()));
			}
			done.countDown();
		});
		try {
			if (!done.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
				return error("busy");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return error("interrupted");
		}
		Bundle bundle = answer.get();
		return bundle != null ? bundle : error("no answer");
	}

	/** Main thread. */
	@NonNull
	private static Bundle read(@NonNull OsmandApplication app) {
		if (app.isApplicationInitializing() || app.getOsmandMap() == null) {
			return error("the app is starting");
		}
		OsmandMapTileView mapView = app.getOsmandMap().getMapView();
		MapActivity activity = mapView != null ? mapView.getMapActivity() : null;
		if (activity == null || !activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
			return error("the map is not on the screen");
		}
		if (activity.getDashboard() != null && activity.getDashboard().isVisible()) {
			return error("the dashboard covers the map");
		}
		DrawerLayout drawer = activity.findViewById(R.id.drawer_layout);
		if (drawer != null && drawer.isDrawerOpen(GravityCompat.START)) {
			return error("the menu covers the map");
		}
		for (Fragment fragment : activity.getSupportFragmentManager().getFragments()) {
			if (fragment == null || !fragment.isVisible() || fragment instanceof DashBaseFragment) {
				continue;
			}
			if (!leavesMapInView(fragment)) {
				return error("another screen covers the map");
			}
		}

		LatLon place = null;
		String title = "";
		MapContextMenu menu = activity.getContextMenu();
		if (menu != null && menu.isActive() && menu.isVisible() && menu.getLatLon() != null) {
			place = menu.getLatLon();
			String shown = menu.hasValidTitle() ? menu.getTitleStr() : null;
			title = shown != null ? shown.trim() : "";
		}
		RotatedTileBox box = mapView.getRotatedTileBox();
		if (place == null) {
			// the middle of what is seen — in 3D and while navigating that is not the map's own location
			place = NativeUtilities.getLatLonFromElevatedPixel(mapView.getMapRenderer(), box,
					box.getPixWidth() / 2, box.getPixHeight() / 2);
		}
		if (place == null) {
			return error("no place");
		}
		double lat = place.getLatitude();
		double lon = MapUtils.checkLongitude(place.getLongitude());
		if (Double.isNaN(lat) || Double.isNaN(lon) || lat < -90 || lat > 90) {
			return error("no place");
		}
		// OsmAnd reads the zoom of a link as a whole number: the nearest one to what is shown
		int zoom = Math.round(mapView.getZoom() + mapView.getZoomFloatPart());
		zoom = Math.max(1, Math.min(22, zoom));

		Bundle bundle = new Bundle();
		bundle.putString(KEY_RESULT, "OK");
		bundle.putString(KEY_KIND, "place");
		bundle.putString(KEY_URL, url(lat, lon, zoom));
		bundle.putString(KEY_TITLE, title);
		return bundle;
	}

	/** Locale.US: the decimal point is a point on every phone. */
	@NonNull
	static String url(double lat, double lon, int zoom) {
		return String.format(Locale.US, "geo:%.6f,%.6f?z=%d", lat, lon, zoom);
	}

	/**
	 * A panel that lies on the map and leaves it in view: the menu of a point, the list of several
	 * points under a tap, and the panels that slide up from the bottom (route, track). Every other
	 * visible fragment — settings, lists, dialogs, bottom sheets — counts as covering the map.
	 */
	private static boolean leavesMapInView(@NonNull Fragment fragment) {
		if (fragment instanceof DialogFragment) {
			return false;
		}
		return fragment instanceof MapContextMenuFragment
				|| fragment instanceof MapMultiSelectionMenuFragment
				|| fragment instanceof ContextMenuFragment;
	}

	@NonNull
	private static Bundle error(@NonNull String why) {
		Bundle bundle = new Bundle();
		bundle.putString(KEY_RESULT, "ERROR:" + why);
		return bundle;
	}

	// --- opening such a link ---

	private static volatile boolean exactZoomToShow;

	/**
	 * A {@code geo:} link that names its zoom is shown at that zoom. Stock OsmAnd reads the zoom and
	 * then opens the place at the last zoom of the map, and zooms out by up to two steps more to keep
	 * the former middle in view. Set by GeoIntentActivity, taken once by MapActivity.
	 */
	public static void setExactZoomToShow(boolean exact) {
		exactZoomToShow = exact;
	}

	public static boolean takeExactZoomToShow() {
		boolean exact = exactZoomToShow;
		exactZoomToShow = false;
		return exact;
	}
}
