package com.dontsaybojio.reisje.ui.edit

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.union
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.presentation.EditFavouritesViewModel
import com.dontsaybojio.reisje.resources.a11y_reorder
import com.dontsaybojio.reisje.resources.edit_mode_hint_web
import com.dontsaybojio.reisje.resources.edit_mode_intro_web
import com.dontsaybojio.reisje.ui.components.DeleteFavouriteDialog
import com.dontsaybojio.reisje.ui.components.EditRowButtons
import com.dontsaybojio.reisje.ui.components.pageWidth
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_move_down
import com.dontsaybojio.reisje.resources.a11y_move_up
import com.dontsaybojio.reisje.resources.action_delete
import com.dontsaybojio.reisje.resources.action_done
import com.dontsaybojio.reisje.resources.action_new_favourite
import com.dontsaybojio.reisje.resources.edit_mode_hint
import com.dontsaybojio.reisje.resources.edit_mode_intro
import com.dontsaybojio.reisje.resources.title_edit_favourites
import com.dontsaybojio.reisje.ui.components.DashedButton
import com.dontsaybojio.reisje.ui.components.EditFavouriteRow
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.SwipeToDelete
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.TextPill
import com.dontsaybojio.reisje.ui.components.TextPillStyle
import com.dontsaybojio.reisje.ui.components.UndoToastHost
import com.dontsaybojio.reisje.ui.components.animatePlacement
import com.dontsaybojio.reisje.ui.components.routeText
import com.dontsaybojio.reisje.ui.components.screenKeys
import com.dontsaybojio.reisje.ui.theme.MinSize
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import com.dontsaybojio.reisje.ui.ui
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * Edit mode (`10-edit-mode.png`): the big countdown is pinned at the top, and "Make big countdown" on
 * another row puts that one there. Drag the handle (or touch and hold a row) to reorder the rest, swipe a
 * row left to delete it (at once, with Undo), tap a row for Edit favourite, the dashed tile for New favourite.
 * On the web the handle and a Delete on each row are buttons as well.
 */
