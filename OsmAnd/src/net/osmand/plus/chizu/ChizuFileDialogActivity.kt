package net.osmand.plus.chizu

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import net.osmand.plus.OsmandApplication
import net.osmand.plus.chizu.files.SkFileDialog
import net.osmand.plus.chizu.files.SkFileKind
import net.osmand.plus.chizu.files.SkFileMode
import net.osmand.plus.chizu.files.SkFiles
import net.osmand.plus.utils.AndroidUtils
import java.io.File
import java.util.Locale

/**
 * 白い熊 地図 5.6.0+017: the app's own file dialog as an answer to the intents of Android's picker, with nothing behind it, so
 * that the screen that asked stays in sight around it. Only [ChizuFiles.own] sends anything here; other apps cannot.
 */
class ChizuFileDialogActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        if (!SkFiles.allowed) { finish(); return } // the access was taken away meanwhile
        (application as OsmandApplication).localeHelper.setLanguage(this)

        val mode = when (intent.action) {
            Intent.ACTION_CREATE_DOCUMENT -> SkFileMode.SAVE
            Intent.ACTION_OPEN_DOCUMENT_TREE -> SkFileMode.DIRECTORY
            else -> SkFileMode.OPEN
        }
        val endings = intent.getStringArrayExtra(ChizuFiles.EXTRA_ENDINGS)?.map { ".$it" }
        val mimes = (intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList() ?: listOfNotNull(intent.type)).filter { it != "*/*" }
        val kind = when {
            endings != null -> SkFileKind { name -> endings.any { name.endsWith(it, ignoreCase = true) } }
            mimes.isNotEmpty() -> SkFileKind { name -> isOf(name, mimes) }
            else -> null
        }
        @Suppress("DEPRECATION") val start = SkFiles.directory(intent.getParcelableExtra<Uri>(DocumentsContract.EXTRA_INITIAL_URI))
        val what = intent.getIntExtra(ChizuFiles.EXTRA_WHAT, 0)
        val font = ChizuFonts.getGlobalTypeface()?.let { FontFamily(it) }

        setContentView(ComposeView(this).apply {
            setContent {
                CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = font)) {
                    SkFileDialog(
                        mode, start, what = if (what == 0) "" else getString(what), kind = kind,
                        pictures = mode == SkFileMode.OPEN && mimes.isNotEmpty() && mimes.all { it.startsWith("image/") || it.startsWith("video/") },
                        name = intent.getStringExtra(Intent.EXTRA_TITLE).orEmpty(), several = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false),
                        onDismiss = { close() },
                    ) { dir, names, _ -> answer(mode, dir, names) }
                }
            }
        })
    }

    private fun isOf(name: String, mimes: List<String>): Boolean {
        val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(SkFiles.ending(name))?.lowercase(Locale.ROOT) ?: return false
        return mimes.any { if (it.endsWith("/*")) type.startsWith(it.dropLast(1)) else type == it }
    }

    private fun answer(mode: SkFileMode, dir: File, names: List<String>) {
        val asPath = intent.getBooleanExtra(ChizuFiles.EXTRA_AS_PATH, false)
        val uris = when {
            mode == SkFileMode.DIRECTORY -> listOf(Uri.fromFile(dir))
            else -> names.map { File(dir, it) }.map { if (asPath) Uri.fromFile(it) else AndroidUtils.getUriForFile(this, it) }
        }
        // addressed to this app: a “file:” address may not leave it
        val data = Intent().setClass(this, javaClass)
        data.data = uris.first()
        if (uris.size > 1) data.clipData = ClipData.newRawUri(null, uris.first()).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        if (mode == SkFileMode.DIRECTORY) data.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        setResult(Activity.RESULT_OK, data)
        close()
    }

    private fun close() {
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }
}
