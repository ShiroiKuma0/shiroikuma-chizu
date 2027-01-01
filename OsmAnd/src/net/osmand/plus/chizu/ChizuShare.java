package net.osmand.plus.chizu;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;


import java.io.File;
import java.io.IOException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.osmand.plus.OsmandApplication;
import net.osmand.plus.R;


/**
 * 白い熊 地図 5.6.0+014: the share dialog in place of the system's sheet (black-yellow skill, “Share dialog”),
 * after 白い熊 記事's: every app that takes what is shared, as an outlined pill with its own icon, in two
 * columns where the screen is wide. A pill is held and moved to its place, and the order is kept for every
 * later share; held and let go, it shows its menu. Every share of the app comes here through
 * {@code AndroidUtils.startActivityIfSafe}.
 */
public final class ChizuShare {
	private static final class Target {
		final ComponentName component;     // null for a direct target
		final ChizuSharePill pill;         // as it is by itself
		final ChizuShareLinks.Edit edit;   // what was changed on it
		final String key;
		Target(ComponentName component, ChizuSharePill pill, ChizuShareLinks.Edit edit) {
			this.component = component;
			this.pill = pill;
			this.edit = edit;
			this.key = pill.getKey();
		}
	}

	private final Activity mActivity;
	private final Intent mSend;
	private final CharSequence mTitle;
	private final List<Target> mTargets;
	private final int mColumns;
	private final Adapter mAdapter = new Adapter();
	private static final int FRAME = 2;   // dp, the dialog's own frame
	private RecyclerView mList;
	private AlertDialog mDialog;

	/**
	 * Takes a share from the system: true when our dialog has it.
	 *
	 * @param intent what is about to be started: an ACTION_SEND, ACTION_SEND_MULTIPLE or a mail with a text or file, or a chooser around one
	 */
	public static boolean takes(@NonNull Context context, @NonNull Intent intent) {
		Intent send = intent;
		CharSequence title = null;
		if (Intent.ACTION_CHOOSER.equals(intent.getAction())) {
			send = intent.getParcelableExtra(Intent.EXTRA_INTENT);
			title = intent.getCharSequenceExtra(Intent.EXTRA_TITLE);
		}
		if (send == null || send.getComponent() != null || send.getPackage() != null
				|| isMail(send) && isEmpty(send) // nothing to share: the mail app opens at once
				|| !isMail(send) && !Intent.ACTION_SEND.equals(send.getAction()) && !Intent.ACTION_SEND_MULTIPLE.equals(send.getAction()))
			return false;
		final Activity of = activityOf(context), activity = of == null ? ChizuFront.activity() : of;
		if (activity == null)
			return false;
		show(activity, send, title, null);
		return true;
	}

	/** @param intent as in {@link #takes} */
	static void show(@NonNull Activity activity, @NonNull Intent intent) {
		if (!takes(activity, intent))
			activity.startActivity(intent);
	}

	private static void show(Activity activity, Intent send, CharSequence title, Runnable then) {
		// Names and icons of some thirty apps are read from their packages: not on the drawing thread.
		new Thread(() -> {
			final List<Target> targets = ordered(activity, targets(activity, send));
			activity.runOnUiThread(() -> {
				if (activity.isFinishing() || activity.isDestroyed())
					return;
				new ChizuShare(activity, send, title, targets).open();
				if (then != null)
					then.run();
			});
		}).start();
	}

	private static Activity activityOf(Context c) {
		while (c instanceof ContextWrapper) {
			if (c instanceof Activity)
				return (Activity) c;
			c = ((ContextWrapper) c).getBaseContext();
		}
		return null;
	}

	private ChizuShare(Activity activity, Intent send, CharSequence title, List<Target> targets) {
		mActivity = activity;
		mTitle = title;
		mSend = send;
		mTargets = targets;
		mColumns = activity.getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
	}

