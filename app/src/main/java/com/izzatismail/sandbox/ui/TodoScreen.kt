package com.izzatismail.sandbox.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.izzatismail.sandbox.R
import com.izzatismail.sandbox.data.TodoItem
import com.izzatismail.sandbox.data.TodoState
import kotlinx.coroutines.withTimeoutOrNull

const val INPUT_TAG = "todo-input"

// Comfortably longer than the keyboard takes to open.
private const val SCROLL_SETTLE_MILLIS = 1_000L

// Below this height without the keyboard (Android's compact height, a landscape phone), an open
// keyboard leaves no room for the list.
private val COMPACT_HEIGHT = 480.dp

@Composable
fun TodoScreen(viewModel: TodoViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TodoScreen(state, viewModel::add, viewModel::toggle, viewModel::delete)
}

@Composable
fun TodoScreen(
    state: TodoState,
    onAdd: (String) -> Boolean,
    onToggle: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val input = rememberTextFieldState()
    val inputFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val headerScroll = rememberScrollState()
    val keyboard = LocalSoftwareKeyboardController.current
    // Set by a successful add until the list has scrolled to the new item: it holds the key of the
    // entry that was last before the add. Nothing else scrolls the list.
    var scrollPastKey by remember { mutableStateOf<Long?>(null) }
    val lastKey = state.entries.lastOrNull()?.key
    val currentState by rememberUpdatedState(state)
    // One keyboard close per add, so that opening it again afterwards is left alone.
    var mayCloseKeyboard by remember { mutableStateOf(false) }

    // A drag takes over from the list following a new item.
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) scrollPastKey = null
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // safeDrawing covers the system bars, display cutouts and the on-screen keyboard.
        BoxWithConstraints(
            modifier = Modifier.safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val sidePadding = if (maxWidth >= 600.dp) 24.dp else 16.dp
            // A landscape phone with the keyboard open has so little height that the usual
            // layout would squeeze the input row.
            val isShort = maxHeight < 200.dp
            // The list has no room then. It is left out so that the input row is measured first
            // and the title and notices get what remains.
            val hideList = isShort && WindowInsets.ime.getBottom(LocalDensity.current) > 0
            val verticalPadding = if (isShort) 0.dp else 16.dp
            val imeHeight = with(LocalDensity.current) {
                WindowInsets.ime.getBottom(this).toDp()
            }
            val isCompact = maxHeight + imeHeight < COMPACT_HEIGHT

            fun submit() {
                val added = onAdd(input.text.toString())
                if (added) {
                    input.clearText()
                    scrollPastKey = lastKey ?: 0
                    mayCloseKeyboard = !hideList
                }
                if (added && hideList) {
                    // The new item would be out of sight behind the keyboard.
                    keyboard?.hide()
                } else {
                    inputFocus.requestFocus()
                }
            }

            // The new item may reach the state, and the list may reappear, after the add.
            LaunchedEffect(scrollPastKey, lastKey, hideList) {
                val past = scrollPastKey
                if (past != null && hideList && mayCloseKeyboard) {
                    // The keyboard opened after the add and hides the list with the new item.
                    mayCloseKeyboard = false
                    keyboard?.hide()
                } else if (past != null && !hideList && lastKey != null && lastKey > past) {
                    // If the input was not focused, the keyboard opens only now and shrinks the
                    // list from the bottom, so the list is followed while its height settles.
                    withTimeoutOrNull(SCROLL_SETTLE_MILLIS) {
                        snapshotFlow { listState.layoutInfo.viewportSize.height }.collect {
                            listState.scrollToItem(currentState.entries.lastIndex)
                        }
                    }
                    scrollPastKey = null
                }
            }

            Box(modifier = Modifier.padding(horizontal = sidePadding, vertical = verticalPadding)) {
                Column(modifier = Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                    Column(
                        modifier = if (hideList) {
                            // Scrolls from the bottom, so that the notices show first.
                            Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(headerScroll, reverseScrolling = true)
                        } else {
                            Modifier
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.title),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (state.loadFailed) Notice(stringResource(R.string.notice_load_failed))
                        if (state.saveFailed) Notice(stringResource(R.string.notice_save_failed))
                    }
                    Spacer(Modifier.height(if (isShort) 4.dp else 16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            state = input,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(inputFocus)
                                .testTag(INPUT_TAG),
                            placeholder = { Text(stringResource(R.string.input_placeholder)) },
                            inputTransformation = InputTransformation.maxLength(
                                TodoViewModel.MAX_TEXT_LENGTH
                            ),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            // The default action is not run; submit decides about the keyboard.
                            onKeyboardAction = { submit() },
                            shape = RoundedCornerShape(8.dp)
                        )
                        Button(
                            onClick = { submit() },
                            modifier = Modifier.heightIn(min = 48.dp).focusOutline(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(stringResource(R.string.add))
                        }
                    }
                    if (!hideList) {
                        Spacer(Modifier.height(8.dp))
                        if (state.isLoaded && state.entries.isEmpty()) {
                            MutedText(stringResource(R.string.empty_list))
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            items(state.entries, key = { it.key }) { entry ->
                                TodoRow(
                                    item = entry.item,
                                    onToggle = {
                                        scrollPastKey = null
                                        onToggle(entry.key)
                                    },
                                    onDelete = {
                                        scrollPastKey = null
                                        onDelete(entry.key)
                                        // Focusing would open the keyboard over the list.
                                        if (!isCompact) inputFocus.requestFocus()
                                    }
                                )
                            }
                        }
                        if (state.entries.isNotEmpty()) {
                            MutedText(
                                text = stringResource(
                                    R.string.items_left,
                                    state.remaining,
                                    state.entries.size
                                ),
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoRow(item: TodoItem, onToggle: () -> Unit, onDelete: () -> Unit) {
    val deleteLabel = stringResource(R.string.delete_item, item.text)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .focusOutline()
                .toggleable(
                    value = item.done,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() }
                )
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(deleteLabel) {
                            onDelete()
                            true
                        }
                    )
                }
                .heightIn(min = 48.dp)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The whole row is the control, so the box has no click handler of its own.
            Checkbox(
                checked = item.done,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    uncheckedColor = MaterialTheme.colorScheme.outline
                )
            )
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.done) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                textDecoration = if (item.done) TextDecoration.LineThrough else null,
                modifier = Modifier.fillMaxWidth()
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(48.dp)
                .focusOutline()
                .semantics { contentDescription = deleteLabel }
        ) {
            Text(
                text = "×",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

@Composable
private fun Notice(text: String) {
    MutedText(
        text = text,
        modifier = Modifier
            .padding(top = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** A 2dp accent outline while the control has keyboard or switch-access focus. */
@Composable
private fun Modifier.focusOutline(): Modifier {
    var focused by remember { mutableStateOf(false) }
    val color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent
    return onFocusChanged { focused = it.hasFocus }
        .border(2.dp, color, RoundedCornerShape(8.dp))
}
