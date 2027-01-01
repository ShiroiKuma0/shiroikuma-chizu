package net.osmand.plus.chizu;

import android.app.KeyguardManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;

import net.osmand.plus.OsmandApplication;
import net.osmand.plus.R;
import net.osmand.plus.activities.MapActivity;
import net.osmand.plus.activities.RestartActivity;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * shiroikuma fork: shared-folder storage support.
 *
 * The fork declares MANAGE_EXTERNAL_STORAGE (like the stock OsmAnd build) so Main storage
 * can point at a shared folder such as /storage/emulated/0/〇/[60] 地図. When that access
 * hasn't been granted yet, a directory write test fails — instead of a dead-end toast we
 * send the user straight to the system "All files access" toggle for this app.
 */
public class ChizuStorage {

	private ChizuStorage() {
	}

	/** True when full shared-storage access is already granted (or not needed pre-R). */
	public static boolean hasAllFilesAccess() {
		return Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager();
	}

	/**
	 * True when Main storage is a folder <b>outside this app's own directories</b> — a shared one
	 * on the SD card, such as {@code /storage/emulated/0/〇/[60] 地図}.
	 *
	 * <p>This is the distinction the backup turns on. A folder like that is not this app's data: it
	 * is 白い熊's, it lives in a tree that is already carried between phones by other means, and
	 * this app merely points into it. What belongs in a 地図 backup then is the pointers — the
	 * settings, {@code selected_gpx}, the favourites — and not four gigabytes of tiles and maps that
	 * are sitting in that folder on the other phone already.
	 *
	 * <p>When Main storage <i>is</i> one of this app's private directories, none of that holds: the
	 * files are the app's own, nothing else backs them up, and they belong in the archive.
	 */
	public static boolean isStorageFolderShared(@NonNull OsmandApplication app) {
		try {
			File inUse = app.getAppPath(null);
			if (inUse == null) {
				return false;
			}
			String path = inUse.getCanonicalPath();
			for (File root : privateRoots(app)) {
				if (root == null) {
					continue;
				}
				String prefix = root.getCanonicalPath();
				if (path.equals(prefix) || path.startsWith(prefix + File.separator)) {
					return false;
				}
			}
			return true;
		} catch (Exception e) {
			// unknown means "treat it as the app's own", which keeps the old, fuller archive
			return false;
		}
	}

	/**
	 * Every directory the platform gives this app to itself.
	 *
	 * <p>Asked of the <b>path in use</b> rather than of the configured storage type, because those
	 * two disagree in exactly the case that matters. With Main storage set to a shared folder the
	 * type says SPECIFIED, but if All-files access is missing the app has already fallen back to a
	 * private directory and is genuinely working there — those files are then the only copy it can
	 * see, nothing else is preserving them, and they belong in a backup after all. Reading the type
	 * would have called them external and dropped them. 白い熊's rule, 2026-09-08: it depends on
	 * where the resources are <i>now</i>.
	 */
	@NonNull
	private static List<File> privateRoots(@NonNull OsmandApplication app) {
		List<File> roots = new ArrayList<>();
		roots.add(app.getFilesDir());
		roots.add(app.getCacheDir());
		Collections.addAll(roots, app.getExternalFilesDirs(null));
		Collections.addAll(roots, app.getObbDirs());
		try {
			roots.add(app.getSettings().getInternalAppPath());
		} catch (Exception ignored) {
			// one root we cannot ask for is not a reason to misjudge the rest
		}
		return roots;
	}

	/**
	 * The configured Main storage folder that this app is <b>not actually using</b>, or null when
	 * the two agree.
	 *
	 * <p>This is the silent failure behind a restore that looks complete and shows nothing. 白い熊's
	 * Main storage is a shared folder — {@code /storage/emulated/0/〇/[60] 地図} — which needs
	 * All-files access. Without it {@link OsmandApplication#onCreate} finds the folder unwritable
	 * and quietly swaps in a fallback, so the app keeps working against a <i>different</i>
	 * directory while the settings still name the configured one. Everything then lands in the
	 * wrong place: a restore writes a second copy of the whole tree into the fallback, and
	 * {@code selected_gpx} — which names every visible track by absolute path inside the configured
	 * folder — resolves to nothing. Measured on 白い熊's new phone, 2026-09-08: 6 GB duplicated,
	 * six tracks restored, none drawn.
	 *
	 * <p>{@link OsmandApplication#getAppPath} answers where writes actually go;
	 * {@code settings.getExternalStorageDirectory()} answers where they were configured to go.
	 * When those differ, the app is running on the fallback.
	 */
	@Nullable
	public static File unreachableStorageFolder(@NonNull OsmandApplication app) {
		try {
			File configured = app.getSettings().getExternalStorageDirectory();
			File inUse = app.getAppPath(null);
			if (configured == null || inUse == null) {
				return null;
			}
			return configured.getAbsolutePath().equals(inUse.getAbsolutePath()) ? null : configured;
		} catch (Exception e) {
			// a storage question we cannot answer is not a reason to block anything
			return null;
		}
	}