	private static List<Target> targets(Context c, Intent send) {
		final PackageManager pm = c.getPackageManager();
		final List<Target> out = new ArrayList<>();
		final List<String> hidden = ChizuShareLinks.hidden(c);
		final Map<String, ChizuShareLinks.Edit> edits = ChizuShareLinks.edits(c);
		for (ResolveInfo info : pm.queryIntentActivities(send, PackageManager.MATCH_DEFAULT_ONLY)) {
			final ComponentName component = new ComponentName(info.activityInfo.packageName, info.activityInfo.name);
			final String key = component.flattenToString();
			if (info.activityInfo.exported && !info.activityInfo.packageName.equals(c.getPackageName()) && !hidden.contains(key))
				out.add(new Target(component, new ChizuSharePill(key, info.loadLabel(pm).toString(), info.loadIcon(pm), null), edits.get(key)));
		}
		// By the name the app has itself: renaming moves nothing.
		final Collator collator = Collator.getInstance();
		Collections.sort(out, (a, b) -> collator.compare(a.pill.getName(), b.pill.getName()));
		if (isEmpty(send))
			return out;
		final List<ChizuShareLinks.Link> links = ChizuShareLinks.all(c);
		for (int i = 0; i < links.size(); i++)
			out.add(i, new Target(null, pillOf(c, links.get(i)), edits.get(links.get(i).key())));
		return out;
	}

	private static ChizuSharePill pillOf(Context c, ChizuShareLinks.Link link) {
		Drawable icon = null;
		try {
			icon = c.getPackageManager().getApplicationIcon(link.app);
		} catch (PackageManager.NameNotFoundException e) {
			// The app is gone; the pill stays, so that it can be removed.
		}
		return new ChizuSharePill(link.key(), link.name, icon, link);
	}

	/** A mail for mail apps only; a selector or the address says so. */
	private static boolean isMail(Intent send) {
		final Intent by = send.getSelector() == null ? send : send.getSelector();
		return Intent.ACTION_SENDTO.equals(by.getAction()) && by.getData() != null && "mailto".equals(by.getData().getScheme());
	}

	// 5.6.0+019: a mail with a fixed receiver has direct targets too. They get its files, or without files its
	// text, never the address; only one that carries neither has none.
	private static boolean isEmpty(Intent send) {
		return !send.hasExtra(Intent.EXTRA_STREAM) && TextUtils.isEmpty(send.getCharSequenceExtra(Intent.EXTRA_TEXT));
	}

	// ---- the order -----------------------------------------------------------------------------

	private static List<String> order(Context c) { return ChizuShareLinks.order(c); }

	// An app without a place, a new one, keeps to the alphabet behind those that have one.
	private static List<Target> ordered(Context c, List<Target> targets) {
		final Map<String, Integer> places = new HashMap<>();
		for (String key : order(c))
			places.put(key, places.size());
		Collections.sort(targets, (a, b) -> Integer.compare(place(places, a), place(places, b)));
		return targets;
	}

	private static int place(Map<String, Integer> places, Target t) {
		final Integer at = places.get(t.key);
		return at == null ? Integer.MAX_VALUE : at;
	}

	// The panel shows only the apps for the kind of thing being shared. Those not on it stay behind
	// the one they used to follow.
	private void keepOrder() {
		final List<String> shown = new ArrayList<>();
		for (Target t : mTargets)
			shown.add(t.key);
		final List<String> merged = new ArrayList<>();
		final Map<String, List<String>> behind = new HashMap<>();
		String last = null;
		for (String key : order(mActivity))
			if (shown.contains(key))
				last = key;
			else if (last == null)
				merged.add(key);
			else {
				if (!behind.containsKey(last))
					behind.put(last, new ArrayList<>());
				behind.get(last).add(key);
			}
		for (String key : shown) {
			merged.add(key);
			if (behind.containsKey(key))
				merged.addAll(behind.get(key));
		}
		ChizuShareLinks.setOrder(mActivity, merged);
	}

	private void move(int from, int to) {
		mTargets.add(to, mTargets.remove(from));
		mAdapter.notifyItemMoved(from, to);
	}

	private void moveAndKeep(int from, int to) {
		move(from, to);
		mList.scrollToPosition(to);
		keepOrder();
	}

	// ---- the panel -----------------------------------------------------------------------------

	private int dp(float v) { return Math.round(v * mActivity.getResources().getDisplayMetrics().density); }

	private int role(String key) { return ChizuRoles.color(mActivity, key); }

	private Drawable icon(int id, int color) {
		final Drawable icon = AppCompatResources.getDrawable(mActivity, id);
		if (icon == null)
			return null;
		final Drawable own = icon.mutate();
		own.setTint(color);
		return own;
	}

