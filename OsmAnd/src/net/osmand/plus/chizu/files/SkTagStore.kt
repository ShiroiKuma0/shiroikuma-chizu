package net.osmand.plus.chizu.files

import android.content.Context
import java.io.File

/**
 * The tag list: an Org file that all of 白い熊's apps share ([SkTagList] reads it); its path is a setting of the UI page. This
 * app only reads it. Without it the search works, but other words do not find a tag.
 */
object SkTagStore {
    private const val PATH = "chizu_files_tag_list"

    private var kept: List<SkTag> = emptyList()
    private var keptOf = ""

    private fun prefs(context: Context) = context.getSharedPreferences(SkUi.APP_PREFS, Context.MODE_PRIVATE)

    @JvmStatic
    fun path(context: Context): String = prefs(context).getString(PATH, "").orEmpty()

    @JvmStatic
    fun store(context: Context, to: String) = prefs(context).edit().putString(PATH, to).apply()

    /** The tags of the list, read again when the file has changed; empty without one. Not for the main thread. */
    @Synchronized
    fun tags(context: Context): List<SkTag> {
        val path = path(context).ifEmpty { return emptyList() }
        val file = File(path)
        val state = "$path|${file.length()}|${file.lastModified()}"
        if (state != keptOf) { kept = runCatching { SkTagList.parse(file.readText()) }.getOrDefault(emptyList()); keptOf = state }
        return kept
    }
}
