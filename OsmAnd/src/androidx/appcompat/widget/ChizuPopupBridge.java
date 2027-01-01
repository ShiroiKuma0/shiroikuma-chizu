package androidx.appcompat.widget;

import net.osmand.plus.chizu.ChizuMenuPills;

/**
 * 白い熊 地図 5.6.0+014: in AppCompat's package because {@link PopupMenu} keeps its helper, the one thing that
 * takes an offset and shows icons, to its own package.
 */
public final class ChizuPopupBridge {

	private ChizuPopupBridge() {
	}

	public static void show(PopupMenu popup, android.view.View anchor) {
		ChizuMenuPills.fillIcons(anchor.getContext(), popup.getMenu());
		popup.setForceShowIcon(true);
		int up = ChizuMenuPills.missingBelow(anchor, popup.getMenu());
		if (up > 0) {
			popup.mPopup.show(0, -up);
		} else {
			popup.show();
		}
	}
}