	private void toast(int text) { ((OsmandApplication) mActivity.getApplicationContext()).showToastMessage(text); }

	private void open() {
		mList = new RecyclerView(mActivity);
		mList.setLayoutManager(new GridLayoutManager(mActivity, mColumns));
		mList.setAdapter(mAdapter);
		// Below the last line there is room for the button that floats over the list.
		mList.setPadding(dp(13) - dp(FRAME), dp(4), dp(13) - dp(FRAME), dp(46));
		mList.setClipToPadding(false);
		new ItemTouchHelper(new Drag()).attachToRecyclerView(mList);

		final Button cancel = new Button(mActivity);
		cancel.setText(R.string.shared_string_cancel);
		cancel.setTextSize(16);
		ChizuPills.stylePill(cancel, false, false);
		cancel.setBackground(ChizuPills.drawable(mActivity, role("pill_frame"), role("dialog_ground"), false));
		cancel.setPadding(dp(20), dp(6), dp(20), dp(6));
		cancel.setMinHeight(dp(36));
		cancel.setStateListAnimator(null);
		cancel.setOnClickListener(v -> mDialog.dismiss());

		final Fade fade = new Fade(mActivity);
		final ChizuScrollBar bar = new ChizuScrollBar(mActivity, mList, new Scroll(cancel));
		final FrameLayout.LayoutParams barAt = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
		barAt.rightMargin = dp(3);
		barAt.bottomMargin = dp(4);
		final FrameLayout.LayoutParams cancelAt = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.RIGHT);
		cancelAt.rightMargin = dp(16) - dp(FRAME);
		cancelAt.bottomMargin = dp(8) - dp(FRAME);
		final Pane pane = new Pane(mActivity);
		// The frame of the window is drawn behind its contents.
		pane.setPadding(dp(FRAME), 0, dp(FRAME), dp(FRAME));
		pane.addView(mList, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		pane.addView(fade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		pane.addView(bar, barAt);
		pane.addView(cancel, cancelAt);
		final Runnable moved = () -> {
			bar.update();
			fade.invalidate();
		};
		mList.addOnScrollListener(new RecyclerView.OnScrollListener() {
			@Override public void onScrolled(@NonNull RecyclerView list, int dx, int dy) { moved.run(); }
		});
		mList.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> moved.run());

		mDialog = new AlertDialog.Builder(mActivity)
				.setTitle(TextUtils.isEmpty(mTitle) ? mActivity.getString(R.string.shared_string_share) : mTitle)
				.setIcon(icon(R.drawable.ic_action_gshare_dark, role("dialog_title")))
				.setView(pane)
				.show();
		fit();
	}

	/** As tall as the list; what lies over it takes its size from it. */
	private final class Pane extends FrameLayout {
		Pane(Context c) { super(c); }
		@Override
		protected void onMeasure(int wide, int tall) {
			int height = MeasureSpec.getSize(tall);
			if (MeasureSpec.getMode(tall) != MeasureSpec.EXACTLY) {
				measureChildWithMargins(mList, wide, 0, tall, 0);
				height = mList.getMeasuredHeight() + getPaddingTop() + getPaddingBottom();
			}
			super.onMeasure(wide, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
		}
	}

	/** The list comes out of the ground and goes back into it, wherever more of it follows. */
	private final class Fade extends View {
		private final Paint mPaint = new Paint();
		Fade(Context c) { super(c); }
		@Override
		protected void onDraw(Canvas canvas) {
			final int ground = role("dialog_ground");
			final float above = lines(true), below = lines(false), top = dp(48), bottom = dp(80);
			if (above > 0)
				band(canvas, 0, top, ChizuRoles.alpha(ground, Math.min(1, above / top)), ChizuRoles.alpha(ground, 0));
			if (below > 0)
				band(canvas, getHeight() - bottom, getHeight(), ChizuRoles.alpha(ground, 0), ChizuRoles.alpha(ground, Math.min(1, below / bottom)));
		}
		private void band(Canvas canvas, float from, float to, int first, int last) {
			mPaint.setShader(new LinearGradient(0, from, 0, to, first, last, Shader.TileMode.CLAMP));
			canvas.drawRect(0, from, getWidth(), to, mPaint);
		}
	}

