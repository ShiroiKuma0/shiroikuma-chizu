package net.osmand.plus.chizu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.ColorUtils;

import net.osmand.plus.R;

import java.util.Locale;

/**
 * 白い熊 地図 +090: the black-yellow menu rule (白い熊, 2026-11-15, settled in the FairEmail fork; the
 * black-yellow-theme skill, “Menus”). Every popup menu of the app — its own dropdowns
 * ({@code OsmAndDropdownMenu.kt}, 59 call sites), AppCompat's popup menus and the toolbar overflow
 * ({@link ChizuPillMenuItemView}), and the position pill's menu ({@link ChizuWifiTeach}) — shows which lines
 * can be pressed: an action row is an outlined pill as wide as the menu with its icon at the left and a ›
 * when it opens something; a destructive one lends its red to frame, icon and label; a row that toggles
 * stays plain with the outlined switch; dividers are a clear darker-accent line.
 * <p>
 * Here: the colours those share, what a row is by its title (menu items carry no flags for it), and the
 * outlined switch — a round outline with a solid dot, right and accent when on, left and a darker,
 * opaque accent when off, never filled.
 */
public final class ChizuMenuPills {

	public static final int DISABLED_ALPHA = 97; // 38 %
	public static final int PILL_MARGIN_DP = 3;
	public static final int TOGGLE_HEIGHT_DP = 36;

	private ChizuMenuPills() {
	}

	@ColorInt
	public static int accent(@NonNull Context c) {
		return ChizuRoles.color(c, "menu_text");
	}

	@ColorInt
	public static int frame(@NonNull Context c) {
		return ChizuRoles.color(c, "menu_frame");
	}

	@ColorInt
	public static int background(@NonNull Context c) {
		return ChizuRoles.color(c, "menu_ground");
	}

	/** The warning role: what deletes. */
	@ColorInt
	public static int warning(@NonNull Context c) {
		return ChizuTheme.getColor(c, ChizuTheme.Slot.MENU_DELETE);
	}

	/** A group divider: by default 70 % of the way from the background to the accent, opaque. */
	@ColorInt
	public static int divider(@NonNull Context c) {
		return ChizuRoles.color(c, "menu_line");
	}

	/** A switch that is off: 55 % of the way from the background to the text, opaque — darker, not faded. */
	@ColorInt
	public static int switchOff(@NonNull Context c) {
		if (ChizuTheme.isOverridden(c, ChizuTheme.Slot.SWITCH_OFF)) {
			return ChizuTheme.getColor(c, ChizuTheme.Slot.SWITCH_OFF);
		}
		return ColorUtils.blendARGB(background(c), ChizuTheme.getColor(c, ChizuTheme.Slot.TEXT), 0.55f);
	}

	private static boolean says(@NonNull Context c, @Nullable CharSequence title, int... stringIds) {
		if (title == null) {
			return false;
		}
		String t = title.toString().toLowerCase(Locale.ROOT);
		for (int id : stringIds) {
			try {
				String word = c.getString(id).toLowerCase(Locale.ROOT);
				if (!word.isEmpty() && t.contains(word)) {
					return true;
				}
			} catch (Exception e) {
				// a string this build lacks
			}
		}
		return false;
	}

	/** The row deletes or removes something. */
	public static boolean isDestructive(@NonNull Context c, @Nullable CharSequence title) {
		return says(c, title, R.string.shared_string_delete, R.string.shared_string_remove, R.string.shared_string_delete_all);
	}

	/** The row opens a dialog, a picker or a screen: its title ends in an ellipsis. */
	public static boolean opens(@NonNull Context c, @Nullable CharSequence title) {
		if (title == null) {
			return false;
		}
		String t = title.toString().trim();
		if (t.endsWith("…") || t.endsWith("...")) {
			return true;
		}
		for (int id : OPENS) {
			if (t.equals(c.getString(id))) {
				return true;
			}
		}
		return false;
	}

	/** 5.6.0+014: menu rows that lead to a screen, a dialog or another app although their titles do not say so. */
	private static final int[] OPENS = {R.string.shared_string_rename, R.string.shared_string_edit,
			R.string.shared_string_move, R.string.shared_string_share, R.string.shared_string_export,
			R.string.shared_string_import, R.string.shared_string_settings, R.string.shared_string_details,
			R.string.shared_string_help, R.string.shared_string_open, R.string.shared_string_appearance,
			R.string.change_appearance, R.string.shared_string_show_on_map, R.string.show_track_on_map,
			R.string.analyze_on_map, R.string.add_new_folder, R.string.add_smart_folder, R.string.add_online_source,
			R.string.add_to_track, R.string.copy_from_other_profile, R.string.copy_from, R.string.sort_subfolders,
			R.string.organize_by, R.string.open_in_browser, R.string.gallery_open_in, R.string.edit_filter,
			R.string.info_button, R.string.poi_context_menu_modify, R.string.poi_context_menu_modify_osm_change,
			R.string.context_menu_item_open_note, R.string.context_menu_item_modify_note,
			R.string.context_menu_item_create_poi, R.string.send_logcat_log, R.string.send_crash_log,
			R.string.share_link, R.string.share_as_file, R.string.route_parameters_info, R.string.astro_go_to_map};

