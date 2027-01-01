package net.osmand.plus.chizu;

import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.osmand.PlatformUtil;
import net.osmand.plus.R;

/**
 * 白い熊 地図 5.6.0+014, after 白い熊 記事: the direct targets of the share panel, a place inside another app such as one paired device
 * of 魔法絨毯, and the apps hidden from it. The contract between the 白い熊 apps is written down in
 * 書類管理's skui/SkShareDestination.kt: an app that answers ACTION_PICK lets one of its destinations be
 * chosen and gives back an opaque text, which goes with every later share.
 */
public final class ChizuShareLinks {
	private ChizuShareLinks() {}

	// Both named in the manifest's queries.
	static final String ACTION_PICK = "shiroikuma.action.PICK_SHARE_DESTINATION";
	static final String ACTION_SEND_TO = "shiroikuma.action.SEND_TO_DESTINATION";
	static final String EXTRA_DESTINATION = "shiroikuma.extra.SHARE_DESTINATION";
	static final String EXTRA_LABEL = "shiroikuma.extra.SHARE_DESTINATION_LABEL";
	static final String EXTRA_ICON = "shiroikuma.extra.SHARE_DESTINATION_ICON";           // a small PNG, as bytes
	static final String EXTRA_PROTECTED = "shiroikuma.extra.SHARE_DESTINATION_PROTECTED"; // a protected contact
	private static final String TAKES_TEXT = "shiroikuma.share.TEXT";                     // meta-data of ACTION_SEND_TO

	// in the UI page's own file, so they travel in its export
	private static final String LINKS = "share_links", HIDDEN = "share_hidden", ORDER = "share_order", EDITS = "share_edits";

	static android.content.SharedPreferences prefs(Context c) {
		return c.getApplicationContext().getSharedPreferences(ChizuTheme.PREFS_NAME, Context.MODE_PRIVATE);
	}

	/**
	 * A direct target. Name and picture are what the other app called it and gave with it; what was changed
	 * in the editor is an {@link Edit}. The picture is a small PNG in Base64, so that it travels in the export.
	 */
	public static final class Link {
		public final String app, destination, name;
		@Nullable public final String picture;
		Link(String app, String destination, String name, @Nullable String picture) {
			this.app = app;
			this.destination = destination;
			this.name = name;
			this.picture = picture;
		}
		public String key() { return "link:" + app + ":" + destination; }
	}

	/** What was changed on a pill in its editor, only what differs from the pill as it is by itself; null is its own. */
	public static final class Edit {
		@Nullable public final String name, icon;   // the icon is a key of ChizuSharePill.GLYPHS
		@Nullable public final Integer color;
		public final boolean frame, text;           // whether they take the colour too
		@Nullable public final String picture;      // in the icon's place: a PNG in Base64, see ChizuSharePicture
		public final boolean isAppIcon;             // the picture is an app's icon
		public Edit(@Nullable String name, @Nullable String icon, @Nullable Integer color, boolean frame, boolean text,
				@Nullable String picture, boolean isAppIcon) {
			this.name = name;
			this.icon = icon;
			this.color = color;
			this.frame = color != null && frame;
			this.text = color != null && text;
			this.picture = picture;
			this.isAppIcon = picture != null && isAppIcon;
		}
		public boolean isChanged() { return name != null || icon != null || color != null || picture != null; }
	}

	static List<Link> all(Context c) {
		final List<Link> out = new ArrayList<>();
		try {
			final JSONArray a = new JSONArray(prefs(c).getString(LINKS, "[]"));
			for (int i = 0; i < a.length(); i++) {
				final JSONObject o = a.getJSONObject(i);
				out.add(new Link(o.getString("app"), o.getString("destination"), o.optString("name"), o.isNull("picture") ? null : o.optString("picture")));
			}
		} catch (JSONException e) {
			PlatformUtil.getLog(ChizuShareLinks.class).error("share links unreadable", e);
		}
		return out;
	}

	private static String linksText(List<Link> links) throws JSONException {
		final JSONArray a = new JSONArray();
		for (Link l : links)
			a.put(new JSONObject().put("app", l.app).put("destination", l.destination).put("name", l.name).putOpt("picture", l.picture));
		return a.toString();
	}