	// Pixels of the list above what is shown of it, or below.
	private float lines(boolean above) {
		final View first = mList.getChildCount() == 0 ? null : mList.getChildAt(0);
		final int at = first == null ? -1 : mList.getChildAdapterPosition(first);
		if (at < 0)
			return 0;
		final float line = first.getHeight() + 2 * dp(3);
		final float gone = at / mColumns * line - (first.getTop() - dp(3) - mList.getPaddingTop());
		if (above)
			return mList.canScrollVertically(-1) ? Math.max(0, gone) : 0;
		final float all = (mAdapter.getItemCount() + mColumns - 1) / mColumns * line + mList.getPaddingTop() + mList.getPaddingBottom();
		return mList.canScrollVertically(1) ? Math.max(0, all - mList.getHeight() - gone) : 0;
	}

	private final class Scroll implements ChizuScrollBar.Source {
		private final View mCorner;
		Scroll(View corner) { mCorner = corner; }
		@Override public float part() {
			final float above = lines(true), room = above + lines(false);
			return room <= 0 ? -1 : above / room;
		}
		@Override public void scrollTo(float part) {
			final float above = lines(true), room = above + lines(false);
			mList.scrollBy(0, Math.round(part * room - above));
		}
		// "Add…" is not counted.
		@Override public String count() {
			final int last = ((GridLayoutManager) mList.getLayoutManager()).findLastVisibleItemPosition();
			return last < 0 || part() < 0 ? "" : Math.min(last + 1, mTargets.size()) + "/" + mTargets.size();
		}
		@Override public View corner() { return mCorner; }
	}

	// The window is centred on the whole screen, the status bar included: one that is as tall as
	// the screen lets it be has its top frame beneath that bar. So it stays clear of the higher bar
	// at both ends, and the list scrolls inside.
	private void fit() {
		final Window window = mDialog.getWindow();
		final View screen = mActivity.getWindow().getDecorView();
		final WindowInsets insets = screen.getRootWindowInsets();
		if (window == null || insets == null || screen.getHeight() == 0)
			return;
		final int bar = Math.max(insets.getStableInsetTop(), insets.getStableInsetBottom());
		final int width = Math.min(screen.getWidth() - dp(32), dp(mColumns == 2 ? 620 : 420));
		final View panel = window.getDecorView();
		panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
				View.MeasureSpec.makeMeasureSpec(screen.getHeight() - 2 * (bar + dp(8)), View.MeasureSpec.AT_MOST));
		window.setLayout(width, panel.getMeasuredHeight());
	}

	private void send(Target t) {
		mDialog.dismiss();
		if (t.pill.getLink() != null) {
			sendTo(t.pill.getLink());
			return;
		}
		// A task of its own for the other app, as the system's sheet gives it.
		final Intent intent = new Intent(mSend).setComponent(t.component)
				.addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
		if (intent.hasExtra(Intent.EXTRA_STREAM))
			intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
		try {
			mActivity.startActivity(intent);
		} catch (android.content.ActivityNotFoundException | SecurityException e) {
			toast(R.string.no_activity_for_intent);
		}
	}

	// ---- direct targets ------------------------------------------------------------------------

	private void sendTo(ChizuShareLinks.Link link) {
		final ArrayList<Uri> files = new ArrayList<>();
		final Object stream = mSend.getExtras() == null ? null : mSend.getExtras().get(Intent.EXTRA_STREAM);
		if (stream instanceof Uri)
			files.add((Uri) stream);
		else if (stream instanceof List)
			for (Object o : (List<?>) stream)
				if (o instanceof Uri)
					files.add((Uri) o);
		if (!files.isEmpty()) {
			deliver(link, files, isMail(mSend) || mSend.hasExtra(Intent.EXTRA_EMAIL) ? typeOf(files) : mSend.getType());
			return;
		}
		// A text goes as it is to an app that says it takes one, else as a file.
		final Intent asText = mSend.hasExtra(Intent.EXTRA_TEXT) ? ChizuShareLinks.sendingText(mActivity, link, mSend) : null;
		if (asText != null) {
			start(asText);
			return;
		}
		try {
			final CharSequence text = mSend.getCharSequenceExtra(Intent.EXTRA_TEXT);
			final File out = ChizuShareLinks.textFile(mActivity, mSend.getStringExtra(Intent.EXTRA_SUBJECT), text == null ? "" : text.toString());
			deliver(link, one(out), out.getName().endsWith(".html") ? "text/html" : "text/plain");
		} catch (IOException e) {
			toast(R.string.chizu_share_failed);
		}
	}

