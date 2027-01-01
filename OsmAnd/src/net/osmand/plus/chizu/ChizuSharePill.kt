package net.osmand.plus.chizu

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import net.osmand.plus.R

/**
 * 白い熊 地図 5.6.0+018, after 白い熊 書類管理 (skui/SkSharePill.kt): how a pill of the share dialog looks — what it is by
 * itself, this class, and what was changed on it in its editor, a [ChizuShareLinks.Edit], put together.
 *
 * A colour changes the glyph only, unless the frame and the text were switched on too. An app's own icon and the picture
 * a destination came with are never tinted. The small icon of the app at the lower right says where the item goes.
 */
class ChizuSharePill(
    /** Under which its place in the order, its edits and whether it is hidden are kept. */
    val key: String,
    val name: String,
    /** The icon of the app behind it; null when the app is gone. */
    private val app: Drawable?,
    /** For a direct target only. */
    val link: ChizuShareLinks.Link?
) {
    /** The app's icon, one of its own for each place: every place gives it other bounds. */
    fun appIcon(): Drawable? = app?.let { it.constantState?.newDrawable()?.mutate() ?: it }

    fun shownName(edit: ChizuShareLinks.Edit?): String = edit?.name ?: name

    fun icon(c: Context, edit: ChizuShareLinks.Edit?): Drawable {
        val glyph = edit?.icon
        val chosen = edit?.picture?.let { ChizuSharePicture.decode(c, it) }
        val picture = chosen ?: if (glyph == null) picture(c) else null
        val base = picture ?: if (glyph != null) glyph(c, glyphRes(glyph), edit.color) else ownIcon(c)
        val badge = if (glyph != null || picture != null) appIcon() else null
        // Nothing to add where the icon is the app's own already.
        return if (badge == null) base else ChizuShareIconDrawable(base, badge, ground(c))
    }

    /** The first icon the editor offers. */
    fun ownIcon(c: Context): Drawable = picture(c) ?: appIcon() ?: glyph(c, R.drawable.ic_action_gshare_dark, null)

    private fun picture(c: Context): Drawable? = link?.picture?.let { ChizuSharePicture.decode(c, it) }

    fun frameColor(c: Context, edit: ChizuShareLinks.Edit?): Int = edit?.color?.takeIf { edit.frame } ?: ChizuRoles.color(c, "pill_frame")

    fun textColor(c: Context, edit: ChizuShareLinks.Edit?): Int = edit?.color?.takeIf { edit.text } ?: ChizuRoles.color(c, "pill_text")

    companion object {
        /** The glyphs a pill can wear: the quick targets' of 書類管理, with the same keys in every app. */
        val GLYPHS: List<Pair<String, Int>> = listOf(
            "folder" to R.drawable.chizu_sg_folder,
            "move" to R.drawable.chizu_sg_move,
            "send" to R.drawable.chizu_sg_send,
            "terminal" to R.drawable.chizu_sg_terminal,
            "movie" to R.drawable.chizu_sg_movie,
            "video" to R.drawable.chizu_sg_video,
            "image" to R.drawable.chizu_sg_image,
            "camera" to R.drawable.chizu_sg_camera,
            "audio" to R.drawable.chizu_sg_audio,
            "book" to R.drawable.chizu_sg_book,
            "document" to R.drawable.chizu_sg_document,
            "archive" to R.drawable.chizu_sg_archive,
            "android" to R.drawable.chizu_sg_android,
            "download" to R.drawable.chizu_sg_download,
            "cloud" to R.drawable.chizu_sg_cloud,
            "computer" to R.drawable.chizu_sg_computer,
            "sd" to R.drawable.chizu_sg_sd,
            "lock" to R.drawable.chizu_sg_lock,
            "home" to R.drawable.chizu_sg_home,
            "work" to R.drawable.chizu_sg_work,
            "star" to R.drawable.chizu_sg_star,
            "heart" to R.drawable.chizu_sg_heart,
            "bookmark" to R.drawable.chizu_sg_bookmark,
            "person" to R.drawable.chizu_sg_person,
            "bolt" to R.drawable.chizu_sg_bolt,
        )

        /** The swatches of the editor, the same in every app. */
        val COLORS: IntArray = intArrayOf(
            0xFF3399FF.toInt(), 0xFFFFFF00.toInt(), 0xFF8C8C00.toInt(), 0xFFFF2222.toInt(), 0xFFFF8800.toInt(),
            0xFF33DD33.toInt(), 0xFF00DDEE.toInt(), 0xFFFFFFFF.toInt()
        )

        fun glyphRes(key: String): Int = GLYPHS.firstOrNull { it.first == key }?.second ?: GLYPHS.first().second

        /** The colour of a glyph with "Own colours". */
        fun glyphColor(c: Context): Int = ChizuRoles.color(c, "pill_text")

        fun glyph(c: Context, res: Int, color: Int?): Drawable =
            AppCompatResources.getDrawable(c, res)!!.mutate().apply { setTint(color ?: glyphColor(c)) }

        private fun ground(c: Context): Int = ColorUtils.compositeColors(
            ChizuRoles.color(c, "pill_ground"), ColorUtils.setAlphaComponent(ChizuRoles.color(c, "dialog_ground"), 255)
        )
    }
}

/** An icon with the small icon of an app at its lower right, on a disc of the ground. */
class ChizuShareIconDrawable(
    private val base: Drawable,
    private val app: Drawable,
    ground: Int
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ground }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height())
        if (size <= 0) {
            return
        }
        // The icon a little smaller than the bounds, so that the small one can stand out of it.
        val iconSize = Math.round(size * 0.86f)
        base.setBounds(b.left, b.top, b.left + iconSize, b.top + iconSize)
        base.draw(canvas)
        val diameter = size * 0.54f
        val left = b.left + size - diameter
        val top = b.top + size - diameter
        canvas.drawCircle(left + diameter / 2, top + diameter / 2, diameter / 2, fill)
        val inset = diameter * 0.08f
        app.setBounds(
            Math.round(left + inset), Math.round(top + inset),
            Math.round(left + diameter - inset), Math.round(top + diameter - inset)
        )
        app.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        base.alpha = alpha
        app.alpha = alpha
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = -1

    override fun getIntrinsicHeight(): Int = -1
}