	// ---- the order and the edits, both by the key of the pill ----------------------------------

	static List<String> order(Context c) { return list(c, ORDER); }

	static void setOrder(Context c, List<String> keys) { prefs(c).edit().putString(ORDER, new JSONArray(keys).toString()).apply(); }

	static void clearOrder(Context c) { prefs(c).edit().remove(ORDER).apply(); }

	/** The edits. That of an app that is gone stays: it may come back. */
	public static Map<String, Edit> edits(Context c) {
		final Map<String, Edit> out = new LinkedHashMap<>();
		try {
			final JSONObject all = new JSONObject(prefs(c).getString(EDITS, "{}"));
			for (Iterator<String> i = all.keys(); i.hasNext(); ) {
				final String key = i.next();
				final JSONObject o = all.getJSONObject(key);
				out.put(key, new Edit(o.has("name") ? o.getString("name") : null, o.has("icon") ? o.getString("icon") : null,
						o.has("color") ? o.getInt("color") : null, o.optBoolean("frame"), o.optBoolean("text"),
						o.has("picture") ? o.getString("picture") : null, o.optBoolean("appIcon")));
			}
		} catch (JSONException e) {
			PlatformUtil.getLog(ChizuShareLinks.class).error("share edits unreadable", e);
		}
		return out;
	}

	private static String editsText(Map<String, Edit> edits) throws JSONException {
		final JSONObject all = new JSONObject();
		for (Map.Entry<String, Edit> e : edits.entrySet()) {
			final Edit d = e.getValue();
			final JSONObject o = new JSONObject().putOpt("name", d.name).putOpt("icon", d.icon).putOpt("color", d.color).putOpt("picture", d.picture);
			if (d.frame)
				o.put("frame", true);
			if (d.text)
				o.put("text", true);
			if (d.isAppIcon)
				o.put("appIcon", true);
			all.put(e.getKey(), o);
		}
		return all.toString();
	}

	public static void setEdit(Context c, String key, @Nullable Edit edit) {
		final Map<String, Edit> edits = edits(c);
		if (edit == null)
			edits.remove(key);
		else
			edits.put(key, edit);
		write(c, all(c), order(c), edits);
	}

	/**
	 * Puts the link in the place of the one with {@code oldKey}, or before all others when that is null. With
	 * another destination the key is another one: its place and its edits move along, all in one write.
	 * False, and nothing written, when another pill has that destination already.
	 */
	public static boolean save(Context c, @Nullable String oldKey, Link link, @Nullable Edit edit) {
		final String key = link.key();
		final List<Link> links = all(c);
		int at = -1;
		for (int i = 0; i < links.size(); i++) {
			final String k = links.get(i).key();
			if (k.equals(key) && !key.equals(oldKey))
				return false;
			if (k.equals(oldKey))
				at = i;
		}
		if (at < 0)
			links.add(link);
		else
			links.set(at, link);
		final List<String> order = order(c);
		if (!key.equals(oldKey)) {
			order.remove(key);
			final int place = oldKey == null ? -1 : order.indexOf(oldKey);
			if (place >= 0)
				order.set(place, key);
			else if (oldKey == null)
				order.add(0, key);   // a new one stands first
		}
		final Map<String, Edit> edits = edits(c);
		edits.remove(key);
		if (oldKey != null)
			edits.remove(oldKey);
		if (edit != null)
			edits.put(key, edit);
		write(c, links, order, edits);
		return true;
	}

	static void remove(Context c, Link link) {
		final List<Link> links = all(c);
		for (int i = links.size() - 1; i >= 0; i--)
			if (links.get(i).key().equals(link.key()))
				links.remove(i);
		final List<String> order = order(c);
		order.remove(link.key());
		final Map<String, Edit> edits = edits(c);
		edits.remove(link.key());
		write(c, links, order, edits);
	}

	private static void write(Context c, List<Link> links, List<String> order, Map<String, Edit> edits) {
		try {
			prefs(c).edit().putString(LINKS, linksText(links)).putString(ORDER, new JSONArray(order).toString())
					.putString(EDITS, editsText(edits)).apply();
		} catch (JSONException e) {
			PlatformUtil.getLog(ChizuShareLinks.class).error("share pills not written", e);
		}
	}