	/** The files' own type: that of a mail (message/rfc822) says nothing about what is attached to it. */
	private String typeOf(List<Uri> files) {
		String common = null;
		for (Uri file : files) {
			String type = null;
			try {
				type = mActivity.getContentResolver().getType(file);
			} catch (RuntimeException e) {
				// The provider does not answer: a type we do not know.
			}
			if (type == null || type.indexOf('/') < 0)
				return "*/*";
			if (common == null || common.equals(type))
				common = type;
			else if (common.substring(0, common.indexOf('/')).equals(type.substring(0, type.indexOf('/'))))
				common = type.substring(0, type.indexOf('/')) + "/*";
			else
				return "*/*";
		}
		return common;
	}

	private ArrayList<Uri> one(File file) {
		final ArrayList<Uri> list = new ArrayList<>();
		list.add(ChizuShareLinks.uri(mActivity, file));
		return list;
	}

	private void deliver(ChizuShareLinks.Link link, ArrayList<Uri> files, String type) {
		final Intent intent = ChizuShareLinks.sending(mActivity, link, files, type == null ? "*/*" : type);
		if (intent == null) {
			toast(R.string.chizu_share_app_gone);
			return;
		}
		// The transfer may outlive the window it began in, and with it the right to read.
		for (Uri file : files)
			try {
				mActivity.grantUriPermission(link.app, file, Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} catch (SecurityException e) {
				// Not ours to give; the intent's own grant is tried below.
			}
		start(intent);
	}

	private void start(Intent intent) {
		try {
			mActivity.startActivity(intent);
		} catch (android.content.ActivityNotFoundException | SecurityException e) {
			toast(R.string.no_activity_for_intent);
		}
	}

	private void again() { again(null); }

	private void again(Runnable then) {
		mDialog.dismiss();
		show(mActivity, mSend, mTitle, then);
	}

	// ---- the menus -----------------------------------------------------------------------------

	private final class Row {
		final String label;
		final int icon;
		final ChizuRowIcons.Role role;
		final boolean opens;
		final Runnable run;
		Row(String label, int icon, ChizuRowIcons.Role role, boolean opens, Runnable run) {
			this.label = label;
			this.icon = icon;
			this.role = role;
			this.opens = opens;
			this.run = run;
		}
		Row(int label, int icon, ChizuRowIcons.Role role, boolean opens, Runnable run) {
			this(mActivity.getString(label), icon, role, opens, run);
		}
	}

	/** A menu over the panel: every row a pill as wide as the menu, its icon coloured by what it does. */
	private void showMenu(String title, List<Row> rows) {
		final LinearLayout list = new LinearLayout(mActivity);
		list.setOrientation(LinearLayout.VERTICAL);
		list.setPadding(dp(14), dp(4), dp(14), dp(12));
		final android.widget.ScrollView scroll = new android.widget.ScrollView(mActivity);
		scroll.addView(list);
		final AlertDialog menu = new AlertDialog.Builder(mActivity).setTitle(title).setView(scroll).create();
		for (Row r : rows) {
			final int color = r.role.color(mActivity);
			final boolean deletes = r.role == ChizuRowIcons.Role.DELETE;
			final LinearLayout row = row(deletes ? color : role("menu_frame"), icon(r.icon, color), r.label,
					deletes ? color : role("menu_text"), r.opens);
			row.setOnClickListener(v -> {
				menu.dismiss();
				r.run.run();
			});
			final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lp.setMargins(0, dp(3), 0, dp(3));
			list.addView(row, lp);
		}
		menu.show();
	}

	private LinearLayout row(int frame, Drawable image, String text, int color, boolean opens) {
		final LinearLayout row = new LinearLayout(mActivity);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(dp(12), dp(7), dp(14), dp(7));
		row.setBackground(ChizuPills.drawable(mActivity, frame, role("pill_ground"), false));
		final ImageView icon = new ImageView(mActivity);
		icon.setId(android.R.id.icon);
		icon.setImageDrawable(image);
		final LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(28), dp(28));
		iconLp.setMarginEnd(dp(10));
		row.addView(icon, iconLp);
		final TextView label = new TextView(mActivity);
		label.setId(android.R.id.text1);
		label.setText(text);
		label.setTextSize(16);
		label.setTextColor(color);
		label.setSingleLine();
		label.setEllipsize(TextUtils.TruncateAt.END);
		row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		if (opens) {
			final TextView mark = new TextView(mActivity);
			mark.setText("›");
			mark.setTextSize(20);
			mark.setTextColor(color);
			row.addView(mark);
		}
		return row;
	}

