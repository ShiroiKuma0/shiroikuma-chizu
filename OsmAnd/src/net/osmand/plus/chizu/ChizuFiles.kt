package net.osmand.plus.chizu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.documentfile.provider.DocumentFile
import net.osmand.plus.R
import net.osmand.plus.chizu.files.SkFiles
import java.io.File

/**
 * 白い熊 地図 5.6.0+017: the one way to a file or a directory outside the app (black-yellow skill, “File dialog”). Every place
 * keeps asking in the words of Android's picker — an intent —, and [own] turns that intent to the app's own dialog where the
 * app may see all files; elsewhere it stays Android's, so that no action fails.
 *
 * What comes back is what the picker would give: a file as a content address that can be read and written. A directory is a
 * “file:” address, a plain path; [tree] and [create] take that form and the one of a directory chosen in Android's picker.
 */
object ChizuFiles {
    /** What the file or directory is for: the line under the dialog's title, a string resource. */
    const val EXTRA_WHAT = "chizu.files.what"
    /** What the names that can be taken end in; without it the intent's types decide. */
    const val EXTRA_ENDINGS = "chizu.files.endings"
    /** Files are wanted as “file:” addresses, which may be kept: attached media are linked where they lie. */
    const val EXTRA_AS_PATH = "chizu.files.as_path"

    private val PICKS = setOf(Intent.ACTION_OPEN_DOCUMENT, Intent.ACTION_CREATE_DOCUMENT, Intent.ACTION_OPEN_DOCUMENT_TREE)

    /** Whether the app draws the dialog itself. */
    @JvmStatic
    val isOwn: Boolean get() = SkFiles.allowed

    /** [intent] with what it asks for. */
    @JvmStatic
    fun asking(intent: Intent, @StringRes what: Int, vararg endings: String): Intent = intent.apply {
        putExtra(EXTRA_WHAT, what)
        if (endings.isNotEmpty()) putExtra(EXTRA_ENDINGS, endings.toList().toTypedArray())
    }

    @JvmStatic
    fun tracks(intent: Intent): Intent = asking(intent, if (intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)) R.string.chizu_files_what_tracks else R.string.chizu_files_what_track, "gpx", "kml", "kmz")

    @JvmStatic
    fun favorites(intent: Intent): Intent = asking(intent, R.string.chizu_files_what_favorites, "gpx", "kml", "kmz", "zip")

    /** Pictures and videos, from the camera's directory on. */
    @JvmStatic
    fun gallery(intent: Intent): Intent = asking(intent, R.string.chizu_files_what_pictures).apply {
        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
        putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.fromFile(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)))
    }

    /** The intent to start: to the app's own dialog, or as it came where that cannot be, or where it asks for no file at all. */
    @JvmStatic
    fun own(context: Context, intent: Intent): Intent {
        if (intent.component != null || intent.action !in PICKS) return intent
        if (isOwn) return Intent(intent).setClass(context, ChizuFileDialogActivity::class.java)
        @Suppress("DEPRECATION") val at = intent.getParcelableExtra<Uri>(DocumentsContract.EXTRA_INITIAL_URI) ?: return intent
        val begin = SkFiles.begin(at)
        return Intent(intent).apply { if (begin == null) removeExtra(DocumentsContract.EXTRA_INITIAL_URI) else putExtra(DocumentsContract.EXTRA_INITIAL_URI, begin) }
    }

    // ------------------------------------------------------------------ a chosen directory, in either form

    /** The path of a “file:” address, else null. */
    @JvmStatic
    fun path(uri: Uri?): File? = uri?.takeIf { it.scheme == "file" }?.path?.let { File(it) }

    @JvmStatic
    fun tree(context: Context, uri: Uri): DocumentFile? = path(uri)?.let { DocumentFile.fromFile(it) } ?: DocumentFile.fromTreeUri(context, uri)

    /** A new file called [name] in [dir]. A name that is taken gets a number; a plain path keeps its ending, whatever [mime] says. */
    @JvmStatic
    fun create(dir: DocumentFile, mime: String, name: String): DocumentFile? {
        val parent = path(dir.uri) ?: return dir.createFile(mime, name)
        val file = File(parent, SkFiles.free(name) { File(parent, it).exists() })
        return if (runCatching { file.createNewFile() }.getOrDefault(false)) DocumentFile.fromFile(file) else null
    }

    /** The directory as it is read: its path where it has one, “/sdcard” for the phone's own storage. */
    @JvmStatic
    fun label(uri: Uri): String {
        val path = SkFiles.directory(uri)?.path ?: return SkFiles.label(uri.toString())
        val own = Environment.getExternalStorageDirectory().path
        return if (path == own || path.startsWith("$own/")) "/sdcard" + path.removePrefix(own) else path
    }

    /** Whether [file] lies in one of the subdirectories [inside] of the chosen directory [tree], which is a plain path. */
    @JvmStatic
    fun isIn(tree: Uri?, file: File, inside: List<String>): Boolean {
        val root = path(tree) ?: return false
        return inside.any { file.parentFile == File(root, it) }
    }

    // ------------------------------------------------------------------ for registerForActivityResult

    class OpenTree(@param:StringRes private val what: Int) : ActivityResultContracts.OpenDocumentTree() {
        override fun createIntent(context: Context, input: Uri?): Intent = own(context, asking(super.createIntent(context, input), what))
    }

    /** A file that is kept by its path and read again later. */
    class OpenPath(@param:StringRes private val what: Int, private vararg val endings: String) : ActivityResultContracts.OpenDocument() {
        override fun createIntent(context: Context, input: Array<String>): Intent = own(context, asking(super.createIntent(context, input), what, *endings).putExtra(EXTRA_AS_PATH, true))
    }

    class OpenFile(@param:StringRes private val what: Int, private vararg val endings: String) : ActivityResultContracts.OpenDocument() {
        override fun createIntent(context: Context, input: Array<String>): Intent = own(context, asking(super.createIntent(context, input), what, *endings))
    }
}
