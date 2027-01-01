/*
 * 白い熊 地図 5.6.0+017: what the file dialog draws with. The dialog and its search are ported from 白い熊 走査 (sk/SkFile*.kt)
 * and keep its names, so that a change there is taken over here line by line; this file joins them to 地図: its colour roles,
 * its font, its pills and its filter head.
 */

package net.osmand.plus.chizu.files

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import net.osmand.plus.R
import net.osmand.plus.chizu.ChizuFilterHead
import net.osmand.plus.chizu.ChizuFilterModel
import net.osmand.plus.chizu.ChizuMenuPills
import net.osmand.plus.chizu.ChizuRoles
import net.osmand.plus.chizu.ChizuTheme

/** A colour of the dialog by its role in 地図's table (tools/chizu/gen_roles.py); null: the foundation colour of what deletes. */
internal enum class SkRole(val key: String?) {
    FILE_SURROUND("file_surround"), FILE_SAVE("file_save"), FILE_OPEN("file_open"), FILE_DIRECTORY("file_directory"), FILE_NAME("file_name"),
    FILE_BOX_FRAME("file_box_frame"), FILE_MARK("file_mark"), FILE_BACK("file_back"), FILE_TOOL("file_tool"), FILE_ROW_LINE("file_row_line"), FILE_GRIP("file_grip"),
    LIST_PRIMARY("file_entry"), LIST_SECONDARY("file_entry_note"), PROGRESS("file_room"), SLIDER_TRACK("file_room_track"), WARNING("file_room_low"),
    FIELD_FRAME("file_field_frame"), FIELD_TEXT("file_field_text"), FIELD_CURSOR("file_field_cursor"),
    SEARCH_NAME("search_name"), SEARCH_TAGS("search_tags"), SEARCH_REGEX("search_regex"), SEARCH_HOW("search_how"),
    FOUND_KINDS("found_kinds"), FOUND_CODES("found_codes"), FOUND_YEARS("found_years"), FOUND_DIRECTORIES("found_directories"), FOUND_PICTURES("found_pictures"),
    FOUND_VIDEOS("found_videos"), FOUND_AUDIO("found_audio"), FOUND_DOCUMENTS("found_documents"), FOUND_ARCHIVES("found_archives"), FOUND_APPS("found_apps"), FOUND_OTHER("found_other"),
    DIALOG_GROUND("dialog_ground"), DIALOG_FRAME("dialog_frame"), DIALOG_TITLE("dialog_title"), DIALOG_TEXT("dialog_text"), TEXT_NOTE("dialog_note"), LIST_DIVIDER("dialog_line"),
    MENU_GROUND("menu_ground"), MENU_FRAME("menu_edge"), MENU_LABEL("menu_text"), MENU_ROW_FRAME("menu_frame"),
    PILL_TEXT("pill_text"), PILL_FRAME("pill_frame"), PILL_GROUND("pill_ground"), PILL_DESTRUCTIVE(null), TEXT_UNSET("warning_text"),
}

internal object SkUi {
    /** The preferences of the 白い熊 UI page: what is set in the dialog travels with them in the export. */
    const val APP_PREFS = ChizuTheme.PREFS_NAME

    @Composable
    fun color(role: SkRole): Color {
        val c = LocalContext.current
        return Color(role.key?.let { ChizuRoles.color(c, it) } ?: ChizuMenuPills.warning(c))
    }
}

/** The kinds of file that are asked for. */
internal class SkFileKind(val takes: (String) -> Boolean)

internal fun skPillShape(): Shape = CircleShape

/** The frame of a pill: 3 dp for the main action of a block, 1.25 dp for every other. */
internal fun Modifier.skPillFrame(main: Boolean, color: Color, shape: Shape = skPillShape()): Modifier = border(if (main) 3.dp else 1.25.dp, color, shape)