	// Behind "Add…": the apps that offer places of their own, and the hidden apps.
	private void add() {
		final List<Row> rows = new ArrayList<>();
		final Map<String, String> offering = isEmpty(mSend) ? Collections.emptyMap() : ChizuShareLinks.offering(mActivity);
		for (Map.Entry<String, String> app : offering.entrySet())
			rows.add(new Row(mActivity.getString(R.string.chizu_share_target_in, app.getValue()), R.drawable.ic_action_plus,
					ChizuRowIcons.Role.SHARE, true, () -> pick(app.getKey())));
		final int hidden = ChizuShareLinks.hidden(mActivity).size();
		if (hidden > 0)
			rows.add(new Row(mActivity.getString(R.string.chizu_share_hidden, hidden), R.drawable.ic_action_view,
					ChizuRowIcons.Role.VIEW, true, this::showHidden));
		if (rows.isEmpty())
			toast(R.string.chizu_share_nothing_to_add);
		else
			showMenu(mActivity.getString(R.string.chizu_share_add_title), rows);
	}

	private void pick(String app) {
		if (!(mActivity instanceof ComponentActivity))
			return;
		ChizuShareLinks.pick((ComponentActivity) mActivity, app, null, picked -> {
			for (ChizuShareLinks.Link l : ChizuShareLinks.all(mActivity))
				if (l.key().equals(picked.link.key())) {
					toast(R.string.chizu_share_link_exists);
					return;
				}
			// Nothing of a protected contact is kept before it was looked at.
			if (picked.isProtected)
				edit(pillOf(mActivity, picked.link), true);
			else if (ChizuShareLinks.save(mActivity, null, picked.link, null))
				again();
		});
	}

	private void edit(ChizuSharePill pill, boolean isNew) {
		if (mActivity instanceof ComponentActivity)
			new ChizuShareEditor((ComponentActivity) mActivity, pill, isNew, isNew, this::again);
	}

	private void showHidden() {
		final PackageManager pm = mActivity.getPackageManager();
		final List<Row> rows = new ArrayList<>();
		final Map<String, ChizuShareLinks.Edit> edits = ChizuShareLinks.edits(mActivity);
		for (String key : ChizuShareLinks.hidden(mActivity)) {
			String label = key;
			try {
				label = pm.getActivityInfo(ComponentName.unflattenFromString(key), 0).loadLabel(pm).toString();
			} catch (PackageManager.NameNotFoundException | NullPointerException e) {
				// No longer installed: its address stands for the name.
			}
			final ChizuShareLinks.Edit edit = edits.get(key);
			rows.add(new Row(edit != null && edit.name != null ? edit.name : label, R.drawable.ic_action_view, ChizuRowIcons.Role.VIEW, false, () -> {
				ChizuShareLinks.setHidden(mActivity, key, false);
				again();
			}));
		}
		showMenu(mActivity.getString(R.string.chizu_share_hidden_title), rows);
	}

	private void menu(Target t) {
		final int at = mTargets.indexOf(t), end = mTargets.size() - 1;
		final List<Row> rows = new ArrayList<>();
		rows.add(new Row(R.string.chizu_share_edit, R.drawable.ic_action_edit_dark, ChizuRowIcons.Role.VIEW, true, () -> edit(t.pill, false)));
		if (at > 0)
			rows.add(new Row(R.string.chizu_share_to_top, R.drawable.ic_action_arrow_up, ChizuRowIcons.Role.VIEW, false, () -> moveAndKeep(at, 0)));
		if (at < end)
			rows.add(new Row(R.string.chizu_share_to_bottom, R.drawable.ic_action_arrow_down, ChizuRowIcons.Role.VIEW, false, () -> moveAndKeep(at, end)));
		if (!order(mActivity).isEmpty())
			rows.add(new Row(R.string.chizu_share_reset_order, R.drawable.ic_action_reset, ChizuRowIcons.Role.CONNECT, false, () -> {
				ChizuShareLinks.clearOrder(mActivity);
				again();
			}));
		if (t.pill.getLink() != null) {
			rows.add(new Row(R.string.chizu_share_remove, R.drawable.ic_action_delete_dark, ChizuRowIcons.Role.DELETE, false, () -> {
				ChizuShareLinks.remove(mActivity, t.pill.getLink());
				again();
			}));
		} else
			rows.add(new Row(R.string.chizu_share_hide, R.drawable.ic_action_hide, ChizuRowIcons.Role.BLOCK, false, () -> {
				ChizuShareLinks.setHidden(mActivity, t.key, true);
				again();
			}));
		if (!rows.isEmpty())
			showMenu(t.pill.shownName(t.edit), rows);
	}