@Composable
fun EditFavouritesScreen(
    onDone: () -> Unit,
    onEditFavourite: (String) -> Unit,
    onNewFavourite: () -> Unit,
    vm: EditFavouritesViewModel = koinViewModel(),
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val list = uiState.favourites
    val reorder = remember { ReorderState() }
    reorder.sync(list.map { it.id })
    val byId = list.associateBy { it.id }
    val ordered = reorder.order.mapNotNull { byId[it] }
    val onTopNow = EditFavouritesViewModel.onTopNow(ordered, uiState.now)
    val gap = with(LocalDensity.current) { Spacing.s10.toPx() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val moveUp = stringResource(Res.string.a11y_move_up)
    val moveDown = stringResource(Res.string.a11y_move_down)
    val delete = stringResource(Res.string.action_delete)

    val hasButtons = currentPlatform.hasButtonsForGestures
    var confirmDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val confirmDelete = byId[confirmDeleteId]
    var lastConfirm by remember { mutableStateOf<Favourite?>(null) }
    confirmDelete?.let { lastConfirm = it }
    val scroll = rememberScrollState()
    LaunchedEffect(reorder.rising) {
        if (reorder.rising == null) return@LaunchedEffect
        delay(RISEN_MS)
        reorder.rising = null
    }

    Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background).screenKeys(scroll)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets(top = Spacing.s12)))
                .pageWidth()
                .padding(horizontal = Spacing.screen)
                .padding(bottom = 96.dp),
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = MinSize.touch), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.title_edit_favourites),
                    ReisjeTheme.type.titleM,
                    modifier = Modifier.weight(1f).padding(start = Spacing.s4).semantics { heading() },
                )
                TextPill(stringResource(Res.string.action_done), onDone, style = TextPillStyle.Primary)
            }
            Spacer(Modifier.size(Spacing.s12))
            Text(
                stringResource(if (hasButtons) Res.string.edit_mode_intro_web else Res.string.edit_mode_intro),
                ReisjeTheme.type.body,
                color = ReisjeTheme.colors.textBody,
                modifier = Modifier.padding(horizontal = Spacing.s4),
            )
            Spacer(Modifier.size(Spacing.s20))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s10)) {
                ordered.forEachIndexed { index, f ->
                    key(f.id) {
                        val pinned = index == 0
                        val dragging = reorder.dragging == f.id
                        val lifted = dragging || reorder.settling == f.id
                        val dragModifier = Modifier.pointerInput(f.id) {
                            detectDragGestures(
                                onDragStart = { reorder.start(f.id); haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    if (reorder.drag(amount.y, gap)) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                },
                                onDragEnd = { reorder.end(scope, vm::reorder) },
                                onDragCancel = { reorder.end(scope, vm::reorder) },
                            )
                        }
                        // Moved with the arrow keys: the row stays in view, once it's in its new place.
                        val inView = remember { BringIntoViewRequester() }
                        var hasFocus by remember { mutableStateOf(false) }
                        LaunchedEffect(index) {
                            if (!hasFocus) return@LaunchedEffect
                            delay(MOVED_MS)
                            inView.bringIntoView()
                        }
                        SwipeToDelete(
                            delete,
                            onDelete = { vm.delete(f.id) },
                            modifier = Modifier
                                .bringIntoViewRequester(inView)
                                .onFocusChanged { hasFocus = it.hasFocus }
                                .onSizeChanged { reorder.heights[f.id] = it.height }
                                // The pinned row slides over the others when it has just been chosen. Not longer than that:
                                // on the web, screen readers read what is drawn on top last.
                                .zIndex(if (lifted) 2f else if (f.id == reorder.rising) 1f else 0f)
                                .animatePlacement(enabled = !lifted && !ReisjeTheme.reduceMotion)
                                .graphicsLayer { translationY = if (lifted) reorder.offset else 0f },
                        ) {
                            EditFavouriteRow(
                                name = f.name.takeIf { it.isNotBlank() },
                                from = f.from.compactName,
                                to = f.to.compactName,
                                color = f.color.ui,
                                onMakeBigCountdown = if (pinned) null else {
                                    { reorder.moveToTop(f.id, vm::reorder); haptics.performHapticFeedback(HapticFeedbackType.Confirm) }
                                },
                                onTop = f.onTop.takeIf { f.id == onTopNow },
                                onClick = { onEditFavourite(f.id) },
                                dragging = lifted,
                                handle = if (pinned) Modifier else dragModifier,
                                body = if (pinned) Modifier else Modifier.pointerInput(f.id) {
                                    // Touch and hold the row (not the handle) also picks it up.
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { reorder.start(f.id); haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            if (reorder.drag(amount.y, gap)) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        },
                                        onDragEnd = { reorder.end(scope, vm::reorder) },
                                        onDragCancel = { reorder.end(scope, vm::reorder) },
                                    )
                                },
                                actions = buildList {
                                    if (index > 1) add(CustomAccessibilityAction(moveUp) { reorder.move(f.id, -1, vm::reorder); true })
                                    if (!pinned && index < ordered.lastIndex) add(CustomAccessibilityAction(moveDown) { reorder.move(f.id, 1, vm::reorder); true })
                                    add(CustomAccessibilityAction(delete) { vm.delete(f.id); true })
                                },
                                buttons = if (!hasButtons) null else {
                                    EditRowButtons(
                                        reorderLabel = stringResource(
                                            Res.string.a11y_reorder,
                                            f.name.ifBlank { routeText(f.from.compactName, f.to.compactName) }, index + 1, ordered.size,
                                        ),
                                        onMoveUp = if (index > 1) ({ reorder.move(f.id, -1, vm::reorder) }) else null,
                                        onMoveDown = if (index < ordered.lastIndex) ({ reorder.move(f.id, 1, vm::reorder) }) else null,
                                        onDelete = { confirmDeleteId = f.id },
                                    )
                                },
                            )
                        }
                    }
                }
                DashedButton(stringResource(Res.string.action_new_favourite), ReisjeIcon.Plus, onNewFavourite)
            }
            Spacer(Modifier.size(Spacing.s24))
            Text(
                stringResource(if (hasButtons) Res.string.edit_mode_hint_web else Res.string.edit_mode_hint),
                ReisjeTheme.type.meta,
                color = ReisjeTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.s4),
            )
        }

        UndoToastHost(
            pending = uiState.pendingUndo,
            onUndo = vm::undo,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .pageWidth()
                .padding(horizontal = Spacing.screen)
                .padding(bottom = Spacing.s16),
        )

        val shown = confirmDelete ?: lastConfirm
        DeleteFavouriteDialog(
            visible = confirmDelete != null,
            name = shown?.name?.takeIf { it.isNotBlank() },
            from = shown?.from?.name.orEmpty(),
            to = shown?.to?.name.orEmpty(),
            color = (shown?.color ?: FavouriteColorId.Blue).ui,
            onDelete = {
                confirmDelete?.let { vm.delete(it.id) }
                confirmDeleteId = null
            },
            onKeep = { confirmDeleteId = null },
        )
    }
}

