package net.osmand.plus.chizu;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import net.osmand.plus.R;
import net.osmand.plus.base.BaseFullScreenDialogFragment;
import net.osmand.plus.utils.AndroidUtils;

/**
 * 白い熊 地図 5.6.0+016: the UI page over a list that is itself a full-screen dialog (the search, the track
 * and favourites search, the star map). As a plain fragment of the activity it would open behind that list.
 */
public class ChizuUiDialog extends BaseFullScreenDialogFragment {

	private static final String TAG = ChizuUiDialog.class.getSimpleName();

	@Nullable
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
		updateNightMode();
		FrameLayout holder = new FrameLayout(requireContext());
		holder.setId(R.id.chizu_ui_dialog_holder);
		return holder;
	}

	@Override
	public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
		super.onViewCreated(view, state);
		if (state == null) {
			getChildFragmentManager().beginTransaction().replace(R.id.chizu_ui_dialog_holder, new ChizuUiFragment()).commit();
		}
	}

	public static void show(@NonNull FragmentActivity activity) {
		FragmentManager manager = activity.getSupportFragmentManager();
		if (AndroidUtils.isFragmentCanBeAdded(manager, TAG)) {
			new ChizuUiDialog().show(manager, TAG);
		}
	}
}
