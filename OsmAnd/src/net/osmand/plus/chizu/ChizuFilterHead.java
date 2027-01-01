package net.osmand.plus.chizu;

import android.content.ClipData;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.osmand.plus.R;


/**
 * 白い熊 地図 5.6.0+016 (ported from 白い熊 読書): the filter look of the black-yellow skill, “Filters —
 * one look for every list that is narrowed”, as one view above every list. From the top:
 *
 * <ol>
 * <li>The search field, always visible: this view's own or one the screen hands over, and inside it at
 * the right the count “<b>187</b> / 412” and the ⋮. Its ✕ empties the text and nothing else.</li>
 * <li>The share bar, where the items fall into exclusive states ({@link ChizuShareBar}).</li>
 * <li>The filter row: only what is on as tokens with ✕ (the pinned filters as thin chips while nothing
 * is on), “✕ All” while two or more are on, and the fold button with their number.</li>
 * <li>The fold-under, in place under the row: one line per group, the states first and “Sort by” last,
 * a panel under the lines for a filter that needs more than a chip, two sizes, “Clear”. It stays open
 * until folded, also across restarts ({@link ChizuFilterPrefs}), and scrolls away with the list.</li>
 * </ol>
 *
 * <p>Clearing the filters never touches the search text. Chips are dragged: within their group to
 * reorder, up into the row to pin, back down to unpin; group lines by their heading. Held and let go, a
 * chip says what it does. Filtering is live. The screen owns the state and answers {@link Listener};
 * after each change it hands a fresh {@link ChizuFilterModel} to {@link #setModel}.
 */
public final class ChizuFilterHead extends LinearLayout {

	public interface Listener {
		/** The fold-under was opened or folded: a screen that counts only for it starts here. */
		default void onFold(boolean open) {
		}

		/** The own field's text changed (debounced). Not called for a field the screen handed over. */
		default void onQuery(@NonNull String text) {
		}

		/** “✕ All” or “Clear”: every filter off. The search text stays. */
		void onClearAll();

		/** A state was chosen on the bar or in the fold-under; null is “All”. */
		default void onState(@Nullable String stateId) {
		}

		/** A chip in the fold-under (or a pinned chip in the row) was tapped. */
		default void onChip(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
		}

		/** A token's ✕: switch that one off (for a sort: back to the default order). */
		default void onTokenRemoved(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
		}

		/**
		 * A token in the row was tapped (not its ✕). Return true when the screen flipped it to its
		 * counterpart (白い熊, 2026-12-15: Frozen ↔ Unfrozen, ∈ ↔ ∉); false opens the fold-under.
		 */
		default boolean onTokenTapped(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
			return false;
		}

		/** A chip was held and let go. Return true to show something of the screen's own instead. */
		default boolean onChipHeld(@NonNull ChizuFilterModel.Group group, @NonNull ChizuFilterModel.Chip chip) {
			return false;
		}
	}

	/** The id of the synthesized “State” group, as pins and the group order name it. */
	public static final String GROUP_STATE = "state";
	/** The id of the “All” chip of the State group. */
	public static final String CHIP_ALL = "all";

	@NonNull
	private final String mScreen;
	@Nullable
	private Listener mListener;
	@Nullable
	private ChizuFilterModel mModel;

	private final LinearLayout mTopLine;
	/** Outside the field's frame, at its left: the screen's menu button. */
	private final LinearLayout mStartSlot;
	private final LinearLayout mSearchRow;
	private boolean mFiltersShown = true;
	private final LinearLayout mFieldSlot;
	private final TextView mCount;
	private final LinearLayout mEndIcons;
	private final ImageView mMore;
	@Nullable
	private EditText mOwnField;
	@Nullable
	private ImageView mOwnFieldClear;
	private final ChizuShareBar mBar;
	private final LinearLayout mRow;
	private final TextView mAllOff;
	private final FrameLayout mPanelSlot;
	private final androidx.core.widget.NestedScrollView mPanelScroll;
	private final LinearLayout mExtra;
	@Nullable
	private String mPanelId;
	private final HorizontalScrollView mTokenScroll;
	private final LinearLayout mTokens;
	private final FrameLayout mFold;
	private final ImageView mFoldChevron;
	private final TextView mBadge;
	private final LinearLayout mPanel;
	private final LinearLayout mLines;
	private final LinearLayout mFoot;
	private final TextView mSizePill;
	private final TextView mHelp;
	private final TextView mClearPill;

	private boolean mOpen;
	private boolean mWide;
	/** The open fold-under is out of sight because the list was scrolled down. */
	private boolean mScrolledAway;
	private final Map<String, HorizontalScrollView> mLineScrollers = new HashMap<>();
	private final Map<String, ViewGroup> mLineChips = new HashMap<>();
	private boolean mScrollToChosen;
	private final Runnable mQueryRunnable = () -> {
		if (mListener != null && mOwnField != null) mListener.onQuery(mOwnField.getText().toString());
	};

	public ChizuFilterHead(@NonNull Context context, @NonNull String screenKey) {
		super(context);
		mScreen = screenKey;
		setOrientation(VERTICAL);
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) setLayerType(LAYER_TYPE_SOFTWARE, null);
		int side = dp(10);
		setPadding(side, dp(4), side, dp(2));
		mOpen = ChizuFilterPrefs.isOpen(context, screenKey);
		mWide = ChizuFilterPrefs.isWide(context, screenKey);