	// ---- hidden apps ---------------------------------------------------------------------------

	static List<String> hidden(Context c) { return list(c, HIDDEN); }

	private static List<String> list(Context c, String name) {
		final List<String> out = new ArrayList<>();
		try {
			final JSONArray a = new JSONArray(prefs(c).getString(name, "[]"));
			for (int i = 0; i < a.length(); i++)
				out.add(a.getString(i));
		} catch (JSONException e) {
			out.clear();
		}
		return out;
	}

	static void setHidden(Context c, String component, boolean hide) {
		final List<String> list = hidden(c);
		list.remove(component);
		if (hide)
			list.add(component);
		prefs(c).edit().putString(HIDDEN, new JSONArray(list).toString()).apply();
	}

	// ---- the other app -------------------------------------------------------------------------

	/** The apps that have places of their own to offer: package and name. */
	static Map<String, String> offering(Context c) {
		final PackageManager pm = c.getPackageManager();
		final Map<String, String> out = new LinkedHashMap<>();
		for (ResolveInfo i : pm.queryIntentActivities(new Intent(ACTION_PICK), PackageManager.MATCH_DEFAULT_ONLY))
			if (i.activityInfo.exported && !i.activityInfo.packageName.equals(c.getPackageName()))
				out.put(i.activityInfo.packageName, i.activityInfo.applicationInfo.loadLabel(pm).toString());
		return out;
	}

	/** One destination, as the other app answered. */
	public static final class Picked {
		public final Link link;
		public final boolean isProtected;
		Picked(Link link, boolean isProtected) {
			this.link = link;
			this.isProtected = isProtected;
		}
	}

	public interface OnPicked { void picked(@NonNull Picked picked); }

	/** Opens the app's own chooser, on {@code current} where there is one. Nothing chosen: nothing is called. */
	public static void pick(@NonNull ComponentActivity activity, @NonNull String app, @Nullable String current, @NonNull OnPicked then) {
		final ActivityResultLauncher<?>[] launcher = new ActivityResultLauncher<?>[1];
		final ActivityResultLauncher<Intent> l = activity.getActivityResultRegistry().register(
				"sk_share_pick_" + System.nanoTime(), new ActivityResultContracts.StartActivityForResult(), result -> {
					launcher[0].unregister();
					final Intent data = result.getData();
					final String destination = data == null ? null : data.getStringExtra(EXTRA_DESTINATION);
					if (result.getResultCode() != android.app.Activity.RESULT_OK || destination == null || destination.isEmpty())
						return;
					final String label = data.getStringExtra(EXTRA_LABEL);
					then.picked(new Picked(new Link(app, destination,
							label == null || label.trim().isEmpty() ? activity.getString(R.string.chizu_share_unnamed) : label,
							picture(data.getByteArrayExtra(EXTRA_ICON))), data.getBooleanExtra(EXTRA_PROTECTED, false)));
				});
		launcher[0] = l;
		final Intent ask = new Intent(ACTION_PICK).setPackage(app);
		if (current != null)
			ask.putExtra(EXTRA_DESTINATION, current);
		try {
			l.launch(ask);
		} catch (android.content.ActivityNotFoundException | SecurityException e) {
			l.unregister();
			((net.osmand.plus.OsmandApplication) activity.getApplicationContext()).showToastMessage(R.string.chizu_share_app_gone);
		}
	}

