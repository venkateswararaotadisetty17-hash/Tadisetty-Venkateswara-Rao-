package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EditableColumn
import com.example.model.FocusedCell
import com.example.model.ScheduleRow
import com.example.model.TimeField
import com.example.ui.theme.LocalDayGridColors

private val DONE_COL_WIDTH = 52.dp
private val START_TIME_COL_WIDTH = 94.dp
private val END_TIME_COL_WIDTH = 94.dp
private val CATEGORY_COL_WIDTH = 114.dp
private val REASON_COL_WIDTH = 224.dp
private val ACTIONS_COL_WIDTH = 116.dp
private val ROW_HEIGHT = 54.dp
private val HEADER_HEIGHT = 38.dp

@Composable
fun ScheduleSpreadsheetGrid(
    rows: List<ScheduleRow>,
    focusedCell: FocusedCell?,
    hasDefaultTemplate: Boolean,
    onToggleDone: (ScheduleRow) -> Unit,
    onPickTime: (ScheduleRow, TimeField) -> Unit,
    onTaskChange: (ScheduleRow, String) -> Unit,
    onCategoryChange: (ScheduleRow, String) -> Unit,
    onReasonChange: (ScheduleRow, String) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onDeleteRow: (ScheduleRow) -> Unit,
    onAddRow: () -> Unit,
    onCellFocused: (FocusedCell?) -> Unit,
    onTabNext: (Long, EditableColumn) -> Unit,
    onEnterDown: (Long, EditableColumn) -> Unit,
    onCopyYesterday: () -> Unit,
    onApplyTemplate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val horizontalScrollState = rememberScrollState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpandedLayout = maxWidth >= 780.dp
        val stickyTaskWidth = (maxWidth * 0.43f).coerceIn(144.dp, 224.dp)

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            color = gridColors.sheetSurface,
            border = BorderStroke(1.dp, gridColors.gridBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (isExpandedLayout) {
                    ExpandedHeaderRow()
                } else {
                    CompactStickyHeaderRow(
                        stickyTaskWidth = stickyTaskWidth,
                        horizontalScrollState = horizontalScrollState
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = gridColors.gridBorder)

                if (rows.isEmpty()) {
                    EmptySpreadsheetState(
                        hasDefaultTemplate = hasDefaultTemplate,
                        onAddFirstRow = onAddRow,
                        onCopyYesterday = onCopyYesterday,
                        onApplyTemplate = onApplyTemplate,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("schedule_grid_list"),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        itemsIndexed(
                            items = rows,
                            key = { _, row -> row.id }
                        ) { index, row ->
                            val rowBg by animateColorAsState(
                                targetValue = when {
                                    row.isDone -> gridColors.rowCompletedBg
                                    index % 2 == 1 -> gridColors.rowAltBg
                                    else -> gridColors.sheetSurface
                                },
                                animationSpec = tween(durationMillis = 200),
                                label = "row_bg"
                            )

                            if (isExpandedLayout) {
                                ExpandedScheduleRow(
                                    row = row,
                                    rowBg = rowBg,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < rows.lastIndex,
                                    focusedCell = focusedCell,
                                    onToggleDone = { onToggleDone(row) },
                                    onPickStartTime = { onPickTime(row, TimeField.START) },
                                    onPickEndTime = { onPickTime(row, TimeField.END) },
                                    onTaskChange = { onTaskChange(row, it) },
                                    onCategoryChange = { onCategoryChange(row, it) },
                                    onReasonChange = { onReasonChange(row, it) },
                                    onMoveUp = { onMoveUp(row.id) },
                                    onMoveDown = { onMoveDown(row.id) },
                                    onDelete = { onDeleteRow(row) },
                                    onCellFocused = onCellFocused,
                                    onTabNext = onTabNext,
                                    onEnterDown = onEnterDown
                                )
                            } else {
                                CompactStickyScheduleRow(
                                    row = row,
                                    rowBg = rowBg,
                                    stickyTaskWidth = stickyTaskWidth,
                                    horizontalScrollState = horizontalScrollState,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < rows.lastIndex,
                                    focusedCell = focusedCell,
                                    onToggleDone = { onToggleDone(row) },
                                    onPickStartTime = { onPickTime(row, TimeField.START) },
                                    onPickEndTime = { onPickTime(row, TimeField.END) },
                                    onTaskChange = { onTaskChange(row, it) },
                                    onCategoryChange = { onCategoryChange(row, it) },
                                    onReasonChange = { onReasonChange(row, it) },
                                    onMoveUp = { onMoveUp(row.id) },
                                    onMoveDown = { onMoveDown(row.id) },
                                    onDelete = { onDeleteRow(row) },
                                    onCellFocused = onCellFocused,
                                    onTabNext = onTabNext,
                                    onEnterDown = onEnterDown
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = gridColors.gridBorder)
                        }

                        item(key = "add_row_footer") {
                            AddRowGridFooter(onClick = onAddRow)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStickyHeaderRow(
    stickyTaskWidth: Dp,
    horizontalScrollState: ScrollState
) {
    val gridColors = LocalDayGridColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HEADER_HEIGHT)
            .background(gridColors.gridHeaderBg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderCellText(
            text = stringResource(R.string.col_done),
            centered = true,
            modifier = Modifier.width(DONE_COL_WIDTH)
        )
        GridVerticalHairline()
        HeaderCellText(
            text = stringResource(R.string.col_task),
            modifier = Modifier.width(stickyTaskWidth)
        )
        StickyEdgeIndicator(isScrolled = horizontalScrollState.value > 0)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(horizontalScrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderCellText(
                text = stringResource(R.string.col_start_time),
                modifier = Modifier.width(START_TIME_COL_WIDTH)
            )
            GridVerticalHairline()
            HeaderCellText(
                text = stringResource(R.string.col_end_time),
                modifier = Modifier.width(END_TIME_COL_WIDTH)
            )
            GridVerticalHairline()
            HeaderCellText(
                text = stringResource(R.string.col_category),
                modifier = Modifier.width(CATEGORY_COL_WIDTH)
            )
            GridVerticalHairline()
            HeaderCellText(
                text = stringResource(R.string.col_reason),
                modifier = Modifier.width(REASON_COL_WIDTH)
            )
            GridVerticalHairline()
            HeaderCellText(
                text = stringResource(R.string.col_actions),
                centered = true,
                modifier = Modifier.width(ACTIONS_COL_WIDTH)
            )
        }
    }
}

@Composable
private fun ExpandedHeaderRow() {
    val gridColors = LocalDayGridColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HEADER_HEIGHT)
            .background(gridColors.gridHeaderBg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderCellText(
            text = stringResource(R.string.col_done),
            centered = true,
            modifier = Modifier.width(DONE_COL_WIDTH)
        )
        GridVerticalHairline()
        HeaderCellText(
            text = stringResource(R.string.col_start_time),
            modifier = Modifier.width(START_TIME_COL_WIDTH)
        )
        GridVerticalHairline()
        HeaderCellText(
            text = stringResource(R.string.col_end_time),
            modifier = Modifier.width(END_TIME_COL_WIDTH)
        )
        GridVerticalHairline()
        HeaderCellText(
            text = stringResource(R.string.col_task),
            modifier = Modifier.weight(1.25f)
        )
        GridVerticalHairline()
        HeaderCellText(
            text = stringResource(R.string.col_category),
            modifier = Modifier.width(CATEGORY_COL_WIDTH)
        )
        GridVerticalHairline()
        HeaderCellText(
            text = stringResource(R.string.col_reason),
            modifier = Modifier.weight(1.25f)
        )
        GridVerticalHairline()
        HeaderCellText(
            text = stringResource(R.string.col_actions),
            centered = true,
            modifier = Modifier.width(ACTIONS_COL_WIDTH)
        )
    }
}

@Composable
private fun HeaderCellText(
    text: String,
    modifier: Modifier = Modifier,
    centered: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 8.dp),
        contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
    }
}

@Composable
private fun CompactStickyScheduleRow(
    row: ScheduleRow,
    rowBg: Color,
    stickyTaskWidth: Dp,
    horizontalScrollState: ScrollState,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    focusedCell: FocusedCell?,
    onToggleDone: () -> Unit,
    onPickStartTime: () -> Unit,
    onPickEndTime: () -> Unit,
    onTaskChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onReasonChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onCellFocused: (FocusedCell?) -> Unit,
    onTabNext: (Long, EditableColumn) -> Unit,
    onEnterDown: (Long, EditableColumn) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .background(rowBg)
            .testTag("schedule_row_${row.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TactileCheckboxCell(
            rowId = row.id,
            checked = row.isDone,
            onToggle = onToggleDone,
            modifier = Modifier.width(DONE_COL_WIDTH)
        )
        GridVerticalHairline()
        InlineSpreadsheetCell(
            rowId = row.id,
            value = row.task,
            placeholder = stringResource(R.string.hint_task),
            isDone = row.isDone,
            isRequestedFocus = focusedCell == FocusedCell(row.id, EditableColumn.TASK),
            textStyle = MaterialTheme.typography.bodyLarge,
            imeAction = ImeAction.Next,
            testTagName = "cell_task_${row.id}",
            onValueChange = onTaskChange,
            onFocused = { onCellFocused(FocusedCell(row.id, EditableColumn.TASK)) },
            onFocusCleared = {
                if (focusedCell == FocusedCell(row.id, EditableColumn.TASK)) onCellFocused(null)
            },
            onTabNext = { onTabNext(row.id, EditableColumn.TASK) },
            onEnterDown = { onEnterDown(row.id, EditableColumn.TASK) },
            modifier = Modifier.width(stickyTaskWidth)
        )
        StickyEdgeIndicator(isScrolled = horizontalScrollState.value > 0)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(horizontalScrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimePickerCell(
                timeValue = row.startTime,
                isDone = row.isDone,
                contentDesc = stringResource(R.string.cd_pick_start_time),
                testTagName = "cell_start_time_${row.id}",
                onClick = onPickStartTime,
                modifier = Modifier.width(START_TIME_COL_WIDTH)
            )
            GridVerticalHairline()
            TimePickerCell(
                timeValue = row.endTime,
                isDone = row.isDone,
                contentDesc = stringResource(R.string.cd_pick_end_time),
                testTagName = "cell_end_time_${row.id}",
                onClick = onPickEndTime,
                modifier = Modifier.width(END_TIME_COL_WIDTH)
            )
            GridVerticalHairline()
            CategoryDropdownCell(
                rowId = row.id,
                selectedCategory = row.category,
                isDone = row.isDone,
                onCategorySelected = onCategoryChange,
                modifier = Modifier.width(CATEGORY_COL_WIDTH)
            )
            GridVerticalHairline()
            InlineSpreadsheetCell(
                rowId = row.id,
                value = row.reason,
                placeholder = stringResource(R.string.hint_reason),
                isDone = row.isDone,
                isRequestedFocus = focusedCell == FocusedCell(row.id, EditableColumn.REASON),
                textStyle = MaterialTheme.typography.bodyMedium,
                imeAction = ImeAction.Done,
                testTagName = "cell_reason_${row.id}",
                onValueChange = onReasonChange,
                onFocused = { onCellFocused(FocusedCell(row.id, EditableColumn.REASON)) },
                onFocusCleared = {
                    if (focusedCell == FocusedCell(row.id, EditableColumn.REASON)) onCellFocused(null)
                },
                onTabNext = { onTabNext(row.id, EditableColumn.REASON) },
                onEnterDown = { onEnterDown(row.id, EditableColumn.REASON) },
                modifier = Modifier.width(REASON_COL_WIDTH)
            )
            GridVerticalHairline()
            RowActionsCell(
                rowId = row.id,
                canMoveUp = canMoveUp,
                canMoveDown = canMoveDown,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onDelete = onDelete,
                modifier = Modifier.width(ACTIONS_COL_WIDTH)
            )
        }
    }
}

@Composable
private fun ExpandedScheduleRow(
    row: ScheduleRow,
    rowBg: Color,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    focusedCell: FocusedCell?,
    onToggleDone: () -> Unit,
    onPickStartTime: () -> Unit,
    onPickEndTime: () -> Unit,
    onTaskChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onReasonChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onCellFocused: (FocusedCell?) -> Unit,
    onTabNext: (Long, EditableColumn) -> Unit,
    onEnterDown: (Long, EditableColumn) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .background(rowBg)
            .testTag("schedule_row_${row.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TactileCheckboxCell(
            rowId = row.id,
            checked = row.isDone,
            onToggle = onToggleDone,
            modifier = Modifier.width(DONE_COL_WIDTH)
        )
        GridVerticalHairline()
        TimePickerCell(
            timeValue = row.startTime,
            isDone = row.isDone,
            contentDesc = stringResource(R.string.cd_pick_start_time),
            testTagName = "cell_start_time_${row.id}",
            onClick = onPickStartTime,
            modifier = Modifier.width(START_TIME_COL_WIDTH)
        )
        GridVerticalHairline()
        TimePickerCell(
            timeValue = row.endTime,
            isDone = row.isDone,
            contentDesc = stringResource(R.string.cd_pick_end_time),
            testTagName = "cell_end_time_${row.id}",
            onClick = onPickEndTime,
            modifier = Modifier.width(END_TIME_COL_WIDTH)
        )
        GridVerticalHairline()
        InlineSpreadsheetCell(
            rowId = row.id,
            value = row.task,
            placeholder = stringResource(R.string.hint_task),
            isDone = row.isDone,
            isRequestedFocus = focusedCell == FocusedCell(row.id, EditableColumn.TASK),
            textStyle = MaterialTheme.typography.bodyLarge,
            imeAction = ImeAction.Next,
            testTagName = "cell_task_${row.id}",
            onValueChange = onTaskChange,
            onFocused = { onCellFocused(FocusedCell(row.id, EditableColumn.TASK)) },
            onFocusCleared = {
                if (focusedCell == FocusedCell(row.id, EditableColumn.TASK)) onCellFocused(null)
            },
            onTabNext = { onTabNext(row.id, EditableColumn.TASK) },
            onEnterDown = { onEnterDown(row.id, EditableColumn.TASK) },
            modifier = Modifier.weight(1.25f)
        )
        GridVerticalHairline()
        CategoryDropdownCell(
            rowId = row.id,
            selectedCategory = row.category,
            isDone = row.isDone,
            onCategorySelected = onCategoryChange,
            modifier = Modifier.width(CATEGORY_COL_WIDTH)
        )
        GridVerticalHairline()
        InlineSpreadsheetCell(
            rowId = row.id,
            value = row.reason,
            placeholder = stringResource(R.string.hint_reason),
            isDone = row.isDone,
            isRequestedFocus = focusedCell == FocusedCell(row.id, EditableColumn.REASON),
            textStyle = MaterialTheme.typography.bodyMedium,
            imeAction = ImeAction.Done,
            testTagName = "cell_reason_${row.id}",
            onValueChange = onReasonChange,
            onFocused = { onCellFocused(FocusedCell(row.id, EditableColumn.REASON)) },
            onFocusCleared = {
                if (focusedCell == FocusedCell(row.id, EditableColumn.REASON)) onCellFocused(null)
            },
            onTabNext = { onTabNext(row.id, EditableColumn.REASON) },
            onEnterDown = { onEnterDown(row.id, EditableColumn.REASON) },
            modifier = Modifier.weight(1.25f)
        )
        GridVerticalHairline()
        RowActionsCell(
            rowId = row.id,
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onDelete = onDelete,
            modifier = Modifier.width(ACTIONS_COL_WIDTH)
        )
    }
}

@Composable
private fun AddRowGridFooter(
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("add_row_footer_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = stringResource(R.string.action_add_row),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun EmptySpreadsheetState(
    hasDefaultTemplate: Boolean,
    onAddFirstRow: () -> Unit,
    onCopyYesterday: () -> Unit,
    onApplyTemplate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("empty_schedule_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.GridOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.empty_day_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.empty_day_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onAddFirstRow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("empty_add_first_row_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.empty_action_add_first))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCopyYesterday,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("empty_copy_yesterday_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.empty_action_copy_yesterday),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            if (hasDefaultTemplate) {
                OutlinedButton(
                    onClick = onApplyTemplate,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("empty_apply_template_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAddCheck,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.empty_action_apply_template),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