	/** What a row does, told by the words of its title: menu items and list rows carry no flag for it. */
	@NonNull
	private static ChizuRowIcons.Role role(@NonNull Context c, @Nullable CharSequence title) {
		if (isDestructive(c, title)) {
			return ChizuRowIcons.Role.DELETE;
		}
		if (says(c, title, R.string.shared_string_share, R.string.shared_string_export, R.string.shared_string_copy,
				R.string.shared_string_save, R.string.shared_string_download, R.string.shared_string_import,
				R.string.upload_local_versions, R.string.download_cloud_versions)) {
			return ChizuRowIcons.Role.SHARE;
		}
		if (says(c, title, R.string.shared_string_reset, R.string.shared_string_refresh, R.string.shared_string_update,
				R.string.shared_string_restore, R.string.shared_string_undo, R.string.shared_string_reload)) {
			return ChizuRowIcons.Role.CONNECT;
		}
		if (says(c, title, R.string.shared_string_send, R.string.send_report)) {
			return ChizuRowIcons.Role.MESSAGE;
		}
		if (says(c, title, R.string.shared_string_hide, R.string.shared_string_disable)) {
			return ChizuRowIcons.Role.BLOCK;
		}
		return ChizuRowIcons.Role.VIEW;
	}

	/** The icon's colour by what the row does; the accent for what opens, shows or sets. */
	@ColorInt
	public static int iconColor(@NonNull Context c, @Nullable CharSequence title, boolean destructive) {
		ChizuRowIcons.Role role = destructive ? ChizuRowIcons.Role.DELETE : role(c, title);
		if (role == ChizuRowIcons.Role.VIEW || role == ChizuRowIcons.Role.DELETE && !destructive) {
			return ChizuRoles.color(c, "menu_view");
		}
		return role.color(c);
	}

	/**
	 * 5.6.0+014: a row's icon in a drawer, a list of actions or a bottom sheet, in the colour of what the row
	 * does. A row that merely opens, shows or sets keeps the colour its screen gave it.
	 */
	@Nullable
	public static Drawable byRole(@NonNull Context c, @Nullable Drawable icon, @Nullable CharSequence title) {
		ChizuRowIcons.Role role = icon == null ? ChizuRowIcons.Role.VIEW : role(c, title);
		if (role == ChizuRowIcons.Role.VIEW) {
			return icon;
		}
		Drawable own = icon.getConstantState() == null ? icon.mutate() : icon.getConstantState().newDrawable(c.getResources()).mutate();
		own.setColorFilter(null);
		own.setTint(role.color(c));
		return own;
	}

	/** An action row without an icon gets the one of what it does; rows that merely choose keep none. */
	public static void fillIcons(@NonNull Context c, @NonNull android.view.Menu menu) {
		for (int i = 0; i < menu.size(); i++) {
			android.view.MenuItem item = menu.getItem(i);
			if (item.getIcon() != null || item.isCheckable()) {
				continue;
			}
			switch (role(c, item.getTitle())) {
				case DELETE:
					item.setIcon(R.drawable.ic_action_delete_dark);
					break;
				case SHARE:
					item.setIcon(R.drawable.ic_action_export);
					break;
				case CONNECT:
					item.setIcon(R.drawable.ic_action_reset);
					break;
				case BLOCK:
					item.setIcon(R.drawable.ic_action_hide);
					break;
				default:
					if (opens(c, item.getTitle())) {
						item.setIcon(R.drawable.ic_action_settings);
					}
			}
		}
	}

