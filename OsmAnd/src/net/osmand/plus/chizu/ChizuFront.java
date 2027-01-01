package net.osmand.plus.chizu;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import net.osmand.PlatformUtil;
import net.osmand.plus.R;

import java.lang.ref.WeakReference;

/**
 * 白い熊 地図 5.6.0+014: what the fork needs to know of the screens in front — which activity it is, for a
 * share started from the application, and every icon that carries a tooltip. The platform draws a tooltip
 * from theme attributes an app cannot set, a grey box under yellow text; here its text goes to a small
 * popup in our own colours. A window is looked through again after every layout pass, for views come and go.
 */
public final class ChizuFront implements Application.ActivityLifecycleCallbacks {

	private static final long HINT_MS = 2500;
	private static WeakReference<Activity> front = new WeakReference<>(null);

	private ChizuFront() {
	}

	public static void install(@NonNull Application app) {
		app.registerActivityLifecycleCallbacks(new ChizuFront());
	}

	@Nullable
	static Activity activity() {
		Activity a = front.get();
		return a == null || a.isFinishing() || a.isDestroyed() ? null : a;
	}

	@Override
	public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {
		if (activity instanceof FragmentActivity) {
			((FragmentActivity) activity).getSupportFragmentManager().registerFragmentLifecycleCallbacks(
					new FragmentManager.FragmentLifecycleCallbacks() {
						@Override
						public void onFragmentStarted(@NonNull FragmentManager manager, @NonNull Fragment fragment) {
							Dialog dialog = fragment instanceof DialogFragment ? ((DialogFragment) fragment).getDialog() : null;
							if (dialog != null) {
								watch(dialog.getWindow());
							}
						}
					}, true);
		}
	}

	@Override
	public void onActivityStarted(@NonNull Activity activity) {
		watch(activity.getWindow());
	}

	@Override
	public void onActivityResumed(@NonNull Activity activity) {
		front = new WeakReference<>(activity);
	}

	@Override
	public void onActivityPaused(@NonNull Activity activity) {
	}

	@Override
	public void onActivityStopped(@NonNull Activity activity) {
	}

	@Override
	public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {
	}

	@Override
	public void onActivityDestroyed(@NonNull Activity activity) {
	}

	private static void watch(@Nullable Window window) {
		if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
			return;
		}
		View decor = window.getDecorView();
		if (decor.getTag(R.id.chizu_hint_text) == null) {
			decor.setTag(R.id.chizu_hint_text, "");
			decor.getViewTreeObserver().addOnGlobalLayoutListener(() -> adopt(decor));
		}
	}

	private static void adopt(@NonNull View view) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			CharSequence text = view.getTooltipText();
			if (text != null) {
				boolean ours = view.getTag(R.id.chizu_hint_text) != null;
				view.setTooltipText(null);
				// a view with a long press of its own keeps it, and simply has no hint
				if (ours || Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !view.hasOnLongClickListeners()) {
					view.setTag(R.id.chizu_hint_text, text);
					if (!ours) {
						view.setOnLongClickListener(v -> {
							show(v, (CharSequence) v.getTag(R.id.chizu_hint_text));
							return true;
						});
					}
				}
			}
		}
		if (view instanceof ViewGroup) {
			for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
				adopt(((ViewGroup) view).getChildAt(i));
			}
		}
	}

	private static void show(@NonNull View anchor, @NonNull CharSequence text) {
		float d = anchor.getResources().getDisplayMetrics().density;
		TextView hint = new TextView(anchor.getContext());
		hint.setText(text);
		hint.setMaxLines(1);
		hint.setTextSize(14);
		hint.setTextColor(ChizuRoles.color(anchor.getContext(), "hint_text"));
		hint.setPadding(Math.round(12 * d), Math.round(6 * d), Math.round(12 * d), Math.round(6 * d));
		GradientDrawable box = new GradientDrawable();
		box.setCornerRadius(8 * d);
		box.setColor(ChizuRoles.color(anchor.getContext(), "hint_ground"));
		box.setStroke(Math.max(1, Math.round(ChizuPills.REGULAR_DP * d)), ChizuRoles.color(anchor.getContext(), "hint_frame"));
		hint.setBackground(box);
		hint.measure(0, 0);
		PopupWindow popup = new PopupWindow(hint, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		popup.setTouchable(false);
		popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
		try {
			popup.showAsDropDown(anchor, (anchor.getWidth() - hint.getMeasuredWidth()) / 2, Math.round(4 * d));
		} catch (RuntimeException e) {
			PlatformUtil.getLog(ChizuFront.class).warn("a hint could not be shown", e); // its window has just gone
			return;
		}
		anchor.postDelayed(() -> {
			if (anchor.isAttachedToWindow() && popup.isShowing()) {
				popup.dismiss();
			}
		}, HINT_MS);
	}
}