	/**
	 * When full storage access is missing on Android 11+, opens the All-files-access
	 * system toggle for this app. Returns true when the user was redirected there.
	 */
	public static boolean requestAllFilesAccessIfNeeded(@NonNull Context context) {
		if (hasAllFilesAccess()) {
			return false;
		}
		try {
			Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
					Uri.parse("package:" + context.getPackageName()));
			intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			context.startActivity(intent);
		} catch (ActivityNotFoundException e) {
			try {
				Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
				intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				context.startActivity(intent);
			} catch (ActivityNotFoundException ignored) {
				return false;
			}
		}
		return true;
	}

	private static final long LOOK_AGAIN_MS = 500;

	private static final Handler HANDLER = new Handler(Looper.getMainLooper());

	/** Answered at this start: not asked again before the next one. */
	private static boolean answered;
	/** On the way to Android's page and back. */
	private static boolean sentToGrant;
	private static WeakReference<AlertDialog> shown = new WeakReference<>(null);

	/** The map screen is made anew, not brought back after a turn of the phone. */
	public static void onNewStart() {
		answered = false;
		sentToGrant = false;
	}

	/**
	 * 白い熊 地図 5.6.0+019: access to all files is checked at every start by hand, and asked for
	 * right there when it is missing (白い熊, 2026-12-31, for all apps). Called on every resume of
	 * the map screen, so never for the car's.
	 *
	 * <p><b>Why on start.</b> The grant is per-install: it is a special app-op, not a runtime
	 * permission, so neither a backup nor the sister-app restore contract can carry it. A freshly
	 * installed 地図 therefore comes up configured for a directory it may not open, falls back to
	 * another one and looks healthy, with every track restored and none of them drawn.
	 *
	 * <p>The dialog waits for a first-run page, another dialog or permission request, a call and
	 * the lock screen, and it does not come when another app opened this one.
	 */
	public static void askForStorageAccessOnStart(@NonNull MapActivity activity) {
		HANDLER.removeCallbacksAndMessages(null);
		if (hasAllFilesAccess()) {
			AlertDialog open = shown.get();
			if (open != null && open.isShowing()) {
				open.dismiss();
			}
			if (sentToGrant && unreachableStorageFolder(activity.getApp()) != null) {
				// The directory in use is chosen when the app starts.
				RestartActivity.doRestart(activity, activity.getString(R.string.storage_permission_restart_is_required));
			}
			sentToGrant = false;
			return;
		}
		sentToGrant = false;
		if (!answered) {
			askWhenFree(activity);
		}
	}

	private static void askWhenFree(@NonNull MapActivity activity) {
		HANDLER.postDelayed(() -> {
			if (answered || hasAllFilesAccess() || activity.isFinishing() || activity.isDestroyed()
					|| !activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
					|| !isStartedByHand(activity.getIntent())) {
				return; // the next resume looks again
			}
			if (isFree(activity)) {
				showRequest(activity);
			} else {
				askWhenFree(activity);
			}
		}, LOOK_AGAIN_MS);
	}

	private static boolean isStartedByHand(@Nullable Intent intent) {
		return intent != null && Intent.ACTION_MAIN.equals(intent.getAction())
				&& (intent.hasCategory(Intent.CATEGORY_LAUNCHER)
				|| intent.hasCategory("android.intent.category.MULTIWINDOW_LAUNCHER"));
	}

	/** Any other dialog, a permission request included, takes the focus of the window. */
	private static boolean isFree(@NonNull MapActivity activity) {
		KeyguardManager keyguard = (KeyguardManager) activity.getSystemService(Context.KEYGUARD_SERVICE);
		AudioManager audio = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
		int mode = audio != null ? audio.getMode() : AudioManager.MODE_NORMAL;
		return activity.hasWindowFocus()
				&& !activity.getFragmentsHelper().isFirstScreenShowing()
				&& (keyguard == null || !keyguard.isKeyguardLocked())
				&& mode != AudioManager.MODE_RINGTONE && mode != AudioManager.MODE_IN_CALL
				&& mode != AudioManager.MODE_IN_COMMUNICATION;
	}

	private static void showRequest(@NonNull MapActivity activity) {
		AlertDialog dialog = new AlertDialog.Builder(activity)
				.setTitle(R.string.chizu_files_access)
				.setMessage(R.string.chizu_files_ask_message)
				.setPositiveButton(R.string.chizu_files_ask_grant, (d, which) -> {
					answered = true;
					sentToGrant = requestAllFilesAccessIfNeeded(activity);
				})
				.setNegativeButton(R.string.chizu_files_ask_not_now, (d, which) -> answered = true)
				.setOnCancelListener(d -> answered = true)
				.show();
		ChizuPills.styleDialog(dialog);
		shown = new WeakReference<>(dialog);
	}
}