/** An outlined pill that hugs its label, never filled. */
@Composable
internal fun SkPill(
    label: String, modifier: Modifier = Modifier, main: Boolean = false, icon: ImageVector? = null, iconTint: Color? = null,
    destructive: Boolean = false, enabled: Boolean = true, textSize: TextUnit = 16.sp, onClick: () -> Unit,
) {
    val ink = SkUi.color(if (destructive) SkRole.PILL_DESTRUCTIVE else SkRole.PILL_TEXT)
    val frame = SkUi.color(if (destructive) SkRole.PILL_DESTRUCTIVE else SkRole.PILL_FRAME)
    val shape = skPillShape()
    Row(
        modifier.alpha(if (enabled) 1f else 0.38f).clip(shape).background(SkUi.color(SkRole.PILL_GROUND)).skPillFrame(main, frame, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            // as tall as the label's text line, never under 18 dp
            val size = with(LocalDensity.current) { (textSize * 1.25f).toDp() }.coerceAtLeast(18.dp)
            Icon(icon, null, tint = iconTint ?: ink, modifier = Modifier.size(size))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, color = ink, fontSize = textSize, fontWeight = if (main) FontWeight.Bold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}

/** A small question of the dialog; the main button comes last in [buttons]. One that [warns] lends its red to frame and title. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkDialog(
    onDismiss: () -> Unit, title: String, icon: ImageVector, iconTint: Color, wide: Boolean = false, warns: Boolean = false,
    buttons: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = !wide)) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            (if (wide) Modifier.padding(horizontal = 16.dp).widthIn(max = 560.dp) else Modifier).fillMaxWidth().clip(shape).background(SkUi.color(SkRole.DIALOG_GROUND))
                .border(3.dp, SkUi.color(if (warns) SkRole.PILL_DESTRUCTIVE else SkRole.DIALOG_FRAME), shape).padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(25.dp))
                Spacer(Modifier.width(10.dp))
                Text(title, color = SkUi.color(if (warns) SkRole.PILL_DESTRUCTIVE else SkRole.DIALOG_TITLE), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            CompositionLocalProvider(LocalContentColor provides SkUi.color(SkRole.DIALOG_TEXT)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { content() }
            }
            Spacer(Modifier.height(16.dp))
            // pills wrap under each other where a translation makes them too wide for one line
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
        }
    }
}

@Composable
internal fun SkTextField(value: String, onChange: (String) -> Unit, singleLine: Boolean = false, hint: String = "") {
    Box(Modifier.fillMaxWidth().border(1.25.dp, SkUi.color(SkRole.FIELD_FRAME), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        if (value.isEmpty() && hint.isNotEmpty()) Text(hint, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = 16.sp)
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth(), singleLine = singleLine,
            textStyle = LocalTextStyle.current.copy(color = SkUi.color(SkRole.FIELD_TEXT), fontSize = 16.sp), cursorBrush = SolidColor(SkUi.color(SkRole.FIELD_CURSOR)),
        )
    }
}

// ------------------------------------------------------------------ the filters above what a search found

/** The name the pins, the order and the fold of these filters are kept under. */
internal const val SEARCH_FILTERS = "files"

private class KindLook(@param:StringRes val label: Int, val role: SkRole, @param:DrawableRes val icon: Int)

private fun look(kind: SkFoundKind) = when (kind) {
    SkFoundKind.DIRECTORIES -> KindLook(R.string.chizu_fs_kind_directories, SkRole.FOUND_DIRECTORIES, R.drawable.ic_action_folder)
    SkFoundKind.PICTURES -> KindLook(R.string.chizu_fs_kind_pictures, SkRole.FOUND_PICTURES, R.drawable.ic_action_photo_dark)
    SkFoundKind.VIDEOS -> KindLook(R.string.chizu_fs_kind_videos, SkRole.FOUND_VIDEOS, R.drawable.ic_action_video_dark)
    SkFoundKind.AUDIO -> KindLook(R.string.chizu_fs_kind_audio, SkRole.FOUND_AUDIO, R.drawable.ic_action_volume_up)
    SkFoundKind.DOCUMENTS -> KindLook(R.string.chizu_fs_kind_documents, SkRole.FOUND_DOCUMENTS, R.drawable.ic_action_description)
    SkFoundKind.ARCHIVES -> KindLook(R.string.chizu_fs_kind_archives, SkRole.FOUND_ARCHIVES, R.drawable.chizu_fl_archive)
    SkFoundKind.APPS -> KindLook(R.string.chizu_fs_kind_apps, SkRole.FOUND_APPS, R.drawable.ic_action_android)
    SkFoundKind.OTHER -> KindLook(R.string.chizu_fs_kind_other, SkRole.FOUND_OTHER, R.drawable.ic_action_additional_option)
}

/** 地図's filter head over what was found; its fold-under takes [most] of the height, and [onOpen] hears when it is folded. */
@Composable
internal fun SearchFilters(s: SkSearchState, found: SkFound, most: Dp, onOpen: (Boolean) -> Unit) {
    val carrying = stringResource(R.string.chizu_fs_only_tag)
    val tagColor = SkUi.color(SkRole.SEARCH_TAGS).toArgb(); val codeColor = SkUi.color(SkRole.FOUND_CODES).toArgb(); val yearColor = SkUi.color(SkRole.FOUND_YEARS).toArgb()
    val model = ChizuFilterModel()
    model.found = found.count
    model.total = found.total
    model.stateLabel = stringResource(R.string.chizu_fs_group_kind)
    model.stateIcon = R.drawable.ic_action_group_list
    model.allColor = SkUi.color(SkRole.FOUND_KINDS).toArgb()
    model.chosenState = s.kind?.name
    SkFoundKind.entries.forEach { k ->
        val n = found.kinds[k] ?: 0
        if (n > 0 || k == s.kind) look(k).let { model.states += ChizuFilterModel.State(k.name, stringResource(it.label), it.icon, SkUi.color(it.role).toArgb(), n) }
    }
    fun chips(group: ChizuFilterModel.Group, of: List<Pair<String, Int>>, mine: (String) -> Boolean) {
        val there = of.map { it.first }.toSet()
        // what is on stays in sight, although nothing that was found may carry it any more
        val all = s.tags.filter { mine(it) && it !in there }.map { it to 0 } + of.filter { it.first in s.tags } + of.filter { it.first !in s.tags }.take(80)
        all.forEach { (tag, n) -> group.add(ChizuFilterModel.Chip(TAG + tag, tag, 0, group.color).on(tag in s.tags).count(n).help(carrying.format(tag))) }
    }
    val codes = ChizuFilterModel.Group("codes", stringResource(R.string.chizu_fs_group_codes), R.drawable.ic_action_label, codeColor)
    chips(codes, found.tags.codes) { SkTags.isCode(it) }
    val years = ChizuFilterModel.Group("years", stringResource(R.string.chizu_fs_group_years), R.drawable.ic_action_calendar_month, yearColor)
    chips(years, found.tags.years) { SkTags.isYear(it) }
    val words = ChizuFilterModel.Group("tags", stringResource(R.string.chizu_fs_group_tags), R.drawable.ic_action_label_sale, tagColor)
    words.add(ChizuFilterModel.Chip(UNTAGGED, stringResource(R.string.chizu_fs_untagged), 0, tagColor).on(s.untagged).count(found.tags.untagged).help(stringResource(R.string.chizu_fs_only_untagged)))
    chips(words, found.tags.words) { !SkTags.isCode(it) && !SkTags.isYear(it) }
    listOf(codes, years, words).filterTo(model.groups) { it.chips.isNotEmpty() }

    val open by rememberUpdatedState(onOpen)
    val search by rememberUpdatedState(s)
    val listener = remember {
        object : ChizuFilterHead.Listener {
            override fun onFold(open_: Boolean) = open(open_)
            override fun onClearAll() = search.clearFilters()
            override fun onState(stateId: String?) { search.kind = stateId?.let { SkFoundKind.valueOf(it) } }
            override fun onChip(group: ChizuFilterModel.Group, chip: ChizuFilterModel.Chip) {
                if (chip.id == UNTAGGED) { search.untagged = !search.untagged; return }
                val tag = chip.id.removePrefix(TAG)
                search.tags = if (tag in search.tags) search.tags - tag else search.tags + tag
            }
            override fun onTokenRemoved(group: ChizuFilterModel.Group, chip: ChizuFilterModel.Chip) = onChip(group, chip)
        }
    }
    AndroidView(
        factory = { ChizuFilterHead(it, SEARCH_FILTERS).apply { useNoField(); setListener(listener) } },
        update = { it.setModel(model) },
        // the head has a margin of 10 dp of its own; its bar and its row stand above the fold-under
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).heightIn(max = most + 62.dp),
    )
}

private const val TAG = "tag:"
private const val UNTAGGED = "untagged"
