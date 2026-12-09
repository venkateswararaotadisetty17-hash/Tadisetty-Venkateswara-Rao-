package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PresetCategory
import com.example.ui.theme.DayGridMonoTypography
import com.example.ui.theme.LocalDayGridColors

@Composable
fun TactileCheckboxCell(
    rowId: Long,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val checkScale = remember { Animatable(1f) }
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "checkmark_stroke"
    )
    val boxFill by animateColorAsState(
        targetValue = if (checked) gridColors.checkboxCheckedBg else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "checkbox_fill"
    )
    val boxBorder by animateColorAsState(
        targetValue = if (checked) gridColors.checkboxCheckedBg else gridColors.checkboxUncheckedBorder,
        animationSpec = tween(durationMillis = 180),
        label = "checkbox_border"
    )

    LaunchedEffect(checked) {
        if (checked) {
            checkScale.snapTo(0.84f)
            checkScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val toggleLabel = stringResource(R.string.cd_toggle_task_done)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                role = Role.Checkbox,
                onClick = onToggle
            )
            .semantics { contentDescription = toggleLabel }
            .testTag("checkbox_row_$rowId"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .scale(checkScale.value)
                .clip(RoundedCornerShape(6.dp))
                .background(boxFill)
                .border(
                    width = 1.6.dp,
                    color = boxBorder,
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checkProgress > 0.01f) {
                Canvas(modifier = Modifier.size(13.dp)) {
                    val fullPath = Path().apply {
                        moveTo(size.width * 0.14f, size.height * 0.52f)
                        lineTo(size.width * 0.42f, size.height * 0.80f)
                        lineTo(size.width * 0.88f, size.height * 0.22f)
                    }
                    val partialPath = Path()
                    val measure = PathMeasure()
                    measure.setPath(fullPath, false)
                    measure.getSegment(0f, measure.length * checkProgress, partialPath, true)
                    drawPath(
                        path = partialPath,
                        color = Color.White,
                        style = Stroke(
                            width = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun TimePickerCell(
    timeValue: String,
    isDone: Boolean,
    contentDesc: String,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasTime = timeValue.isNotBlank()
    val alpha by animateFloatAsState(
        targetValue = if (isDone) 0.52f else 1f,
        animationSpec = tween(200),
        label = "time_cell_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .semantics { contentDescription = "$contentDesc: ${timeValue.ifBlank { "Unset" }}" }
            .testTag(testTagName)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.alpha(alpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = if (hasTime) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (hasTime) timeValue else stringResource(R.string.hint_time_unset),
                style = DayGridMonoTypography.timeSlotCell.copy(
                    textDecoration = if (isDone && hasTime) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (hasTime) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                },
                maxLines = 1
            )
        }
    }
}

@Composable
fun InlineSpreadsheetCell(
    rowId: Long,
    value: String,
    placeholder: String,
    isDone: Boolean,
    isRequestedFocus: Boolean,
    textStyle: TextStyle,
    imeAction: ImeAction,
    testTagName: String,
    onValueChange: (String) -> Unit,
    onFocused: () -> Unit,
    onFocusCleared: () -> Unit,
    onTabNext: () -> Unit,
    onEnterDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val focusRequester = remember { FocusRequester() }
    var localText by remember(rowId) { mutableStateOf(value) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value, isFocused) {
        if (!isFocused && localText != value) {
            localText = value
        }
    }

    LaunchedEffect(isRequestedFocus) {
        if (isRequestedFocus) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val textAlpha by animateFloatAsState(
        targetValue = if (isDone && !isFocused) 0.52f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "cell_done_alpha"
    )

    val effectiveStyle = textStyle.copy(
        color = MaterialTheme.colorScheme.onSurface,
        textDecoration = if (isDone && !isFocused) TextDecoration.LineThrough else TextDecoration.None
    )

    val cellBackground = if (isFocused) gridColors.cellFocusFill else Color.Transparent

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(cellBackground)
            .then(
                if (isFocused) {
                    Modifier.border(1.5.dp, gridColors.cellFocusBorder)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { runCatching { focusRequester.requestFocus() } }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = localText,
            onValueChange = { updated ->
                val cleaned = updated.replace("\n", " ")
                localText = cleaned
                onValueChange(cleaned)
            },
            modifier = Modifier
                .fillMaxWidth()
                .alpha(textAlpha)
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    val nowFocused = state.isFocused
                    if (nowFocused != isFocused) {
                        isFocused = nowFocused
                        if (nowFocused) {
                            onFocused()
                        } else {
                            onValueChange(localText)
                            onFocusCleared()
                        }
                    }
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.Tab -> {
                                onValueChange(localText)
                                onTabNext()
                                true
                            }
                            Key.Enter, Key.NumPadEnter -> {
                                onValueChange(localText)
                                onEnterDown()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .testTag(testTagName),
            singleLine = true,
            textStyle = effectiveStyle,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onNext = {
                    onValueChange(localText)
                    onTabNext()
                },
                onDone = {
                    onValueChange(localText)
                    onEnterDown()
                }
            ),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (localText.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
fun CategoryDropdownCell(
    rowId: Long,
    selectedCategory: String,
    isDone: Boolean,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val palette = gridColors.categoryPalette(selectedCategory)
    var expanded by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (isDone) 0.58f else 1f,
        animationSpec = tween(200),
        label = "category_alpha"
    )
    val cdText = stringResource(R.string.cd_select_category)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = { expanded = true })
            .semantics { contentDescription = "$cdText: $selectedCategory" }
            .testTag("category_cell_$rowId")
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            modifier = Modifier.alpha(alpha),
            shape = RoundedCornerShape(6.dp),
            color = palette.container,
            border = BorderStroke(0.5.dp, palette.accent.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = selectedCategory,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.content.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            PresetCategory.allLabels.forEach { label ->
                val itemPalette = gridColors.categoryPalette(label)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(itemPalette.accent)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    },
                    trailingIcon = if (label.equals(selectedCategory, ignoreCase = true)) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onCategorySelected(label)
                    }
                )
            }
        }
    }
}

@Composable
fun RowActionsCell(
    rowId: Long,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier
                .size(36.dp)
                .testTag("move_up_$rowId")
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = stringResource(R.string.cd_move_row_up),
                tint = if (canMoveUp) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                },
                modifier = Modifier.size(17.dp)
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier
                .size(36.dp)
                .testTag("move_down_$rowId")
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = stringResource(R.string.cd_move_row_down),
                tint = if (canMoveDown) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                },
                modifier = Modifier.size(17.dp)
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(36.dp)
                .testTag("delete_row_$rowId")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_row),
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun GridVerticalHairline() {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(1.dp)
            .background(LocalDayGridColors.current.gridBorder)
    )
}

@Composable
fun StickyEdgeIndicator(isScrolled: Boolean) {
    val gridColors = LocalDayGridColors.current
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(if (isScrolled) 2.dp else 1.dp)
            .background(
                if (isScrolled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
                } else {
                    gridColors.gridBorder
                }
            )
    )
}