	// The picture comes from another app: its size is looked at before it is decoded, and what is kept is
	// encoded anew. One that is not as agreed is left out.
	@Nullable
	private static String picture(@Nullable byte[] bytes) {
		if (bytes == null || bytes.length == 0 || bytes.length > 128 * 1024)
			return null;
		try {
			final BitmapFactory.Options size = new BitmapFactory.Options();
			size.inJustDecodeBounds = true;
			BitmapFactory.decodeByteArray(bytes, 0, bytes.length, size);
			if (!"image/png".equals(size.outMimeType) || size.outWidth < 1 || size.outWidth > 96 || size.outHeight < 1 || size.outHeight > 96)
				return null;
			final Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
			if (bitmap == null)
				return null;
			final ByteArrayOutputStream out = new ByteArrayOutputStream();
			bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
			return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** The intent that sends a text or link as it is; null when the app does not say that it takes one. */
	@Nullable
	static Intent sendingText(Context c, Link link, @NonNull Intent send) {
		final Intent intent = new Intent(ACTION_SEND_TO).setPackage(link.app).setType("text/plain");
		for (ResolveInfo i : c.getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY | PackageManager.GET_META_DATA)) {
			if (!i.activityInfo.exported || i.activityInfo.metaData == null || !i.activityInfo.metaData.getBoolean(TAKES_TEXT))
				continue;
			intent.setComponent(new ComponentName(i.activityInfo.packageName, i.activityInfo.name));
			intent.putExtra(EXTRA_DESTINATION, link.destination);
			intent.putExtra(Intent.EXTRA_TEXT, String.valueOf(send.getCharSequenceExtra(Intent.EXTRA_TEXT)));
			if (send.hasExtra(Intent.EXTRA_SUBJECT))
				intent.putExtra(Intent.EXTRA_SUBJECT, send.getStringExtra(Intent.EXTRA_SUBJECT));
			return intent;
		}
		return null;
	}

	/** The intent that sends files to the target at once; null when the app is gone. */
	static Intent sending(Context c, Link link, ArrayList<Uri> files, String type) {
		// First the app's own small dialog over our screen, else its ordinary share.
		final String share = files.size() > 1 ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND;
		for (String action : new String[]{ ACTION_SEND_TO, share }) {
			final Intent intent = new Intent(action).setPackage(link.app).setType(type);
			for (ResolveInfo i : c.getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)) {
				if (!i.activityInfo.exported)
					continue;
				intent.setComponent(new ComponentName(i.activityInfo.packageName, i.activityInfo.name));
				intent.putExtra(EXTRA_DESTINATION, link.destination);
				if (files.size() > 1)
					intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, files);
				else
					intent.putExtra(Intent.EXTRA_STREAM, files.get(0));
				// The system fills the clip data for its own send actions only, and the right to
				// read goes by the clip data.
				final ClipData clip = ClipData.newRawUri("", files.get(0));
				for (Uri file : files.subList(1, files.size()))
					clip.addItem(new ClipData.Item(file));
				intent.setClipData(clip);
				return intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			}
		}
		return null;
	}

	// ---- the files -----------------------------------------------------------------------------

	/** A place in the cache for a file on its way; those of earlier days are cleared away. */
	static File outgoing(Context c, String name) {
		final File root = new File(c.getCacheDir(), "share");
		final long now = System.currentTimeMillis();
		final File[] old = root.listFiles();
		if (old != null)
			for (File d : old)
				if (now - d.lastModified() > 24 * 3600 * 1000L) {
					final File[] files = d.listFiles();
					if (files != null)
						for (File f : files)
							f.delete();
					d.delete();
				}
		final File dir = new File(root, String.valueOf(now));
		dir.mkdirs();
		return new File(dir, name);
	}

	/** An address becomes a small page that leads to it, so that a tap opens it; other text stays text. */
	static File textFile(Context c, String title, String text) throws IOException {
		final String t = text.trim();
		final boolean address = t.matches("(?i)https?://\\S+");
		String name = (title == null || title.trim().isEmpty() ? c.getString(R.string.app_name) : title.trim())
				.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
		if (name.codePointCount(0, name.length()) > 60)
			name = name.substring(0, name.offsetByCodePoints(0, 60)).trim() + "…";
		final String content;
		if (address) {
			final String url = android.text.TextUtils.htmlEncode(t), head = android.text.TextUtils.htmlEncode(title == null ? t : title);
			content = "<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>" + head + "</title>"
					+ "<meta http-equiv=\"refresh\" content=\"0;url=" + url + "\"></head>\n<body><p>" + head
					+ "</p><p><a href=\"" + url + "\">" + url + "</a></p></body></html>\n";
		} else
			content = text;
		final File file = outgoing(c, name + (address ? ".html" : ".txt"));
		try (OutputStream out = new FileOutputStream(file)) {
			out.write(content.getBytes(StandardCharsets.UTF_8));
		}
		return file;
	}

	static Uri uri(Context c, File file) { return androidx.core.content.FileProvider.getUriForFile(c, c.getPackageName() + ".fileprovider", file); }
}