	// ---- the pills -----------------------------------------------------------------------------

	private Drawable pill(Target t, boolean held) { return ChizuPills.drawable(mActivity, t.pill.frameColor(mActivity, t.edit), role("pill_ground"), held); }

	private static final class Holder extends RecyclerView.ViewHolder {
		final ImageView icon;
		final TextView label;
		Holder(View row, ImageView icon, TextView label) {
			super(row);
			this.icon = icon;
			this.label = label;
		}
	}

	private final class Adapter extends RecyclerView.Adapter<Holder> {
		@Override
		public int getItemCount() { return mTargets.size() + 1; }   // the last one is "Add…"

		@Override
		public int getItemViewType(int position) { return position < mTargets.size() ? 0 : 1; }

		@NonNull
		@Override
		public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
			final boolean add = type == 1;
			final LinearLayout row = row(role("pill_frame"),
					add ? icon(R.drawable.ic_action_plus, ChizuRowIcons.Role.SHARE.color(mActivity)) : null,
					add ? mActivity.getString(R.string.chizu_share_add) : "", role("pill_text"), add);
			final RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lp.setMargins(dp(3), dp(3), dp(3), dp(3));
			row.setLayoutParams(lp);
			final ImageView icon = row.findViewById(android.R.id.icon);
			final TextView label = row.findViewById(android.R.id.text1);
			if (add)
				row.setOnClickListener(v -> add());
			return new Holder(row, icon, label);
		}

		@Override
		public void onBindViewHolder(@NonNull Holder h, int position) {
			if (position >= mTargets.size())
				return;
			final Target t = mTargets.get(position);
			h.icon.setImageDrawable(t.pill.icon(mActivity, t.edit));
			h.label.setText(t.pill.shownName(t.edit));
			h.label.setTextColor(t.pill.textColor(mActivity, t.edit));
			h.itemView.setBackground(pill(t, false));
			h.itemView.setOnClickListener(v -> send(t));
		}
	}

	private final class Drag extends ItemTouchHelper.Callback {
		private boolean mMoved;
		private Target mHeld;

		@Override
		public int getMovementFlags(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder h) {
			return h.getItemViewType() == 1 ? 0 : makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN
					| (mColumns > 1 ? ItemTouchHelper.START | ItemTouchHelper.END : 0), 0);
		}

		@Override
		public boolean onMove(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder h, @NonNull RecyclerView.ViewHolder over) {
			final int from = h.getAdapterPosition(), to = over.getAdapterPosition();
			if (from < 0 || to < 0 || to >= mTargets.size())
				return false;
			move(from, to);
			mMoved = true;
			return true;
		}

		@Override
		public void onSwiped(@NonNull RecyclerView.ViewHolder h, int direction) {}

		@Override
		public void onSelectedChanged(RecyclerView.ViewHolder h, int state) {
			super.onSelectedChanged(h, state);
			if (state != ItemTouchHelper.ACTION_STATE_DRAG || h == null || h.getAdapterPosition() < 0)
				return;
			mMoved = false;
			mHeld = mTargets.get(h.getAdapterPosition());
			h.itemView.setBackground(pill(mHeld, true));
		}

		@Override
		public void clearView(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder h) {
			super.clearView(list, h);
			final Target held = mHeld;
			if (held != null)
				h.itemView.setBackground(pill(held, false));
			mHeld = null;
			if (held == null || !mDialog.isShowing())
				return;
			if (mMoved)
				keepOrder();
			else
				menu(held);
		}
	}
}