	/**
	 * How far a menu has to be moved up so that it uses the whole height of the screen before it scrolls: a
	 * stock popup is given only the larger of the room above and the room below its anchor.
	 */
	public static int missingBelow(@NonNull android.view.View anchor, @NonNull android.view.Menu menu) {
		float d = anchor.getResources().getDisplayMetrics().density;
		int row = Math.round((48 + 2 * PILL_MARGIN_DP) * d);
		int needed = Math.round(16 * d);
		for (int i = 0; i < menu.size(); i++) {
			if (menu.getItem(i).isVisible()) {
				needed += menu.getItem(i).isCheckable() ? Math.round(TOGGLE_HEIGHT_DP * d) : row;
			}
		}
		Rect screen = new Rect();
		anchor.getWindowVisibleDisplayFrame(screen);
		int[] at = new int[2];
		anchor.getLocationOnScreen(at);
		int below = screen.bottom - at[1] - anchor.getHeight();
		int above = at[1] - screen.top;
		if (needed <= Math.max(below, above)) {
			return 0;
		}
		return Math.min(needed, screen.height()) - below;
	}

	/** Shows an AppCompat popup menu with its icons, and with the whole height of the screen at its disposal. */
	public static void show(@NonNull androidx.appcompat.widget.PopupMenu popup, @NonNull android.view.View anchor) {
		androidx.appcompat.widget.ChizuPopupBridge.show(popup, anchor);
	}

	/** The outlined switch as a drawable; it follows {@code state_checked}. */
	public static final class SwitchDrawable extends Drawable {
		private final int on, off, width, height;
		private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RectF rect = new RectF();
		private boolean checked;

		public SwitchDrawable(@ColorInt int on, @ColorInt int off, int width, int height, int strokeWidth) {
			this.on = on;
			this.off = off;
			this.width = width;
			this.height = height;
			stroke.setStyle(Paint.Style.STROKE);
			stroke.setStrokeWidth(strokeWidth);
			fill.setStyle(Paint.Style.FILL);
		}

		@Override
		public void draw(@NonNull Canvas canvas) {
			Rect b = getBounds();
			// drawn at its own size, centred, whatever bounds the host gives it
			float w = Math.min(width, b.width());
			float h = Math.min(height, b.height());
			float left = b.exactCenterX() - w / 2f;
			float top = b.exactCenterY() - h / 2f;
			int color = checked ? on : off;
			float inset = stroke.getStrokeWidth() / 2f;
			rect.set(left + inset, top + inset, left + w - inset, top + h - inset);
			stroke.setColor(color);
			canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, stroke);
			fill.setColor(color);
			float cx = checked ? left + w - h / 2f : left + h / 2f;
			canvas.drawCircle(cx, top + h / 2f, h * 0.23f, fill);
		}

		@Override
		public boolean isStateful() {
			return true;
		}

		@Override
		protected boolean onStateChange(@NonNull int[] state) {
			boolean c = false;
			for (int s : state) {
				if (s == android.R.attr.state_checked) {
					c = true;
					break;
				}
			}
			if (c == checked) {
				return false;
			}
			checked = c;
			invalidateSelf();
			return true;
		}

		@Override
		public int getIntrinsicWidth() {
			return width;
		}

		@Override
		public int getIntrinsicHeight() {
			return height;
		}

		@Override
		public void setAlpha(int alpha) {
		}

		@Override
		public void setColorFilter(@Nullable ColorFilter colorFilter) {
		}

		@Override
		public int getOpacity() {
			return PixelFormat.TRANSLUCENT;
		}
	}

	/** The theme's switch for the fork's own pages and menus; {@code small} is the menu size. */
	@NonNull
	public static SwitchCompat newSwitch(@NonNull Context c, boolean small) {
		SwitchCompat toggle = new ChizuSwitch(c, null);
		if (small) {
			dressSwitch(toggle, true);
		}
		return toggle;
	}

	/**
	 * Makes a switch the outlined pill with its dot: the track is the whole drawing and the thumb is nothing,
	 * so it is never filled. 44 × 24 dp when {@code small}, else 52 × 28 dp.
	 */
	static void dressSwitch(@NonNull SwitchCompat toggle, boolean small) {
		Context c = toggle.getContext();
		float d = c.getResources().getDisplayMetrics().density;
		int w = Math.round((small ? 44 : 52) * d);
		int h = Math.round((small ? 24 : 28) * d);
		toggle.setThumbDrawable(new ColorDrawable(Color.TRANSPARENT) {
			@Override
			public int getIntrinsicWidth() {
				return w / 2;
			}

			@Override
			public int getIntrinsicHeight() {
				return h;
			}
		});
		toggle.setTrackDrawable(new SwitchDrawable(ChizuRoles.color(c, "switch_on"), switchOff(c), w, h, Math.round(2 * d)));
		toggle.setSwitchMinWidth(w);
		toggle.setMinHeight(0);
		toggle.setMinimumHeight(0);
		toggle.setBackground(null);
	}
}