		// 1. The search field.
		mSearchRow = new LinearLayout(context);
		mSearchRow.setOrientation(HORIZONTAL);
		mSearchRow.setGravity(Gravity.CENTER_VERTICAL);
		mFieldSlot = new LinearLayout(context);
		mFieldSlot.setOrientation(HORIZONTAL);
		mFieldSlot.setGravity(Gravity.CENTER_VERTICAL);
		mSearchRow.addView(mFieldSlot, new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		mCount = new TextView(context);
		mCount.setSingleLine(true);
		mCount.setPadding(dp(6), 0, dp(2), 0);
		mSearchRow.addView(mCount, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		mEndIcons = new LinearLayout(context);
		mEndIcons.setOrientation(HORIZONTAL);
		mEndIcons.setGravity(Gravity.CENTER_VERTICAL);
		mSearchRow.addView(mEndIcons, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.MATCH_PARENT));
		mMore = iconButton(R.drawable.chizu_fl_more_vert, R.string.chizu_fl_more_actions, 34);
		mMore.setVisibility(GONE);
		mSearchRow.addView(mMore);
		mTopLine = new LinearLayout(context);
		mTopLine.setOrientation(HORIZONTAL);
		mTopLine.setGravity(Gravity.CENTER_VERTICAL);
		mStartSlot = new LinearLayout(context);
		mStartSlot.setOrientation(HORIZONTAL);
		mStartSlot.setGravity(Gravity.CENTER_VERTICAL);
		mTopLine.addView(mStartSlot, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		mTopLine.addView(mSearchRow, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		addView(mTopLine, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		// 2. The share bar.
		mBar = new ChizuShareBar(context);
		mBar.setListener(id -> {
			if (mListener != null) mListener.onState(id);
		});
		LayoutParams barLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		barLp.topMargin = dp(2);
		addView(mBar, barLp);

		// 3. The filter row.
		mRow = new LinearLayout(context);
		mRow.setOrientation(HORIZONTAL);
		mRow.setGravity(Gravity.CENTER_VERTICAL);
		mTokenScroll = new HorizontalScrollView(context);
		mTokenScroll.setHorizontalScrollBarEnabled(false);
		mTokenScroll.setFillViewport(false);
		ChizuFlow.clipAtEdge(mTokenScroll);
		mTokens = new LinearLayout(context);
		mTokens.setOrientation(HORIZONTAL);
		mTokens.setGravity(Gravity.CENTER_VERTICAL);
		mTokenScroll.addView(mTokens, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		LayoutParams tsLp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		tsLp.leftMargin = dp(2);
		tsLp.rightMargin = dp(2);
		mRow.addView(mTokenScroll, tsLp);
		mAllOff = new TextView(context);
		mAllOff.setText(R.string.chizu_fl_all_off);
		mAllOff.setContentDescription(context.getString(R.string.chizu_fl_clear_every_filter));
		mAllOff.setOnClickListener(v -> clearFilters());
		mRow.addView(mAllOff, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		mFold = new FrameLayout(context);
		mFoldChevron = new ImageView(context);
		mFoldChevron.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
		mFold.addView(mFoldChevron);
		mBadge = new TextView(context);
		mBadge.setGravity(Gravity.CENTER);
		mBadge.setTypeface(Typeface.DEFAULT_BOLD);
		mFold.addView(mBadge);
		mFold.setOnClickListener(v -> setOpen(!mOpen));
		mFold.setContentDescription(context.getString(R.string.chizu_fl_fold_button));
		mFold.setOnLongClickListener(v -> {
			explain(context.getString(R.string.chizu_fl_fold_button), context.getString(R.string.chizu_fl_fold_help));
			return true;
		});
		mRow.addView(mFold);
		LayoutParams rowLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		addView(mRow, rowLp);

		// 4. The fold-under.
		mPanel = new LinearLayout(context);
		mPanel.setOrientation(VERTICAL);
		mLines = new LinearLayout(context);
		mLines.setOrientation(VERTICAL);
		LinearLayout inner = new LinearLayout(context);
		inner.setOrientation(VERTICAL);
		inner.addView(mLines, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		// never more than half of what is in sight, so that the list under it stays on the screen
		mPanelScroll = new androidx.core.widget.NestedScrollView(context) {
			@Override
			protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
				Rect visible = new Rect();
				getWindowVisibleDisplayFrame(visible);
				int max = Math.max(ChizuFilterStyle.dp(getContext(), 120), visible.height() / 2);
				if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED) {
					max = Math.min(max, MeasureSpec.getSize(heightMeasureSpec));
				}
				super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST));
			}
		};
		mPanelScroll.addView(inner);
		mPanel.addView(mPanelScroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		mPanelSlot = new FrameLayout(context);
		mPanelSlot.setVisibility(GONE);
		LayoutParams slotLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		slotLp.topMargin = dp(4);
		inner.addView(mPanelSlot, slotLp);
		mExtra = new LinearLayout(context);
		mExtra.setOrientation(HORIZONTAL);
		LayoutParams extraLp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		extraLp.topMargin = dp(4);
		mPanel.addView(mExtra, extraLp);
		mFoot = new LinearLayout(context);
		mFoot.setOrientation(HORIZONTAL);
		mFoot.setGravity(Gravity.CENTER_VERTICAL);
		mSizePill = new TextView(context);
		mSizePill.setOnClickListener(v -> {
			mWide = !mWide;
			ChizuFilterPrefs.setWide(getContext(), mScreen, mWide);
			render();
		});
		mFoot.addView(mSizePill);
		mHelp = new TextView(context);
		mHelp.setText(R.string.chizu_fl_help_line);
		mHelp.setPadding(dp(8), 0, dp(8), 0);
		mFoot.addView(mHelp, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		mClearPill = new TextView(context);
		mClearPill.setText(R.string.chizu_fl_clear);
		mClearPill.setOnClickListener(v -> clearFilters());
		mFoot.addView(mClearPill);
		LayoutParams footLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		footLp.topMargin = dp(4);
		mPanel.addView(mFoot, footLp);
		LayoutParams panelLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		panelLp.topMargin = dp(2);
		panelLp.bottomMargin = dp(2);
		addView(mPanel, panelLp);

		setOnDragListener(this::onDrag);
		render();
	}

	// ---------------------------------------------------------------- set-up by the screen

	private void clearFilters() {
		closePanel();
		if (mListener != null) mListener.onClearAll();
	}

	/**
	 * What a filter with more than two states opens: a box under the group lines, never a dialog. The
	 * same id again closes it. The view is the screen's and is kept until it is closed.
	 */
	public void togglePanel(@NonNull String id, @NonNull java.util.function.Supplier<View> view) {
		if (id.equals(mPanelId)) {
			closePanel();
			return;
		}
		mPanelId = id;
		mPanelSlot.removeAllViews();
		mPanelSlot.addView(view.get(), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		mPanelSlot.setVisibility(VISIBLE);
		mPanelScroll.post(() -> mPanelScroll.fullScroll(View.FOCUS_DOWN));
		if (!mOpen) setOpen(true);
		else render();
	}

	public void closePanel() {
		mPanelId = null;
		mPanelSlot.removeAllViews();
		mPanelSlot.setVisibility(GONE);
	}

	/** The filter whose panel is open, or null. */
	@Nullable
	public String openPanel() {
		return mPanelId;
	}

	/** A panel's list in a box that scrolls: a hundred values never push the foot away. */
	@NonNull
	View scrollingPanel(@NonNull View content) {
		androidx.core.widget.NestedScrollView scroll = new androidx.core.widget.NestedScrollView(getContext()) {
			@Override
			protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
				super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(ChizuFilterStyle.dp(getContext(), 220), MeasureSpec.AT_MOST));
			}
		};
		scroll.addView(content);
		return scroll;
	}

	@NonNull
	TextView panelTitle(@NonNull CharSequence title) {
		TextView t = new TextView(getContext());
		t.setText(title);
		t.setTextColor(ChizuFilterStyle.color(getContext(), ChizuFilterStyle.HELP));
		t.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(getContext(), ChizuFilterStyle.CHIP_TEXT));
		return t;
	}

	/** A pill above the foot that does something with what is on (“Save as smart directory”). */
	@NonNull
	public TextView addExtraPill(@NonNull CharSequence label, @DrawableRes int icon, @NonNull View.OnClickListener onClick) {
		TextView t = new TextView(getContext());
		t.setText(label);
		plainPill(t);
		setIcon(t, icon, ChizuFilterStyle.color(getContext(), ChizuFilterStyle.BASE));
		t.setOnClickListener(onClick);
		LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.rightMargin = dp(6);
		mExtra.addView(t, lp);
		return t;
	}

	public void setListener(@Nullable Listener listener) {
		mListener = listener;
	}

	/**
	 * Put the screen's own search view into the field . Its own ✕ stays: that empties the text only.
	 */
	public void setField(@NonNull View field, @Nullable EditText text) {
		mFieldSlot.removeAllViews();
		mOwnField = text; // drawn in the head's colours; its text stays the screen's
		mOwnFieldClear = null;
		if (field.getParent() instanceof ViewGroup) ((ViewGroup) field.getParent()).removeView(field);
		mFieldSlot.addView(field, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
	}

	/** 5.6.0+017: a screen whose field stands elsewhere (the file dialog): no field line, the count at the end of the row. */
	public void useNoField() {
		mTopLine.setVisibility(GONE);
		((ViewGroup) mCount.getParent()).removeView(mCount);
		mRow.addView(mCount, mRow.indexOfChild(mFold));
	}

	/** A field of this view's own: magnifier, text, and the ✕ that empties the text. */
	@NonNull
	public EditText useOwnField(@NonNull CharSequence hint) {
		Context c = getContext();
		mFieldSlot.removeAllViews();
		ImageView mag = new ImageView(c);
		mag.setImageResource(R.drawable.chizu_fl_search);
		mag.setImageTintList(android.content.res.ColorStateList.valueOf(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_HINT)));
		mFieldSlot.addView(mag, new LayoutParams(dp(20), dp(20)));
		EditText et = new EditText(c);
		et.setBackground(null);
		et.setSingleLine(true);
		et.setHint(hint);
		et.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
		et.setPadding(dp(8), 0, dp(4), 0);
		et.setTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_TEXT));
		et.setHintTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_HINT));
		et.addTextChangedListener(new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s, int start, int count, int after) {
			}

			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
			}

			@Override
			public void afterTextChanged(Editable s) {
				if (mOwnFieldClear != null) mOwnFieldClear.setVisibility(s.length() > 0 ? VISIBLE : GONE);
				removeCallbacks(mQueryRunnable);
				postDelayed(mQueryRunnable, 250);
			}
		});
		mFieldSlot.addView(et, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		ImageView clear = iconButton(R.drawable.chizu_fl_close, R.string.chizu_fl_clear_text, 26);
		clear.setColorFilter(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_TEXT));
		clear.setVisibility(GONE);
		clear.setOnClickListener(v -> et.setText(""));
		mFieldSlot.addView(clear);
		mOwnField = et;
		mOwnFieldClear = clear;
		mFieldSlot.setPadding(dp(10), 0, 0, 0);
		return et;
	}

	/** The own field's text, set from the screen (a restored query); does not call back at once. */
	public void setQueryText(@Nullable String text) {
		if (mOwnField == null) return;
		String now = mOwnField.getText().toString();
		String next = text == null ? "" : text;
		if (!now.equals(next)) {
			mOwnField.setText(next);
			mOwnField.setSelection(next.length());
		}
	}

	@Nullable
	public EditText getOwnField() {
		return mOwnField;
	}

	/** The screen's Back arrow, at the left of the field and outside its frame. */
	public void setBack(@NonNull View.OnClickListener onClick) {
		ImageView back = iconButton(net.osmand.plus.utils.AndroidUtils.getNavigationIconResId(getContext()), R.string.shared_string_back, 40);
		back.setColorFilter(ChizuFilterStyle.color(getContext(), ChizuFilterStyle.FIELD_TEXT));
		back.setOnClickListener(onClick);
		addStartView(back);
	}

	/** A view of the screen's own at the left of the field, outside its frame (the menu button). */
	public void addStartView(@NonNull View view) {
		if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).removeView(view);
		mStartSlot.addView(view);
	}

	/** One of the screen's kept icons, at the right of the field before the ⋮. */
	@NonNull
	public ImageView addEndIcon(@DrawableRes int icon, @NonNull CharSequence description,
								@NonNull View.OnClickListener onClick) {
		ImageView b = iconButton(icon, 0, 34);
		b.setContentDescription(description);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) b.setTooltipText(description);
		b.setColorFilter(ChizuFilterStyle.color(getContext(), ChizuFilterStyle.FIELD_TEXT));
		b.setOnClickListener(onClick);
		mEndIcons.addView(b);
		return b;
	}

	/** A view of the screen's own at the right of the field. */
	public void addEndView(@NonNull View view) {
		if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).removeView(view);
		mEndIcons.addView(view);
	}

	/** The ⋮ for the screen's other actions; null hides it. */
	@NonNull
	public View setOverflow(@Nullable View.OnClickListener onClick) {
		mMore.setVisibility(onClick != null ? VISIBLE : GONE);
		mMore.setOnClickListener(onClick);
		return mMore;
	}

	@NonNull
	public View getOverflowButton() {
		return mMore;
	}

	/**
	 * Let the open fold-under scroll away with the list and come back when it is scrolled up.
	 */
	public void attachScrolling(@NonNull RecyclerView list) {
		list.addOnScrollListener(new RecyclerView.OnScrollListener() {
			private int mAcc;

			@Override
			public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
				if (dy > 0) {
					mAcc = Math.max(0, mAcc) + dy;
					if (mAcc > dp(24)) setScrolledAway(true);
				} else if (dy < 0) {
					mAcc = Math.min(0, mAcc) + dy;
					if (mAcc < -dp(12) || !rv.canScrollVertically(-1)) setScrolledAway(false);
				}
			}
		});
	}

	/** The same for a {@code ListView} / {@code GridView}. */
	public void attachScrolling(@NonNull AbsListView list) {
		list.setOnScrollListener(new AbsListView.OnScrollListener() {
			private int mLastFirst = -1;

			@Override
			public void onScrollStateChanged(AbsListView view, int scrollState) {
			}

			@Override
			public void onScroll(AbsListView view, int first, int visible, int total) {
				if (mLastFirst >= 0) {
					if (first > mLastFirst) setScrolledAway(true);
					else if (first < mLastFirst || first == 0) setScrolledAway(false);
				}
				mLastFirst = first;
			}
		});
	}

	/** The same for any other scrolling view (a {@code NestedScrollView}, a {@code ScrollView}). */
	public void attachScrolling(@NonNull View scroller) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
		scroller.setOnScrollChangeListener((v, x, y, ox, oy) -> {
			if (y > oy + dp(4) && y > dp(24)) setScrolledAway(true);
			else if (y < oy - dp(4) || y == 0) setScrolledAway(false);
		});
	}

	private void setScrolledAway(boolean away) {
		if (mScrolledAway == away) return;
		mScrolledAway = away;
		mPanel.setVisibility(mOpen && !mScrolledAway && mFiltersShown ? VISIBLE : GONE);
	}

	public void setModel(@NonNull ChizuFilterModel model) {
		mModel = model;
		if (mDrag == null) render(); // a chip under the finger must not be redrawn away; its drop renders
	}

	public boolean isOpen() {
		return mOpen;
	}

	public void setOpen(boolean open) {
		mOpen = open;
		mScrolledAway = false;
		ChizuFilterPrefs.setOpen(getContext(), mScreen, open);
		if (open) mScrollToChosen = true;
		render();
		if (mListener != null) mListener.onFold(open);
	}

	@Override
	protected void onWindowVisibilityChanged(int visibility) {
		super.onWindowVisibilityChanged(visibility);
		// A colour or measure changed on the UI page shows when the screen comes back.
		if (visibility == VISIBLE) render();
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// The UI page opened over a list that is itself a dialog never hides its window.
		if (hasFocus && mDrag == null) render();
	}

	// ---------------------------------------------------------------- drawing

	private int dp(float v) {
		return ChizuFilterStyle.dp(getContext(), v);
	}

	@NonNull
	private ImageView iconButton(@DrawableRes int icon, @StringRes int desc, int sizeDp) {
		Context c = getContext();
		ImageView b = new ImageView(c);
		b.setImageResource(icon);
		b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
		int p = dp(sizeDp >= 30 ? 6 : 4);
		b.setPadding(p, p, p, p);
		TypedValue tv = new TypedValue();
		if (c.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)) {
			b.setBackgroundResource(tv.resourceId);
		}
		if (desc != 0) {
			b.setContentDescription(c.getString(desc));
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) b.setTooltipText(c.getString(desc));
		}
		b.setLayoutParams(new LayoutParams(dp(sizeDp), dp(sizeDp)));
		return b;
	}

	private void render() {
		Context c = getContext();
		ChizuFilterModel m = mModel != null ? mModel : new ChizuFilterModel();
		float frameOff = ChizuFilterStyle.px(c, ChizuFilterStyle.FRAME_OFF);
		float glow = ChizuFilterStyle.px(c, ChizuFilterStyle.GLOW);

		// 1. The field.
		float fieldH = ChizuFilterStyle.px(c, ChizuFilterStyle.FIELD_HEIGHT);
		ViewGroup.LayoutParams srLp = mSearchRow.getLayoutParams();
		srLp.height = Math.round(fieldH);
		mSearchRow.setLayoutParams(srLp);
		mSearchRow.setBackground(new ChizuGlowFrame(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_FRAME),
				ChizuFilterStyle.px(c, ChizuFilterStyle.FIELD_FRAME_W), -1, 0, 0, 0, null, false));
		mSearchRow.setPadding(dp(4), 0, dp(4), 0);
		if (mOwnField != null) {
			mOwnField.setTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_TEXT));
			mOwnField.setHintTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_HINT));
		}
		if (m.found >= 0) {
			SpannableStringBuilder sb = new SpannableStringBuilder();
			sb.append(String.valueOf(m.found));
			sb.setSpan(new StyleSpan(Typeface.BOLD), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			sb.setSpan(new ForegroundColorSpan(ChizuFilterStyle.color(c, ChizuFilterStyle.COUNT_FOUND)), 0, sb.length(),
					Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			if (m.total >= 0) {
				int from = sb.length();
				sb.append(" / ").append(String.valueOf(m.total));
				sb.setSpan(new ForegroundColorSpan(ChizuFilterStyle.color(c, ChizuFilterStyle.COUNT_TOTAL)), from, sb.length(),
						Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			}
			mCount.setText(sb);
			mCount.setVisibility(VISIBLE);
		} else {
			mCount.setVisibility(GONE);
		}
		mCount.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_TEXT) * 1.05f);
		int on = m.onCount();
		mMore.setColorFilter(ChizuFilterStyle.color(c, ChizuFilterStyle.FIELD_TEXT));

		// 2. The share bar.
		mBar.setVisibility(m.states.isEmpty() || !mFiltersShown ? GONE : VISIBLE);
		mBar.setStates(m.states, m.chosenState);
		mBar.setContentDescription(m.stateLabel);

		// 3. The row.
		int round = Math.round(ChizuFilterStyle.px(c, ChizuFilterStyle.ROUND_BUTTON) + 2 * glow);
		int base = ChizuFilterStyle.color(c, ChizuFilterStyle.BASE);
		plainPill(mAllOff);
		mAllOff.setPadding(dp(9), dp(4), dp(9), dp(4));
		mAllOff.setVisibility(on >= 2 ? VISIBLE : GONE);
		renderTokens(m);
		mFold.setLayoutParams(new LayoutParams(round, round));
		mFoldChevron.setImageResource(mOpen ? R.drawable.chizu_fl_less : R.drawable.chizu_fl_more);
		mFoldChevron.setColorFilter(base);
		mFoldChevron.setLayoutParams(new FrameLayout.LayoutParams(round, round));
		mFoldChevron.setBackground(frame(base, mOpen, -1));
		int badge = Math.round(ChizuFilterStyle.px(c, ChizuFilterStyle.BADGE));
		FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(Math.max(badge, ViewGroup.LayoutParams.WRAP_CONTENT),
				badge, Gravity.TOP | Gravity.END);
		bLp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
		mBadge.setMinWidth(badge);
		mBadge.setLayoutParams(bLp);
		mBadge.setPadding(dp(3), 0, dp(3), 0);
		mBadge.setText(String.valueOf(on));
		mBadge.setTextSize(TypedValue.COMPLEX_UNIT_PX, badge * 0.62f);
		mBadge.setTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.BADGE_TEXT));
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(badge / 2f);
		bg.setColor(ChizuFilterStyle.color(c, ChizuFilterStyle.BADGE_GROUND));
		mBadge.setBackground(bg);
		mBadge.setVisibility(on > 0 ? VISIBLE : GONE);

		// 4. The fold-under.
		mPanel.setVisibility(mOpen && !mScrolledAway && mFiltersShown ? VISIBLE : GONE);
		mRow.setVisibility(mFiltersShown ? VISIBLE : GONE);
		float panelW = ChizuFilterStyle.px(c, ChizuFilterStyle.PANEL_FRAME_W);
		mPanel.setBackground(new ChizuGlowFrame(ChizuFilterStyle.color(c, ChizuFilterStyle.PANEL_FRAME), panelW,
				ChizuFilterStyle.px(c, ChizuFilterStyle.PANEL_RADIUS), 0, 0, 0,
				ChizuFilterStyle.color(c, ChizuFilterStyle.PANEL_GROUND), false));
		int pp = dp(8);
		mPanel.setPadding(pp, pp, pp, dp(6));
		if (mOpen) renderLines(m);
		mSizePill.setText(mWide ? c.getString(R.string.chizu_fl_less) : c.getString(R.string.chizu_fl_all_size));
		plainPill(mSizePill);
		Drawable chev = ContextCompat.getDrawable(c, mWide ? R.drawable.chizu_fl_less : R.drawable.chizu_fl_more);
		if (chev != null) {
			chev = chev.mutate();
			chev.setTint(base);
			int s = dp(16);
			chev.setBounds(0, 0, s, s);
			mSizePill.setCompoundDrawablesRelative(chev, null, null, null);
		}
		mHelp.setTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.HELP));
		mHelp.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_TEXT) * 0.85f);
		plainPill(mClearPill);
		Drawable x = ContextCompat.getDrawable(c, R.drawable.chizu_fl_close);
		if (x != null) {
			x = x.mutate();
			x.setTint(base);
			int s = dp(14);
			x.setBounds(0, 0, s, s);
			mClearPill.setCompoundDrawablesRelative(x, null, null, null);
			mClearPill.setCompoundDrawablePadding(dp(4));
		}
	}

	/** A chip's frame: thin when off; thick, in its colour, glowing when on. */
	@NonNull
	private ChizuGlowFrame frame(@ColorInt int ink, boolean on, float radius) {
		return frame(getContext(), ink, on, radius);
	}

	@NonNull
	static ChizuGlowFrame frame(@NonNull Context c, @ColorInt int ink, boolean on, float radius) {
		float glow = ChizuFilterStyle.px(c, ChizuFilterStyle.GLOW);
		float width = ChizuFilterStyle.px(c, on ? ChizuFilterStyle.FRAME_ON : ChizuFilterStyle.FRAME_OFF);
		return new ChizuGlowFrame(ink, width, radius, glow + (ChizuFilterStyle.px(c, ChizuFilterStyle.FRAME_ON) - width) / 2f,
				on ? glow : 0, ChizuFilterStyle.glowOf(c, ink), null, false);
	}

	/**
	 * A chip: an icon, the label, a count where there is one. The background is the frame; the
	 * padding leaves the glow its room, so lighting a chip never moves its neighbours.
	 */
	@NonNull
	TextView chip(@NonNull CharSequence label, @DrawableRes int icon, @ColorInt int color, int count,
						  boolean on) {
		Context c = getContext();
		int ink = ChizuFilterStyle.ink(c, color);
		TextView t = new TextView(c);
		SpannableStringBuilder sb = new SpannableStringBuilder(label);
		if (count >= 0) {
			int from = sb.length();
			sb.append("  │ ").append(String.valueOf(count));
			sb.setSpan(new ForegroundColorSpan(ink), from, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			sb.setSpan(new StyleSpan(Typeface.BOLD), from + 4, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		}
		t.setText(sb);
		t.setSingleLine(true);
		t.setTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.CHIP_TEXT_COLOR));
		t.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_TEXT));
		t.setTypeface(Typeface.DEFAULT, on ? Typeface.BOLD : Typeface.NORMAL);
		t.setGravity(Gravity.CENTER_VERTICAL);
		setIcon(t, icon, ink);
		float glow = ChizuFilterStyle.px(c, ChizuFilterStyle.GLOW);
		int pad = Math.round(glow + ChizuFilterStyle.px(c, ChizuFilterStyle.FRAME_ON));
		t.setPadding(pad + dp(8), 0, pad + dp(10), 0);
		t.setBackground(frame(ink, on, -1));
		t.setHeight(Math.round(ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_HEIGHT) + 2 * glow));
		t.setSelected(on);
		return t;
	}

	private void setIcon(@NonNull TextView t, @DrawableRes int icon, @ColorInt int ink) {
		if (icon == 0) return;
		Drawable d = ContextCompat.getDrawable(getContext(), icon);
		if (d == null) return;
		d = d.mutate();
		d.setTint(ink);
		int s = Math.round(t.getTextSize() * 1.15f);
		d.setBounds(0, 0, s, s);
		t.setCompoundDrawablesRelative(d, null, null, null);
		t.setCompoundDrawablePadding(dp(5));
	}

	/** One token of the row: icon and label, bold, in a thick frame of its colour, and a ✕. */
	@NonNull
	private View token(@NonNull CharSequence label, @DrawableRes int icon, @ColorInt int ink,
					   @NonNull Runnable onRemove, @NonNull Runnable onHeld) {
		return token(label, icon, ink, onRemove, onHeld, null);
	}

	@NonNull
	private View token(@NonNull CharSequence label, @DrawableRes int icon, @ColorInt int color,
					   @NonNull Runnable onRemove, @NonNull Runnable onHeld, @Nullable Runnable onTap) {
		Context c = getContext();
		int ink = ChizuFilterStyle.ink(c, color);
		LinearLayout box = new LinearLayout(c);
		box.setOrientation(HORIZONTAL);
		box.setGravity(Gravity.CENTER_VERTICAL);
		float glow = ChizuFilterStyle.px(c, ChizuFilterStyle.GLOW);
		int pad = Math.round(glow + ChizuFilterStyle.px(c, ChizuFilterStyle.FRAME_ON));
		box.setPadding(pad + dp(8), 0, pad + dp(2), 0);
		box.setBackground(frame(ink, true, -1));
		box.setMinimumHeight(Math.round(ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_HEIGHT) + 2 * glow));
		TextView t = new TextView(c);
		t.setText(label);
		t.setSingleLine(true);
		t.setTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.CHIP_TEXT_COLOR));
		t.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_TEXT));
		t.setTypeface(Typeface.DEFAULT_BOLD);
		setIcon(t, icon, ink);
		box.addView(t);
		ImageView x = new ImageView(c);
		x.setImageResource(R.drawable.chizu_fl_close);
		x.setColorFilter(ink);
		int xs = Math.round(t.getTextSize() * 1.6f);
		x.setPadding(dp(4), dp(4), dp(4), dp(4));
		x.setContentDescription(c.getString(R.string.chizu_fl_switch_off, label));
		x.setOnClickListener(v -> onRemove.run());
		box.addView(x, new LayoutParams(xs, xs));
		box.setOnClickListener(v -> {
			if (onTap != null) onTap.run();
			else setOpen(true);
		});
		box.setOnLongClickListener(v -> {
			onHeld.run();
			return true;
		});
		box.setLayoutParams(rowItemLp());
		return box;
	}

	@NonNull
	private LayoutParams rowItemLp() {
		LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.rightMargin = dp(1);
		return lp;
	}

	/** A filter that opens a panel says so: ⌄, or ⌃ while it is open. */
	@NonNull
	private CharSequence chipLabel(@NonNull ChizuFilterModel.Chip ch) {
		CharSequence label = ch.chipLabel != null ? ch.chipLabel : ch.label;
		return ch.panel ? label + (ch.id.equals(mPanelId) ? " ⌃" : " ⌄") : label;
	}

	@NonNull
	private List<String> pins(@NonNull ChizuFilterModel m) {
		List<String> p = ChizuFilterPrefs.pins(getContext(), mScreen);
		return p != null ? p : new ArrayList<>(m.defaultPins);
	}

	private void renderTokens(@NonNull ChizuFilterModel m) {
		Context c = getContext();
		mTokens.removeAllViews();
		// The chosen state first (never “All”), then the switches that are on, then a sort order
		// that is not the default.
		ChizuFilterModel.State st = m.state(m.chosenState);
		if (st != null) {
			mTokens.addView(token(st.label, st.icon, st.color, () -> {
				if (mListener != null) mListener.onState(null);
			}, () -> explain(st.label, c.getString(R.string.chizu_fl_state_help, st.label))));
		}
		List<ChizuFilterModel.Group> sortGroups = new ArrayList<>();
		for (ChizuFilterModel.Group g : orderedGroups(m)) {
			if (g.sort) {
				sortGroups.add(g);
				continue;
			}
			if (g.actions) continue;
			for (ChizuFilterModel.Chip ch : orderedChips(g)) {
				if (ch.on == ChizuFilterModel.Chip.OFF || ch.action) continue;
				mTokens.addView(token(ch.tokenLabel != null ? ch.tokenLabel : ch.label, ch.icon, ch.color, () -> {
					if (mListener != null) mListener.onTokenRemoved(g, ch);
				}, () -> held(g, ch), () -> {
					if (mListener == null || !mListener.onTokenTapped(g, ch)) setOpen(true);
				}));
			}
		}
		// 白い熊 地図: every single-choice group (Search in, Sort by) whose choice is not its default.
		for (final ChizuFilterModel.Group sg : sortGroups) {
			if (!sg.sortIsOn()) continue;
			final ChizuFilterModel.Chip ch = sg.chosen();
			if (ch == null) continue;
			mTokens.addView(token(ch.tokenLabel != null ? ch.tokenLabel : ch.label, ch.icon, ch.color, () -> {
				if (mListener != null) mListener.onTokenRemoved(sg, ch);
			}, () -> held(sg, ch)));
		}
		if (mTokens.getChildCount() > 0) return;
		// Nothing is on: the pinned filters, as thin chips; a tap switches one on.
		for (String pin : pins(m)) {
			int cut = pin.indexOf(ChizuFilterPrefs.PIN_SEP);
			if (cut <= 0) continue;
			String gid = pin.substring(0, cut);
			String cid = pin.substring(cut + 1);
			View v = null;
			if (GROUP_STATE.equals(gid)) {
				ChizuFilterModel.State s = m.state(cid);
				if (s == null) continue;
				TextView t = chip(s.label, s.icon, s.color, -1, false);
				t.setOnClickListener(x -> {
					if (mListener != null) mListener.onState(s.id);
				});
				v = t;
			} else {
				ChizuFilterModel.Group g = m.group(gid);
				if (g == null) continue;
				ChizuFilterModel.Chip ch = null;
				for (ChizuFilterModel.Chip k : g.chips) if (k.id.equals(cid)) ch = k;
				if (ch == null) continue;
				final ChizuFilterModel.Chip fch = ch;
				TextView t = chip(chipLabel(ch), ch.icon, ch.color, -1,
						ch.on != ChizuFilterModel.Chip.OFF);
				t.setOnClickListener(x -> {
					if (mListener != null) mListener.onChip(g, fch);
				});
				v = t;
			}
			v.setTag(R.id.chizu_fl_tag_pin, pin);
			v.setOnLongClickListener(this::startPinDrag);
			v.setLayoutParams(rowItemLp());
			mTokens.addView(v);
		}
		if (mTokens.getChildCount() == 0) {
			TextView none = new TextView(c);
			none.setText(R.string.chizu_fl_nothing_on);
			none.setTextColor(ChizuFilterStyle.color(c, ChizuFilterStyle.HELP));
			none.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_TEXT) * 0.9f);
			none.setPadding(dp(8), dp(8), dp(8), dp(8));
			mTokens.addView(none);
		}
	}

	/** The groups in the order 白い熊 dragged them into; “Sort by” always last. */
	@NonNull
	private List<ChizuFilterModel.Group> orderedGroups(@NonNull ChizuFilterModel m) {
		List<String> order = ChizuFilterPrefs.groupOrder(getContext(), mScreen);
		List<ChizuFilterModel.Group> out = new ArrayList<>();
		List<ChizuFilterModel.Group> sorts = new ArrayList<>();
		for (String id : order) {
			ChizuFilterModel.Group g = m.group(id);
			if (g != null && !g.sort && !out.contains(g)) out.add(g);
		}
		for (ChizuFilterModel.Group g : m.groups) {
			if (g.sort) sorts.add(g);
			else if (!out.contains(g)) out.add(g);
		}
		out.addAll(sorts);
		return out;
	}

	@NonNull
	private List<ChizuFilterModel.Chip> orderedChips(@NonNull ChizuFilterModel.Group g) {
		List<String> order = ChizuFilterPrefs.chipOrder(getContext(), mScreen, g.id);
		List<ChizuFilterModel.Chip> out = new ArrayList<>();
		for (String id : order) {
			for (ChizuFilterModel.Chip ch : g.chips) {
				if (ch.id.equals(id) && ch.movable && !out.contains(ch)) out.add(ch);
			}
		}
		// Fixed chips keep their place in front; new chips join at the end.
		List<ChizuFilterModel.Chip> fixed = new ArrayList<>();
		for (ChizuFilterModel.Chip ch : g.chips) if (!ch.movable) fixed.add(ch);
		for (ChizuFilterModel.Chip ch : g.chips) if (ch.movable && !out.contains(ch)) out.add(ch);
		out.addAll(0, fixed);
		return out;
	}

	private void renderLines(@NonNull ChizuFilterModel m) {
		Context c = getContext();
		Map<String, Integer> scrolls = new HashMap<>();
		for (Map.Entry<String, HorizontalScrollView> e : mLineScrollers.entrySet()) {
			scrolls.put(e.getKey(), e.getValue().getScrollX());
		}
		mLines.removeAllViews();
		mLineScrollers.clear();
		mLineChips.clear();
		if (!m.states.isEmpty()) {
			int base = m.allColor != 0 ? m.allColor : ChizuFilterStyle.color(c, ChizuFilterStyle.BASE);
			List<View> chips = new ArrayList<>();
			TextView all = chip(c.getString(R.string.chizu_fl_all), m.allIcon != 0 ? m.allIcon : R.drawable.chizu_fl_all, base, m.statesTotal(),
					m.chosenState == null);
			all.setOnClickListener(v -> {
				if (mListener != null) mListener.onState(null);
			});
			all.setOnLongClickListener(v -> {
				explain(c.getString(R.string.chizu_fl_all), c.getString(R.string.chizu_fl_all_help));
				return true;
			});
			chips.add(all);
			List<String> order = ChizuFilterPrefs.chipOrder(c, mScreen, GROUP_STATE);
			List<ChizuFilterModel.State> states = new ArrayList<>();
			for (String id : order) {
				ChizuFilterModel.State s = m.state(id);
				if (s != null && !states.contains(s)) states.add(s);
			}
			for (ChizuFilterModel.State s : m.states) if (!states.contains(s)) states.add(s);
			for (ChizuFilterModel.State s : states) {
				TextView t = chip(s.label, s.icon, s.color, s.count, s.id.equals(m.chosenState));
				t.setOnClickListener(v -> {
					if (mListener != null) mListener.onState(s.id.equals(m.chosenState) ? null : s.id);
				});
				t.setTag(R.id.chizu_fl_tag_chip, s.id);
				t.setOnLongClickListener(v -> startChipDrag(v, GROUP_STATE, s.id, true));
				chips.add(t);
			}
			addLine(GROUP_STATE, m.stateLabel, m.stateIcon != 0 ? m.stateIcon : R.drawable.chizu_fl_layers, base, chips, false,
					scrolls);
		}
		for (ChizuFilterModel.Group g : orderedGroups(m)) {
			List<View> chips = new ArrayList<>();
			for (ChizuFilterModel.Chip ch : orderedChips(g)) {
				TextView t = chip(chipLabel(ch), ch.icon, ch.color, ch.count,
						ch.on != ChizuFilterModel.Chip.OFF);
				t.setOnClickListener(v -> {
					if (mListener != null) mListener.onChip(g, ch);
				});
				t.setTag(R.id.chizu_fl_tag_chip, ch.id);
				t.setOnLongClickListener(v -> ch.movable || ch.pinnable
						? startChipDrag(v, g.id, ch.id, ch.pinnable)
						: heldAndTrue(g, ch));
				chips.add(t);
			}
			addLine(g.id, g.label, g.icon, g.color, chips, !g.sort, scrolls);
		}
		if (mScrollToChosen) {
			mScrollToChosen = false;
			post(() -> {
				for (Map.Entry<String, ViewGroup> e : mLineChips.entrySet()) {
					HorizontalScrollView hs = mLineScrollers.get(e.getKey());
					if (hs == null) continue;
					ViewGroup row = e.getValue();
					for (int i = 0; i < row.getChildCount(); i++) {
						View v = row.getChildAt(i);
						if (v.isSelected()) {
							hs.smoothScrollTo(Math.max(0, v.getLeft() - dp(24)), 0);
							break;
						}
					}
				}
			});
		}
	}

	private boolean heldAndTrue(@NonNull ChizuFilterModel.Group g, @NonNull ChizuFilterModel.Chip ch) {
		held(g, ch);
		return true;
	}

	private void addLine(@NonNull String id, @NonNull CharSequence label, @DrawableRes int icon, @ColorInt int ink,
						 @NonNull List<View> chips, boolean movable, @NonNull Map<String, Integer> scrolls) {
		Context c = getContext();
		TextView head = new TextView(c);
		head.setText(label);
		head.setTextColor(ink);
		head.setTypeface(Typeface.DEFAULT_BOLD);
		head.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_TEXT));
		head.setGravity(Gravity.CENTER_VERTICAL);
		head.setMaxLines(2);
		setIcon(head, icon, ink);
		head.setTag(R.id.chizu_fl_tag_group, id);
		if (movable) {
			head.setOnLongClickListener(v -> startLineDrag(v, id));
		} else {
			head.setOnLongClickListener(v -> {
				explain(label, c.getString(R.string.chizu_fl_group_fixed_help, label));
				return true;
			});
		}
		LinearLayout line = new LinearLayout(c);
		line.setTag(R.id.chizu_fl_tag_group, id);
		ViewGroup chipBox;
		if (mWide) {
			line.setOrientation(VERTICAL);
			line.addView(head, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
			ChizuFlow flow = new ChizuFlow(c);
			flow.setChildSpacing(dp(2));
			chipBox = flow;
			for (View v : chips) flow.addView(v);
			line.addView(flow, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		} else {
			line.setOrientation(HORIZONTAL);
			line.setGravity(Gravity.CENTER_VERTICAL);
			line.addView(head, new LayoutParams(dp(92), ViewGroup.LayoutParams.WRAP_CONTENT));
			HorizontalScrollView hs = new HorizontalScrollView(c);
			hs.setHorizontalScrollBarEnabled(false);
			ChizuFlow.clipAtEdge(hs);
			LinearLayout box = new LinearLayout(c);
			box.setOrientation(HORIZONTAL);
			box.setGravity(Gravity.CENTER_VERTICAL);
			for (View v : chips) {
				LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				lp.rightMargin = dp(1);
				box.addView(v, lp);
			}
			hs.addView(box);
			chipBox = box;
			line.addView(hs, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			mLineScrollers.put(id, hs);
			Integer sx = scrolls.get(id);
			if (sx != null && sx > 0) hs.post(() -> hs.scrollTo(sx, 0));
		}
		mLineChips.put(id, chipBox);
		LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.bottomMargin = dp(mWide ? 4 : 0);
		mLines.addView(line, lp);
	}

	// ---------------------------------------------------------------- held: what it does

	private void held(@NonNull ChizuFilterModel.Group g, @NonNull ChizuFilterModel.Chip ch) {
		if (mListener != null && mListener.onChipHeld(g, ch)) return;
		Context c = getContext();
		CharSequence what = ch.help != null ? ch.help
				: g.sort ? c.getString(R.string.chizu_fl_sort_help, ch.label)
				: c.getString(R.string.chizu_fl_chip_help, ch.label);
		explain(ch.label, what);
	}

	private void explain(@NonNull CharSequence title, @NonNull CharSequence what) {
		Context c = getContext();
		androidx.fragment.app.FragmentActivity activity = activity(c);
		if (activity == null || activity.isFinishing()) return;
		androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(activity)
				.setTitle(title)
				.setMessage(what + "\n\n" + c.getString(R.string.chizu_fl_drag_help))
				.setPositiveButton(R.string.shared_string_close, null)
				.setNegativeButton(R.string.chizu_fl_open_ui_page, (d, w) -> ChizuUiDialog.show(activity))
				.show();
		ChizuPills.styleDialog(dialog);
	}

	@Nullable
	private static androidx.fragment.app.FragmentActivity activity(@Nullable Context c) {
		while (c instanceof android.content.ContextWrapper) {
			if (c instanceof androidx.fragment.app.FragmentActivity) return (androidx.fragment.app.FragmentActivity) c;
			c = ((android.content.ContextWrapper) c).getBaseContext();
		}
		return null;
	}

	/** A plain pill of the fold-under's foot: a thin outline in the base colour, never a fill. */
	private void plainPill(@NonNull TextView t) {
		Context c = getContext();
		int base = ChizuFilterStyle.color(c, ChizuFilterStyle.BASE);
		t.setBackground(ChizuPills.drawable(c, base, ChizuFilterStyle.color(c, ChizuFilterStyle.PANEL_GROUND), false));
		t.setTextColor(base);
		t.setTextSize(TypedValue.COMPLEX_UNIT_PX, ChizuFilterStyle.px(c, ChizuFilterStyle.CHIP_TEXT) * 0.92f);
		t.setGravity(Gravity.CENTER_VERTICAL);
		t.setSingleLine(true);
		t.setPadding(dp(10), dp(4), dp(12), dp(4));
		t.setCompoundDrawablePadding(dp(4));
	}

	// ---------------------------------------------------------------- dragging

	private static final int KIND_CHIP = 0, KIND_PIN = 1, KIND_LINE = 2;

	private static final class Drag {
		int kind;
		String group;
		String chip;
		View view;
		boolean pinnable;
		float startX = Float.NaN, startY = Float.NaN;
		boolean moved;
		boolean overRow;
		boolean overPanel;
	}

	@Nullable
	private Drag mDrag;

	private boolean startChipDrag(@NonNull View v, @NonNull String group, @NonNull String chip, boolean pinnable) {
		Drag d = new Drag();
		d.kind = KIND_CHIP;
		d.group = group;
		d.chip = chip;
		d.view = v;
		d.pinnable = pinnable;
		return startDrag(v, d);
	}

	private boolean startPinDrag(@NonNull View v) {
		Object pin = v.getTag(R.id.chizu_fl_tag_pin);
		if (!(pin instanceof String)) return false;
		Drag d = new Drag();
		d.kind = KIND_PIN;
		d.chip = (String) pin;
		d.view = v;
		return startDrag(v, d);
	}

	private boolean startLineDrag(@NonNull View head, @NonNull String group) {
		View line = (View) head.getParent();
		Drag d = new Drag();
		d.kind = KIND_LINE;
		d.group = group;
		d.view = line;
		return startDrag(head, d);
	}

	private boolean startDrag(@NonNull View v, @NonNull Drag d) {
		mDrag = d;
		v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
		ClipData data = ClipData.newPlainText("filter", "");
		View.DragShadowBuilder shadow = new View.DragShadowBuilder(v);
		boolean ok;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
			ok = v.startDragAndDrop(data, shadow, d, 0);
		} else {
			//noinspection deprecation
			ok = v.startDrag(data, shadow, d, 0);
		}
		if (!ok) {
			mDrag = null;
			heldFromDrag(d);
		}
		return true;
	}

	@NonNull
	private Rect rectOf(@NonNull View v) {
		Rect r = new Rect();
		v.getDrawingRect(r);
		offsetDescendantRectToMyCoords(v, r);
		return r;
	}

	private boolean onDrag(View self, DragEvent e) {
		Drag d = mDrag;
		if (d == null || e.getLocalState() != d) return false;
		switch (e.getAction()) {
			case DragEvent.ACTION_DRAG_STARTED:
				return true;
			case DragEvent.ACTION_DRAG_LOCATION: {
				float x = e.getX(), y = e.getY();
				if (Float.isNaN(d.startX)) {
					d.startX = x;
					d.startY = y;
				}
				int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop() * 2;
				if (!d.moved && Math.hypot(x - d.startX, y - d.startY) > slop) {
					d.moved = true;
					d.view.setAlpha(0.35f);
				}
				if (d.moved) track(d, x, y);
				return true;
			}
			case DragEvent.ACTION_DROP:
				if (d.moved) commit(d);
				return true;
			case DragEvent.ACTION_DRAG_ENDED:
				d.view.setAlpha(1f);
				mDrag = null;
				if (!d.moved) {
					heldFromDrag(d);
				} else {
					render();
				}
				return true;
			default:
				return true;
		}
	}

	private void heldFromDrag(@NonNull Drag d) {
		Context c = getContext();
		ChizuFilterModel m = mModel;
		if (m == null) return;
		if (d.kind == KIND_LINE) {
			ChizuFilterModel.Group g = m.group(d.group);
			if (g != null) explain(g.label, c.getString(R.string.chizu_fl_group_help, g.label));
			return;
		}
		String gid = d.group, cid = d.chip;
		if (d.kind == KIND_PIN) {
			int cut = d.chip.indexOf(ChizuFilterPrefs.PIN_SEP);
			gid = d.chip.substring(0, cut);
			cid = d.chip.substring(cut + 1);
		}
		if (GROUP_STATE.equals(gid)) {
			ChizuFilterModel.State s = m.state(cid);
			if (s != null) explain(s.label, c.getString(R.string.chizu_fl_state_help, s.label));
			return;
		}
		ChizuFilterModel.Group g = m.group(gid);
		if (g == null) return;
		for (ChizuFilterModel.Chip ch : g.chips) {
			if (ch.id.equals(cid)) {
				held(g, ch);
				return;
			}
		}
	}

	private void track(@NonNull Drag d, float x, float y) {
		Rect row = rectOf(mRow);
		Rect panel = mPanel.getVisibility() == VISIBLE ? rectOf(mPanel) : new Rect();
		boolean overRow = row.contains((int) x, (int) y);
		boolean overPanel = panel.contains((int) x, (int) y);
		if (d.kind == KIND_CHIP) {
			setRowDropMark(overRow && d.pinnable);
			d.overRow = overRow && d.pinnable;
			ViewGroup box = mLineChips.get(d.group);
			if (box != null && !overRow) {
				Rect br = rectOf(box);
				// A line one finger high is hard to stay in; take the line's whole height band.
				if (y >= br.top - dp(6) && y <= br.bottom + dp(6)) {
					moveWithin(box, d.view, x, y, mWide);
					autoScroll(mLineScrollers.get(d.group), x);
				}
			}
		} else if (d.kind == KIND_PIN) {
			d.overPanel = overPanel || (!overRow && y > row.bottom);
			setPanelDropMark(d.overPanel);
			if (overRow) moveWithin(mTokens, d.view, x, y, false);
			if (overRow) autoScroll(mTokenScroll, x);
		} else if (d.kind == KIND_LINE) {
			for (int i = 0; i < mLines.getChildCount(); i++) {
				View line = mLines.getChildAt(i);
				if (line == d.view) continue;
				Object gid = line.getTag(R.id.chizu_fl_tag_group);
				if (GROUP_STATE.equals(gid) || isSortGroup(gid)) continue;
				Rect lr = rectOf(line);
				if (y >= lr.top && y <= lr.bottom) {
					int from = mLines.indexOfChild(d.view);
					mLines.removeView(d.view);
					mLines.addView(d.view, i > from ? i : i);
					break;
				}
			}
		}
	}

	private boolean isSortGroup(@Nullable Object gid) {
		if (!(gid instanceof String) || mModel == null) return false;
		ChizuFilterModel.Group g = mModel.group((String) gid);
		return g != null && g.sort;
	}

	/** Move the carried view to the place under the finger; the others make room. */
	private void moveWithin(@NonNull ViewGroup box, @NonNull View carried, float x, float y, boolean twoD) {
		int from = box.indexOfChild(carried);
		if (from < 0) return;
		for (int i = 0; i < box.getChildCount(); i++) {
			View v = box.getChildAt(i);
			if (v == carried) continue;
			// A fixed chip (“All”) keeps its place.
			if (v.getTag(R.id.chizu_fl_tag_chip) == null && v.getTag(R.id.chizu_fl_tag_pin) == null) continue;
			Rect r = rectOf(v);
			boolean hit = twoD ? r.contains((int) x, (int) y) : (x >= r.left && x <= r.right);
			if (hit) {
				ViewGroup.LayoutParams lp = carried.getLayoutParams();
				box.removeView(carried);
				box.addView(carried, i, lp);
				return;
			}
		}
	}

	private void autoScroll(@Nullable HorizontalScrollView hs, float x) {
		if (hs == null) return;
		Rect r = rectOf(hs);
		int edge = dp(28);
		if (x < r.left + edge) hs.scrollBy(-dp(10), 0);
		else if (x > r.right - edge) hs.scrollBy(dp(10), 0);
	}

	private void setRowDropMark(boolean on) {
		if (on) {
			Context c = getContext();
			mRow.setBackground(new ChizuGlowFrame(ChizuFilterStyle.color(c, ChizuFilterStyle.DROP_MARK),
					ChizuFilterStyle.px(c, ChizuFilterStyle.FRAME_OFF), -1, dp(1), 0, 0, null, true));
		} else {
			mRow.setBackground(null);
		}
	}

	private void setPanelDropMark(boolean on) {
		Context c = getContext();
		if (on) {
			mPanel.setBackground(new ChizuGlowFrame(ChizuFilterStyle.color(c, ChizuFilterStyle.DROP_MARK),
					ChizuFilterStyle.px(c, ChizuFilterStyle.FRAME_ON), ChizuFilterStyle.px(c, ChizuFilterStyle.PANEL_RADIUS), 0, 0, 0,
					ChizuFilterStyle.color(c, ChizuFilterStyle.PANEL_GROUND), true));
		} else {
			mPanel.setBackground(new ChizuGlowFrame(ChizuFilterStyle.color(c, ChizuFilterStyle.PANEL_FRAME),
					ChizuFilterStyle.px(c, ChizuFilterStyle.PANEL_FRAME_W), ChizuFilterStyle.px(c, ChizuFilterStyle.PANEL_RADIUS), 0, 0,
					0, ChizuFilterStyle.color(c, ChizuFilterStyle.PANEL_GROUND), false));
		}
	}

	private void commit(@NonNull Drag d) {
		Context c = getContext();
		ChizuFilterModel m = mModel;
		if (m == null) return;
		setRowDropMark(false);
		setPanelDropMark(false);
		if (d.kind == KIND_CHIP) {
			if (d.overRow) {
				List<String> pins = pins(m);
				String pin = ChizuFilterPrefs.pin(d.group, d.chip);
				if (!pins.contains(pin)) pins.add(pin);
				ChizuFilterPrefs.setPins(c, mScreen, pins);
				return;
			}
			ViewGroup box = mLineChips.get(d.group);
			if (box == null) return;
			List<String> order = new ArrayList<>();
			for (int i = 0; i < box.getChildCount(); i++) {
				Object id = box.getChildAt(i).getTag(R.id.chizu_fl_tag_chip);
				if (id instanceof String) order.add((String) id);
			}
			ChizuFilterPrefs.setChipOrder(c, mScreen, d.group, order);
		} else if (d.kind == KIND_PIN) {
			if (d.overPanel) {
				List<String> pins = pins(m);
				pins.remove(d.chip);
				ChizuFilterPrefs.setPins(c, mScreen, pins);
				return;
			}
			List<String> order = new ArrayList<>();
			for (int i = 0; i < mTokens.getChildCount(); i++) {
				Object id = mTokens.getChildAt(i).getTag(R.id.chizu_fl_tag_pin);
				if (id instanceof String) order.add((String) id);
			}
			// Pins that were not on view (their filter missing on this screen now) keep their place at the end.
			for (String p : pins(m)) if (!order.contains(p)) order.add(p);
			ChizuFilterPrefs.setPins(c, mScreen, order);
		} else if (d.kind == KIND_LINE) {
			List<String> order = new ArrayList<>();
			for (int i = 0; i < mLines.getChildCount(); i++) {
				Object id = mLines.getChildAt(i).getTag(R.id.chizu_fl_tag_group);
				if (id instanceof String && !GROUP_STATE.equals(id) && !isSortGroup(id)) order.add((String) id);
			}
			ChizuFilterPrefs.setGroupOrder(c, mScreen, order);
		}
	}

	/** Show or hide the share bar, the row and the fold-under together (a screen in a mode without filters). */
	public void setFiltersShown(boolean shown) {
		if (mFiltersShown == shown) return;
		mFiltersShown = shown;
		render();
	}
}