/** About how long a row takes to slide to its new place. */
private const val MOVED_MS = 350L

/** Long enough for a row to slide to the top, also from the end of a long list. */
private const val RISEN_MS = 1000L

/**
 * The order while a row is dragged. The dragged row follows the finger ([offset]); when its middle
 * passes the middle of a neighbour they swap, and the offset is corrected so the row stays under the
 * finger. The new order is stored once the drag ends. The first row is pinned: nothing swaps with it,
 * only [moveToTop] replaces it.
 */
@Stable
private class ReorderState {
    var order by mutableStateOf(emptyList<String>())
        private set
    var dragging by mutableStateOf<String?>(null)
        private set

    /** The row that was let go and is sliding into place: still drawn above the others. */
    var settling by mutableStateOf<String?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    /** The row that has just been made the big countdown, on its way to the top. */
    var rising by mutableStateOf<String?>(null)
    val heights = mutableStateMapOf<String, Int>()
    private var startOrder: List<String> = emptyList()

    /** Follows the stored list (a delete, an Undo, a new favourite), except during a drag. */
    fun sync(ids: List<String>) {
        if (dragging == null && settling == null && ids != order) order = ids
    }

    fun start(id: String) {
        startOrder = order
        dragging = id
        settling = null
        offset = 0f
    }

    /** Returns true when the row swapped places (for a haptic tick). */
    fun drag(dy: Float, gap: Float): Boolean {
        val id = dragging ?: return false
        offset += dy
        var swapped = false
        while (true) {
            val i = order.indexOf(id)
            val next = order.getOrNull(i + 1)
            val prev = if (i > 1) order[i - 1] else null
            if (offset > 0 && next != null) {
                val step = (heights[next] ?: break) + gap
                if (offset > step / 2) {
                    order = order.toMutableList().apply { removeAt(i); add(i + 1, id) }
                    offset -= step
                    swapped = true
                    continue
                }
            }
            if (offset < 0 && prev != null) {
                val step = (heights[prev] ?: break) + gap
                if (offset < -step / 2) {
                    order = order.toMutableList().apply { removeAt(i); add(i - 1, id) }
                    offset += step
                    swapped = true
                    continue
                }
            }
            break
        }
        return swapped
    }

    fun end(scope: CoroutineScope, commit: (List<String>) -> Unit) {
        val id = dragging ?: return
        dragging = null
        settling = id
        if (order != startOrder) commit(order)
        scope.launch {
            animate(offset, 0f) { v, _ -> offset = v }
            if (settling == id) settling = null
        }
    }

    /** Screen readers and the keyboard: Move up / Move down by one place. */
    fun move(id: String, by: Int, commit: (List<String>) -> Unit) {
        val i = order.indexOf(id)
        val j = i + by
        if (i < 1 || j !in 1..order.lastIndex) return
        order = order.toMutableList().apply { removeAt(i); add(j, id) }
        commit(order)
    }

    /** Makes [id] the big countdown; the one that was moves to second place. */
    fun moveToTop(id: String, commit: (List<String>) -> Unit) {
        if (dragging != null || id !in order) return
        rising = id
        order = listOf(id) + (order - id)
        commit(order)
    }
}
