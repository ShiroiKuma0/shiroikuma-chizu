package net.osmand.plus.chizu

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import net.osmand.plus.OsmandApplication
import net.osmand.plus.R
import kotlin.concurrent.thread

/**
 * 白い熊 地図 5.6.0+018, after 白い熊 書類管理 (skui/SkShareEditor.kt), the reference for apps built with Views: the editor of a
 * pill of the share dialog — "Edit…" in the menu of a long press. Everything open, nothing behind a further tap.
 *
 * It opens by itself, on a target that is not saved yet, when the app that was asked for a destination says that it is a
 * protected one: Cancel then keeps nothing of it. Nothing is written before Save. "Reset" puts the form back to how the
 * pill is by itself.
 */
class ChizuShareEditor(
    private val activity: ComponentActivity,
    private var pill: ChizuSharePill,
    /** A direct target that is not in the dialog yet. */
    private val isNew: Boolean,
    isProtected: Boolean,
    private val onSaved: Runnable
) {
    private val density = activity.resources.displayMetrics.density
    private fun dp(value: Int) = Math.round(value * density)

    private fun role(key: String) = ChizuRoles.color(activity, key)
    private fun toast(text: Int) = (activity.applicationContext as OsmandApplication).showToastMessage(text)

    private val oldKey = pill.key

    private var icon: String?
    private var color: Int?
    private var colorsFrame: Boolean
    private var colorsText: Boolean

    // The icon of some app or a picture of one's own (ChizuSharePicture), in the place of [icon].
    private var picture: String?
    private var isAppIcon: Boolean

    private val note = TextView(activity)
    private val preview = FrameLayout(activity)
    private val sendTo = FrameLayout(activity)
    private val nameEdit = EditText(activity)
    private val icons = ChizuFlow(activity)
    private val otherIcons = ChizuFlow(activity)
    private val colors = LinearLayout(activity)
    private val frameSwitch = ChizuSwitch(activity, null)
    private val textSwitch = ChizuSwitch(activity, null)
    private val frameRow = switchRow(frameSwitch, R.string.chizu_share_color_frame)
    private val textRow = switchRow(textSwitch, R.string.chizu_share_color_text)
    private val resetPill = Button(activity)
    private val dialog: AlertDialog

    init {
        val edit = if (isNew) null else ChizuShareLinks.edits(activity)[pill.key]
        icon = edit?.icon
        color = edit?.color
        colorsFrame = edit?.frame ?: false
        colorsText = edit?.text ?: false
        picture = edit?.picture
        isAppIcon = edit?.isAppIcon ?: false

        note.setText(R.string.chizu_share_protected)
        note.textSize = 14f
        val noteColor = role("dialog_caution")
        note.setTextColor(noteColor)
        note.setPadding(dp(12), dp(8), dp(12), dp(8))
        note.background = box(noteColor, 1.25f)
        ChizuRowIcons.set(note, R.drawable.chizu_sg_lock, noteColor, true)
        note.isVisible = isProtected

        nameEdit.apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setSingleLine()
            textSize = 17f
            setPadding(dp(12), dp(9), dp(12), dp(9))
            fun frame(isFocused: Boolean) {
                background = box(role("pill_frame"), if (isFocused) 2f else 1.25f)
            }
            frame(false)
            setOnFocusChangeListener { _, hasFocus -> frame(hasFocus) }
            setText(pill.shownName(edit))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) = refresh()
            })
        }
        frameSwitch.isChecked = colorsFrame
        textSwitch.isChecked = colorsText
        frameSwitch.setOnCheckedChangeListener { _, isOn ->
            colorsFrame = isOn
            refresh()
        }
        textSwitch.setOnCheckedChangeListener { _, isOn ->
            colorsText = isOn
            refresh()
        }

        icons.setChildSpacing(dp(6))
        icons.setLineSpacing(dp(6))
        otherIcons.setChildSpacing(dp(8))
        otherIcons.setLineSpacing(dp(8))
        colors.gravity = Gravity.CENTER_VERTICAL
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), dp(8))
            // The first field is not to open the keyboard by itself.
            isFocusableInTouchMode = true
            addView(note, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(preview)
            if (pill.link != null) {
                addView(caption(R.string.chizu_share_send_to))
                addView(sendTo)
            }
            addView(caption(R.string.shared_string_name))
            addView(nameEdit, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(caption(R.string.shared_string_icon))
            addView(icons, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(otherIcons, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
            addView(caption(R.string.shared_string_color))
            addView(
                HorizontalScrollView(activity).apply {
                    isHorizontalScrollBarEnabled = false
                    ChizuFlow.clipAtEdge(this)
                    addView(colors)
                }
            )
            addView(frameRow)
            addView(textRow)
        }
        // What does not fit scrolls, the foot stays.
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(
                ScrollView(activity).apply { addView(form) },
                LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f)
            )
            addView(buildFoot(), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        rebuildSendTo()
        rebuildIcons()
        rebuildColors()
        refresh()
        dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.chizu_share_editor_title)
            .setIcon(ChizuSharePill.glyph(activity, R.drawable.ic_action_edit_dark, role("dialog_title")))
            .setView(content)
            .show()
    }

    // --- Parts ---

    private fun box(frame: Int, widthDp: Float): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = 14 * density
            setColor(Color.TRANSPARENT)
            setStroke(maxOf(1, Math.round(widthDp * density)), frame)
        }

    private fun roundSwatch(color: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(maxOf(1, dp(1)), role("swatch_frame"))
        }

    private fun pillBackground(frame: Int, ground: Int, main: Boolean = false): Drawable =
        ChizuPills.drawable(activity, frame, ground, main)

    private fun caption(textRes: Int) = TextView(activity).apply {
        setText(textRes)
        textSize = 13f
        setTextColor(role("dialog_note"))
        setPadding(0, dp(12), 0, dp(4))
    }

    private fun switchRow(switch: ChizuSwitch, textRes: Int): View {
        switch.minHeight = 0
        switch.minimumHeight = 0
        return LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
            addView(switch)
            addView(
                TextView(activity).apply {
                    setText(textRes)
                    textSize = 16f
                    setTextColor(role("dialog_text"))
                    setPaddingRelative(dp(12), 0, 0, 0)
                }
            )
            setOnClickListener { if (switch.isEnabled) switch.toggle() }
        }
    }

    private fun buildFoot(): View {
        resetPill.setText(R.string.shared_string_reset)
        val cancelPill = Button(activity).apply { setText(R.string.shared_string_cancel) }
        val savePill = Button(activity).apply {
            setText(if (isNew) R.string.shared_string_add else R.string.shared_string_save)
        }
        for (each in listOf(resetPill, cancelPill, savePill)) {
            each.textSize = 14f
            each.maxLines = 1
            each.gravity = Gravity.CENTER
            ChizuPills.stylePill(each, each === savePill, false)
            each.minWidth = 0
            each.minimumWidth = 0
            each.minHeight = 0
            each.minimumHeight = 0
            // our pills are drawn 3 dp inside the button: taken off the distances here and in the foot
            each.setPadding(dp(21), dp(12), dp(21), dp(12))
        }
        resetPill.setOnClickListener { reset() }
        cancelPill.setOnClickListener { dialog.dismiss() }
        savePill.setOnClickListener { save() }
        return Foot(activity, resetPill, cancelPill, savePill).apply {
            setPadding(dp(17), dp(5), dp(17), dp(13))
        }
    }

    private fun rebuildSendTo() {
        val link = pill.link ?: return
        sendTo.removeAllViews()
        sendTo.addView(
            LinearLayout(activity).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPaddingRelative(dp(12), dp(7), dp(14), dp(7))
                background = pillBackground(role("pill_frame"), role("pill_ground")
                )
                addView(
                    ImageView(activity).apply {
                        setImageDrawable(
                            pill.appIcon() ?: ChizuSharePill.glyph(
                                activity, R.drawable.ic_action_gshare_dark, null
                            )
                        )
                    },
                    LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8) }
                )
                addView(
                    TextView(activity).apply {
                        text = link.name
                        textSize = 15f
                        setSingleLine()
                        ellipsize = TextUtils.TruncateAt.END
                        setTextColor(role("pill_text"))
                    },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                )
                addView(
                    TextView(activity).apply {
                        text = "›"
                        textSize = 20f
                        setTextColor(role("pill_text"))
                    }
                )
                setOnClickListener { chooseDestination(link) }
            }
        )
    }

    private fun rebuildIcons() {
        icons.removeAllViews()
        for (key in listOf(null) + ChizuSharePill.GLYPHS.map { it.first }) {
            val isChosen = picture == null && key == icon
            icons.addView(
                ImageView(activity).apply {
                    setImageDrawable(
                        if (key == null) {
                            pill.ownIcon(activity)
                        } else {
                            ChizuSharePill.glyph(activity, ChizuSharePill.glyphRes(key), color)
                        }
                    )
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setPadding(dp(9), dp(9), dp(9), dp(9))
                    background = GradientDrawable().apply {
                        cornerRadius = 10 * density
                        setColor(Color.TRANSPARENT)
                        setStroke(
                            dp(if (isChosen) 3 else 1),
                            role(if (isChosen) "pill_frame" else "swatch_frame")
                        )
                    }
                    isSelected = isChosen
                    setOnClickListener {
                        icon = key
                        picture = null
                        rebuildIcons()
                        rebuildColors()
                        refresh()
                    }
                },
                ViewGroup.LayoutParams(dp(44), dp(44))
            )
        }
        otherIcons.removeAllViews()
        otherIcons.addView(
            otherIconPill(R.string.chizu_share_app_icon, R.drawable.chizu_sg_android, isAppIcon) {
                ChizuAppPicker(activity) { takePicture(ChizuSharePicture.ofIcon(it), true) }
            }
        )
        otherIcons.addView(
            otherIconPill(R.string.chizu_share_picture, R.drawable.chizu_sg_image, !isAppIcon) { choosePicture() }
        )
    }

    // The one in use wears what was chosen.
    private fun otherIconPill(textRes: Int, iconRes: Int, isItsKind: Boolean, onClick: () -> Unit): View {
        val chosen = picture?.takeIf { isItsKind }?.let { ChizuSharePicture.decode(activity, it) }
        return LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(dp(12), dp(7), dp(14), dp(7))
            background = pillBackground(role("pill_frame"), role("pill_ground"), chosen != null)
            addView(
                ImageView(activity).apply { setImageDrawable(chosen ?: ChizuSharePill.glyph(activity, iconRes, null)) },
                LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8) }
            )
            addView(
                TextView(activity).apply {
                    setText(textRes)
                    textSize = 15f
                    setTextColor(role("pill_text"))
                    if (chosen != null) setTypeface(typeface, Typeface.BOLD)
                }
            )
            addView(
                TextView(activity).apply {
                    text = "›"
                    textSize = 20f
                    setTextColor(role("pill_text"))
                    setPaddingRelative(dp(6), 0, 0, 0)
                }
            )
            isSelected = chosen != null
            setOnClickListener { onClick() }
        }
    }

    private fun takePicture(newPicture: String, isOfApp: Boolean) {
        picture = newPicture
        isAppIcon = isOfApp
        icon = null
        rebuildIcons()
        rebuildColors()
        refresh()
    }

    private fun choosePicture() {
        var launcher: ActivityResultLauncher<Intent>? = null
        launcher = activity.activityResultRegistry.register(
            "sk_share_picture_${System.nanoTime()}", ActivityResultContracts.StartActivityForResult()
        ) { result ->
            launcher?.unregister()
            val file = result.data?.data?.takeIf { result.resultCode == Activity.RESULT_OK } ?: return@register
            thread(name = "sk-share-picture") {
                val newPicture = ChizuSharePicture.ofFile(activity, file)
                activity.runOnUiThread {
                    if (dialog.isShowing) {
                        if (newPicture != null) takePicture(newPicture, false) else toast(R.string.chizu_share_picture_unreadable)
                    }
                }
            }
        }
        val ask = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
        try {
            launcher.launch(ChizuFiles.own(activity, ChizuFiles.asking(ask, R.string.chizu_files_what_share_icon)))
        } catch (e: ActivityNotFoundException) {
            launcher.unregister()
            toast(R.string.no_activity_for_intent)
        }
    }

    // The chosen one has a ring around it with the ground between, so that yellow shows it too.
    private fun swatch(fill: Drawable, isChosen: Boolean): Drawable {
        if (!isChosen) {
            return fill
        }
        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(dp(3), role("pill_frame"))
        }
        return LayerDrawable(arrayOf(ring, InsetDrawable(fill, dp(5))))
    }

    private fun rebuildColors() {
        colors.removeAllViews()
        val own = color
        // First: the colours the icon has by itself.
        val ownFill = if (icon == null) {
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    0xFFFF3D7F.toInt(), 0xFFFF8000.toInt(), 0xFF00B0FF.toInt(), 0xFF0066FF.toInt()
                )
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(maxOf(1, dp(1)), role("swatch_frame"))
            }
        } else {
            roundSwatch(ChizuSharePill.glyphColor(activity))
        }
        colors.addView(
            LinearLayout(activity).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPaddingRelative(dp(4), dp(4), dp(12), dp(4))
                background = pillBackground(role("pill_frame"),
                    Color.TRANSPARENT, own == null
                )
                addView(
                    View(activity).apply { background = ownFill },
                    LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(6) }
                )
                addView(
                    TextView(activity).apply {
                        setText(R.string.chizu_share_own_colors)
                        textSize = 14f
                        setTextColor(role("dialog_text"))
                        if (own == null) setTypeface(typeface, Typeface.BOLD)
                    }
                )
                setOnClickListener { pickColor(null) }
            },
            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(8) }
        )
        for (each in ChizuSharePill.COLORS) {
            colors.addView(
                View(activity).apply {
                    background = swatch(roundSwatch(each), own == each)
                    setOnClickListener { pickColor(each) }
                },
                LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(6) }
            )
        }
        // Last: any other colour. It shows the one in use when that is none of the swatches.
        val other = own?.takeIf { it !in ChizuSharePill.COLORS }
        colors.addView(
            TextView(activity).apply {
                text = "…"
                gravity = Gravity.CENTER
                textSize = 16f
                setTextColor(role("dialog_text"))
                background = swatch(roundSwatch(other ?: Color.TRANSPARENT), other != null)
                setOnClickListener {
                    ChizuColorPickerDialog.show(
                        activity, own ?: ChizuSharePill.glyphColor(activity), own != null, { pillView(edit(it)) },
                        object : ChizuColorPickerDialog.Callback {
                            override fun onColorPicked(picked: Int) = pickColor(picked)
                            override fun onReset() = pickColor(null)
                        }
                    )
                }
            },
            LinearLayout.LayoutParams(dp(34), dp(34))
        )
    }

    private fun pickColor(value: Int?) {
        color = value
        rebuildColors()
        rebuildIcons()
        refresh()
    }

    // --- State ---

    /** What differs from the pill as it is by itself; null for nothing. */
    private fun edit(color: Int? = this.color): ChizuShareLinks.Edit? =
        ChizuShareLinks.Edit(
            nameEdit.text.toString().trim().takeIf { it.isNotEmpty() && it != pill.name },
            icon, color, colorsFrame, colorsText, picture, isAppIcon
        ).takeIf { it.isChanged }

    private fun refresh() {
        val edit = edit()
        nameEdit.hint = pill.name
        resetPill.isVisible = edit != null
        for ((row, switch) in listOf(frameRow to frameSwitch, textRow to textSwitch)) {
            switch.isEnabled = color != null
            row.alpha = if (color != null) 1f else 0.38f
        }
        preview.removeAllViews()
        preview.addView(
            pillView(edit),
            FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(8) }
        )
    }

    /** The pill as it looks with [edit]. */
    private fun pillView(edit: ChizuShareLinks.Edit?): View =
        LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(7), dp(14), dp(7))
            background = pillBackground(pill.frameColor(activity, edit), role("pill_ground"), true
            )
            addView(
                ImageView(activity).apply { setImageDrawable(pill.icon(activity, edit)) },
                LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(10) }
            )
            addView(
                TextView(activity).apply {
                    text = pill.shownName(edit)
                    textSize = 16f
                    setSingleLine()
                    ellipsize = TextUtils.TruncateAt.END
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(pill.textColor(activity, edit))
                }
            )
        }

    private fun reset() {
        icon = null
        picture = null
        color = null
        frameSwitch.isChecked = false
        textSwitch.isChecked = false
        nameEdit.setText(pill.name)
        nameEdit.setSelection(nameEdit.length())
        rebuildIcons()
        rebuildColors()
        refresh()
    }

    private fun chooseDestination(link: ChizuShareLinks.Link) {
        ChizuShareLinks.pick(activity, link.app, link.destination) { picked ->
            val newLink = picked.link
            if (newLink.key() != oldKey && ChizuShareLinks.all(activity).any { it.key() == newLink.key() }) {
                toast(R.string.chizu_share_link_exists)
                return@pick
            }
            // A name of one's own stays, the name of the old destination does not.
            val hadOwnName = edit()?.name != null
            pill = ChizuSharePill(newLink.key(), newLink.name, pill.appIcon(), newLink)
            if (!hadOwnName) {
                nameEdit.setText(newLink.name)
            }
            note.isVisible = picked.isProtected
            rebuildSendTo()
            rebuildIcons()
            refresh()
        }
    }

    private fun save() {
        val link = pill.link
        if (link == null) {
            ChizuShareLinks.setEdit(activity, pill.key, edit())
        } else if (!ChizuShareLinks.save(activity, if (isNew) null else oldKey, link, edit())) {
            toast(R.string.chizu_share_link_exists)
            return
        }
        dialog.dismiss()
        onSaved.run()
    }

    /** Reset at the left, the others at the right; Reset on a line of its own when too narrow. */
    @SuppressLint("ViewConstructor")
    private inner class Foot(
        context: Context,
        private val reset: View,
        private val cancel: View,
        private val save: View
    ) : ViewGroup(context) {
        private val gap = dp(2)
        private var isStacked = false

        init {
            addView(reset)
            addView(cancel)
            addView(save)
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            val inner = width - paddingLeft - paddingRight
            val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            val most = MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST)
            for (each in listOf(reset, cancel, save)) {
                each.measure(most, free)
            }
            val right = cancel.measuredWidth + gap + save.measuredWidth
            isStacked = reset.isVisible && reset.measuredWidth + gap + right > inner
            val line = maxOf(cancel.measuredHeight, save.measuredHeight)
            val above = if (isStacked) reset.measuredHeight + gap else 0
            setMeasuredDimension(width, paddingTop + above + line + paddingBottom)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val isRtl = layoutDirection == LAYOUT_DIRECTION_RTL
            fun place(view: View, x: Int, y: Int) {
                val left = if (isRtl) width - x - view.measuredWidth else x
                view.layout(left, y, left + view.measuredWidth, y + view.measuredHeight)
            }
            val y = paddingTop + if (isStacked) reset.measuredHeight + gap else 0
            if (reset.isVisible) {
                place(reset, paddingLeft, paddingTop)
            }
            val saveX = width - paddingRight - save.measuredWidth
            place(save, saveX, y)
            place(cancel, saveX - gap - cancel.measuredWidth, y)
        }
    }
}
