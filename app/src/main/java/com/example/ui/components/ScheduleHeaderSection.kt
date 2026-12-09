package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DayDate
import com.example.model.MonthlyStats
import com.example.model.TaskReminderAlert
import com.example.ui.CompletionTier
import com.example.ui.theme.DayGridMonoTypography
import com.example.ui.theme.LocalDayGridColors

@Composable
fun ScheduleTopCommandBar(
    isDarkMode: Boolean,
    notificationsEnabled: Boolean,
    alertLeadMinutes: Int,
    hasDefaultTemplate: Boolean,
    hasTasks: Boolean,
    onQuickAddRow: () -> Unit,
    onOpenAlertSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onCopyYesterday: () -> Unit,
    onSaveTemplate: () -> Unit,
    onApplyTemplate: () -> Unit,
    onTestAlarm: () -> Unit,
    onClearDay: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    var routineMenuExpanded by remember { mutableStateOf(false) }
    var backupMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand Identity
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }

        // Action Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Quick Add Row Shortcut
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .height(36.dp)
                    .clickable(onClick = onQuickAddRow)
                    .testTag("quick_add_row_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_quick_add_row),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_add_row),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Advance Alert Settings & Live Lead-Time Pill (1m / 5m / 10m)
            val notifBg by animateColorAsState(
                targetValue = if (notificationsEnabled) {
                    gridColors.notifActiveBg
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
                animationSpec = tween(180),
                label = "notif_btn_bg"
            )
            val notifTint by animateColorAsState(
                targetValue = if (notificationsEnabled) {
                    gridColors.notifActiveContent
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(180),
                label = "notif_btn_tint"
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = notifBg,
                modifier = Modifier
                    .height(36.dp)
                    .clickable(onClick = onOpenAlertSettings)
                    .testTag("notifications_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (notificationsEnabled) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Outlined.NotificationsOff
                        },
                        contentDescription = stringResource(R.string.cd_toggle_notifications),
                        tint = notifTint,
                        modifier = Modifier.size(18.dp)
                    )
                    if (notificationsEnabled) {
                        Text(
                            text = stringResource(R.string.badge_minutes_compact, alertLeadMinutes),
                            style = DayGridMonoTypography.counterLabel,
                            color = notifTint
                        )
                    }
                }
            }

            // Routine / Templates Menu
            Box {
                IconButton(
                    onClick = { routineMenuExpanded = true },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("routine_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAddCheck,
                        contentDescription = stringResource(R.string.cd_routine_menu),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }

                DropdownMenu(
                    expanded = routineMenuExpanded,
                    onDismissRequest = { routineMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_copy_yesterday)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            routineMenuExpanded = false
                            onCopyYesterday()
                        },
                        modifier = Modifier.testTag("menu_copy_yesterday")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_apply_template)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PlaylistAddCheck,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        enabled = hasDefaultTemplate,
                        onClick = {
                            routineMenuExpanded = false
                            onApplyTemplate()
                        },
                        modifier = Modifier.testTag("menu_apply_template")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_save_template)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            routineMenuExpanded = false
                            onSaveTemplate()
                        },
                        modifier = Modifier.testTag("menu_save_template")
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_test_alarm)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            routineMenuExpanded = false
                            onTestAlarm()
                        },
                        modifier = Modifier.testTag("menu_test_alarm")
                    )
                    if (hasTasks) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.action_clear_day),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                routineMenuExpanded = false
                                onClearDay()
                            },
                            modifier = Modifier.testTag("menu_clear_day")
                        )
                    }
                }
            }

            // Backup (CSV / JSON) Menu
            Box {
                IconButton(
                    onClick = { backupMenuExpanded = true },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("backup_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ImportExport,
                        contentDescription = stringResource(R.string.cd_backup_menu),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }

                DropdownMenu(
                    expanded = backupMenuExpanded,
                    onDismissRequest = { backupMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_export_csv)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.TableChart,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            backupMenuExpanded = false
                            onExportCsv()
                        },
                        modifier = Modifier.testTag("menu_export_csv")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_export_json)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            backupMenuExpanded = false
                            onExportJson()
                        },
                        modifier = Modifier.testTag("menu_export_json")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_import_json)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            backupMenuExpanded = false
                            onImportJson()
                        },
                        modifier = Modifier.testTag("menu_import_json")
                    )
                }
            }

            // Light / Dark Mode Toggle
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun InAppReminderBanner(
    alert: TaskReminderAlert?,
    isAlarmRinging: Boolean,
    onStopAlarm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val bellScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isAlarmRinging) 1.22f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarm_bell_scale"
    )

    AnimatedVisibility(
        visible = alert != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        if (alert != null) {
            val borderColor = if (isAlarmRinging) {
                MaterialTheme.colorScheme.error
            } else {
                gridColors.reminderBannerBorder
            }
            val accentColor = if (isAlarmRinging) {
                MaterialTheme.colorScheme.error
            } else {
                gridColors.reminderBannerAccent
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("in_app_reminder_banner"),
                shape = RoundedCornerShape(10.dp),
                color = gridColors.reminderBannerBg,
                border = BorderStroke(if (isAlarmRinging) 1.5.dp else 1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(if (isAlarmRinging) bellScale else 1f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAlarmRinging) {
                                stringResource(R.string.banner_alarm_starts_in, alert.leadMinutes, alert.startTime)
                            } else {
                                stringResource(R.string.banner_reminder_starts_in, alert.leadMinutes, alert.startTime)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                        Text(
                            text = alert.taskTitle.ifBlank { stringResource(R.string.notif_untitled_task) },
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (alert.reason.isNotBlank()) {
                            Text(
                                text = alert.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isAlarmRinging) {
                        Button(
                            onClick = onStopAlarm,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("stop_alarm_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StopCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.action_stop_alarm),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onStopAlarm,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("dismiss_reminder_banner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_dismiss_reminder),
                                tint = gridColors.reminderBannerAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DateSwitcherBar(
    selectedDate: DayDate,
    today: DayDate,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (DayDate) -> Unit,
    onOpenDatePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val yesterday = remember(today) { today.minusDays(1) }
    val tomorrow = remember(today) { today.plusDays(1) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = gridColors.sheetSurface,
            border = BorderStroke(1.dp, gridColors.gridBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPreviousDay,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("prev_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_previous_day),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenDatePicker)
                        .padding(horizontal = 8.dp)
                        .testTag("date_picker_trigger"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = stringResource(R.string.cd_pick_date),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = selectedDate.formatDisplay(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectedDate.key,
                        style = DayGridMonoTypography.counterLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("next_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_next_day),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickDateChip(
                label = stringResource(R.string.nav_yesterday),
                isSelected = selectedDate == yesterday,
                onClick = { onSelectDate(yesterday) },
                testTagName = "chip_yesterday",
                modifier = Modifier.weight(1f)
            )
            QuickDateChip(
                label = stringResource(R.string.nav_today),
                isSelected = selectedDate == today,
                onClick = { onSelectDate(today) },
                testTagName = "chip_today",
                modifier = Modifier.weight(1f)
            )
            QuickDateChip(
                label = stringResource(R.string.nav_tomorrow),
                isSelected = selectedDate == tomorrow,
                onClick = { onSelectDate(tomorrow) },
                testTagName = "chip_tomorrow",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else gridColors.sheetSurface,
        animationSpec = tween(160),
        label = "date_chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "date_chip_fg"
    )

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else gridColors.gridBorder
        ),
        modifier = modifier
            .height(32.dp)
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DualCompletionAnalyticsHeader(
    selectedDate: DayDate,
    completedCount: Int,
    totalCount: Int,
    completionPercent: Int,
    completionFraction: Float,
    dailyTier: CompletionTier,
    monthlyStats: MonthlyStats,
    monthlyTier: CompletionTier,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Daily Completion Card
        DailyAnalyticsCard(
            completedCount = completedCount,
            totalCount = totalCount,
            completionPercent = completionPercent,
            completionFraction = completionFraction,
            tier = dailyTier,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )

        // Monthly Completion Card
        MonthlyAnalyticsCard(
            monthLabel = selectedDate.formatMonthYear(),
            monthlyStats = monthlyStats,
            tier = monthlyTier,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun DailyAnalyticsCard(
    completedCount: Int,
    totalCount: Int,
    completionPercent: Int,
    completionFraction: Float,
    tier: CompletionTier,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val targetAccent = when (tier) {
        CompletionTier.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
        CompletionTier.LOW -> gridColors.progressLow
        CompletionTier.MEDIUM -> gridColors.progressMid
        CompletionTier.HIGH -> gridColors.progressHigh
    }
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 300),
        label = "daily_milestone_color"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = completionFraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "daily_bar_width"
    )
    val statusText = when {
        totalCount == 0 -> stringResource(R.string.analytics_status_empty)
        completionPercent >= 100 -> stringResource(R.string.analytics_status_complete)
        completionPercent >= 80 -> stringResource(R.string.analytics_status_strong)
        completionPercent >= 40 -> stringResource(R.string.analytics_status_mid)
        else -> stringResource(R.string.analytics_status_start)
    }

    Surface(
        modifier = modifier.testTag("daily_analytics_card"),
        shape = RoundedCornerShape(12.dp),
        color = gridColors.sheetSurface,
        border = BorderStroke(1.dp, gridColors.gridBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.analytics_daily_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = animatedAccent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = animatedAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$completionPercent%",
                    style = DayGridMonoTypography.percentageHero,
                    color = animatedAccent,
                    modifier = Modifier.testTag("completion_percentage_text")
                )
                Text(
                    text = stringResource(R.string.analytics_completed_compact, completedCount, totalCount),
                    style = DayGridMonoTypography.counterLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .testTag("completion_counter_text")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(gridColors.progressTrack)
            ) {
                if (animatedProgress > 0.002f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .clip(RoundedCornerShape(4.dp))
                            .background(animatedAccent)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyAnalyticsCard(
    monthLabel: String,
    monthlyStats: MonthlyStats,
    tier: CompletionTier,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalDayGridColors.current
    val targetAccent = when (tier) {
        CompletionTier.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
        CompletionTier.LOW -> gridColors.progressLow
        CompletionTier.MEDIUM -> gridColors.progressMid
        CompletionTier.HIGH -> gridColors.progressHigh
    }
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 300),
        label = "monthly_milestone_color"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = monthlyStats.completionFraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "monthly_bar_width"
    )

    val daysLoggedText = if (monthlyStats.daysLogged == 1) {
        stringResource(R.string.analytics_days_logged_one)
    } else {
        stringResource(R.string.analytics_days_logged_many, monthlyStats.daysLogged)
    }

    Surface(
        modifier = modifier.testTag("monthly_analytics_card"),
        shape = RoundedCornerShape(12.dp),
        color = gridColors.sheetSurface,
        border = BorderStroke(1.dp, gridColors.gridBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.analytics_monthly_label, monthLabel).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${monthlyStats.completionPercent}%",
                    style = DayGridMonoTypography.percentageHero,
                    color = animatedAccent,
                    modifier = Modifier.testTag("monthly_percentage_text")
                )
                Text(
                    text = daysLoggedText,
                    style = DayGridMonoTypography.counterLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .testTag("monthly_days_logged_text")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(gridColors.progressTrack)
            ) {
                if (animatedProgress > 0.002f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .clip(RoundedCornerShape(4.dp))
                            .background(animatedAccent.copy(alpha = 0.85f))
                    )
                }
            }
        }
    }
}
