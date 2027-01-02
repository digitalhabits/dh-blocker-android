package net.kollnig.reddblockandroid.ui.screen

import android.content.pm.PackageManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material3.ListItem
import androidx.compose.material3.InputChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.kollnig.reddblockandroid.R
import net.kollnig.reddblockandroid.data.Schedule
import net.kollnig.reddblockandroid.data.ScheduleTiming
import net.kollnig.reddblockandroid.data.WordCount
import net.kollnig.reddblockandroid.schedule.Schedules
import net.kollnig.reddblockandroid.util.normaliseDomain
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.UUID

private enum class EditorSection {
    WHAT_TO_BLOCK,
    WHEN_TO_BLOCK,
    TO_STOP_EARLY
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateScheduleScreen(
    scheduleId: String?,
    onBackPressed: () -> Unit,
    onSaveComplete: () -> Unit,
    onFrictionGateRequired: (wordCount: Int, onPassed: () -> Unit) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val existingSchedule = scheduleId?.let { Schedules.get(it) }

    var scheduleName by rememberSaveable { mutableStateOf(existingSchedule?.name ?: "") }
    var scheduleType by rememberSaveable {
        mutableStateOf(existingSchedule?.timing?.type ?: ScheduleTiming.ScheduleType.WEEKLY)
    }
    var selectedTime by rememberSaveable {
        mutableStateOf(existingSchedule?.timing?.time ?: LocalTime.of(9, 0))
    }
    var selectedEndTime by rememberSaveable {
        mutableStateOf(existingSchedule?.timing?.endTime ?: LocalTime.of(17, 0))
    }
    var selectedDays by rememberSaveable {
        mutableStateOf(existingSchedule?.timing?.daysOfWeek ?: emptySet())
    }
    var blockedApps by rememberSaveable { mutableStateOf(existingSchedule?.blockedApps ?: emptyList()) }
    val websites = rememberSaveable(saver = WebsiteSelection.Saver) {
        WebsiteSelection(existingSchedule?.blockedWebsites.orEmpty())
    }
    var frictionWordCount by rememberSaveable { mutableIntStateOf(existingSchedule?.frictionWordCount ?: 15) }
    var autoReenableMinutes by rememberSaveable { mutableIntStateOf(existingSchedule?.autoReenableMinutes ?: 1440) }

    var expandedSection by rememberSaveable { mutableStateOf<EditorSection?>(if (existingSchedule == null) EditorSection.WHAT_TO_BLOCK else null) }
    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showStartTimePicker by rememberSaveable { mutableStateOf(false) }
    var showEndTimePicker by rememberSaveable { mutableStateOf(false) }

    val autoReenableOptions = listOf(
        0 to stringResource(R.string.auto_reenable_never),
        5 to stringResource(R.string.auto_reenable_5min),
        10 to stringResource(R.string.auto_reenable_10min),
        15 to stringResource(R.string.auto_reenable_15min),
        30 to stringResource(R.string.auto_reenable_30min),
        60 to stringResource(R.string.auto_reenable_1hr),
        120 to stringResource(R.string.auto_reenable_2hr),
        240 to stringResource(R.string.auto_reenable_4hr),
        480 to stringResource(R.string.auto_reenable_8hr),
        1440 to stringResource(R.string.auto_reenable_24hr)
    )
    val selectedAutoReenableLabel = autoReenableOptions.firstOrNull { it.first == autoReenableMinutes }?.second
        ?: stringResource(R.string.auto_reenable_never)
    fun buildSchedule(): Schedule {
        val timing = ScheduleTiming(
            type = scheduleType,
            timeHour = if (scheduleType != ScheduleTiming.ScheduleType.MANUAL) selectedTime.hour else null,
            timeMinute = if (scheduleType != ScheduleTiming.ScheduleType.MANUAL) selectedTime.minute else null,
            endTimeHour = if (scheduleType != ScheduleTiming.ScheduleType.MANUAL) selectedEndTime.hour else null,
            endTimeMinute = if (scheduleType != ScheduleTiming.ScheduleType.MANUAL) selectedEndTime.minute else null,
            daysOfWeek = if (scheduleType == ScheduleTiming.ScheduleType.WEEKLY) selectedDays else emptySet()
        )
        return Schedule(
            id = existingSchedule?.id ?: UUID.randomUUID().toString(),
            name = scheduleName.trim(),
            isEnabled = if (existingSchedule != null) {
                if (existingSchedule.timing.type != ScheduleTiming.ScheduleType.MANUAL &&
                    scheduleType == ScheduleTiming.ScheduleType.MANUAL
                ) false else existingSchedule.isEnabled
            } else {
                scheduleType != ScheduleTiming.ScheduleType.MANUAL
            },
            timing = timing,
            blockedApps = blockedApps,
            blockedWebsites = websites.domains,
            frictionWordCount = frictionWordCount,
            autoReenableMinutes = autoReenableMinutes
        )
    }

    fun isStrictlyMoreRestrictive(original: Schedule, updated: Schedule): Boolean {
        if (!updated.blockedApps.containsAll(original.blockedApps)) return false
        if (!updated.blockedWebsites.containsAll(original.blockedWebsites)) return false
        if (updated.frictionWordCount < original.frictionWordCount) return false
        if (updated.timing.type != original.timing.type) return false
        if (updated.timing.timeHour != original.timing.timeHour ||
            updated.timing.timeMinute != original.timing.timeMinute ||
            updated.timing.endTimeHour != original.timing.endTimeHour ||
            updated.timing.endTimeMinute != original.timing.endTimeMinute
        ) return false
        if (updated.timing.daysOfWeek != original.timing.daysOfWeek) return false
        if (updated.autoReenableMinutes != original.autoReenableMinutes) return false
        return true
    }

    fun saveSchedule() {
        if (scheduleName.isBlank()) return
        if (!websites.commit()) {
            expandedSection = EditorSection.WHAT_TO_BLOCK
            return
        }
        val schedule = buildSchedule()
        if (existingSchedule != null &&
            Schedules.isScheduleActive(existingSchedule.id) &&
            !isStrictlyMoreRestrictive(existingSchedule, schedule)
        ) {
            onFrictionGateRequired(existingSchedule.frictionWordCount) {
                Schedules.save(schedule, context)
                onSaveComplete()
            }
            return
        }
        Schedules.save(schedule, context)
        onSaveComplete()
    }

    val appNameCache = remember(blockedApps) {
        blockedApps.associateWith { pkg ->
            try {
                context.packageManager.getApplicationLabel(
                    context.packageManager.getApplicationInfo(pkg, 0)
                ).toString()
            } catch (_: PackageManager.NameNotFoundException) {
                pkg
            }
        }
    }
    val daysSummary = selectedDays
        .sortedBy { it.value }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
    val whenSummary = when (scheduleType) {
        ScheduleTiming.ScheduleType.MANUAL -> stringResource(R.string.when_to_block_summary_manual)
        ScheduleTiming.ScheduleType.DAILY -> stringResource(
            R.string.when_to_block_summary_daily,
            selectedTime.toString(),
            selectedEndTime.toString()
        )
        ScheduleTiming.ScheduleType.WEEKLY -> stringResource(
            R.string.when_to_block_summary_weekly,
            daysSummary.ifEmpty { stringResource(R.string.no_days_selected) },
            selectedTime.toString(),
            selectedEndTime.toString()
        )
    }

    val scroll = rememberScrollState()
    if (showAppPicker) {
        AppPickerScreen(
            alreadySelected = blockedApps.toSet(),
            onAppsSelected = { selected ->
                blockedApps = (blockedApps + selected).distinct()
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false }
        )
        return
    }

    val spaceIndex = remember(scheduleId) {
        val spaces = Schedules.getAll()
        spaces.indexOfFirst { it.id == scheduleId }.takeIf { it >= 0 } ?: spaces.size
    }
    Scaffold(
        topBar = {
            EditorTopBar(
                title = stringResource(if (existingSchedule != null) R.string.edit_focus_space else R.string.new_focus_space),
                onBack = onBackPressed,
                saveEnabled = scheduleName.isNotBlank(),
                onSave = ::saveSchedule
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()
                .verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = scheduleName,
                onValueChange = { scheduleName = it },
                label = { Text(stringResource(R.string.focus_space_name)) },
                leadingIcon = if (scheduleName.isBlank()) null else {
                    { SpaceInitial(scheduleName, spaceIndex) }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                singleLine = true
            )

            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column {
                    EditorSummaryRow(
                        icon = Icons.Rounded.Apps,
                        title = stringResource(R.string.what_to_block),
                        summary = stringResource(
                            R.string.what_to_block_summary,
                            pluralStringResource(R.plurals.website_count, websites.domains.size, websites.domains.size),
                            pluralStringResource(R.plurals.app_count, blockedApps.size, blockedApps.size)
                        ),
                        expanded = expandedSection == EditorSection.WHAT_TO_BLOCK,
                        onClick = {
                            expandedSection = if (expandedSection == EditorSection.WHAT_TO_BLOCK) null else EditorSection.WHAT_TO_BLOCK
                        }
                    ) {
                        WebsiteEditor(websites)
                        Spacer(Modifier.height(10.dp))
                        if (blockedApps.isNotEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column {
                                    blockedApps.forEachIndexed { index, pkg ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AppIcon(pkg, 32.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                appNameCache[pkg] ?: pkg,
                                                modifier = Modifier.weight(1f),
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            IconButton(
                                                onClick = { blockedApps = blockedApps - pkg },
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = stringResource(R.string.remove),
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (index < blockedApps.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        FilledTonalButton(
                            onClick = { showAppPicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_app), fontWeight = FontWeight.SemiBold)
                        }
                    }

                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    EditorSummaryRow(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(R.string.when_to_block),
                        summary = whenSummary,
                        expanded = expandedSection == EditorSection.WHEN_TO_BLOCK,
                        onClick = {
                            expandedSection = if (expandedSection == EditorSection.WHEN_TO_BLOCK) null else EditorSection.WHEN_TO_BLOCK
                        }
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val types = ScheduleTiming.ScheduleType.entries
                            types.forEachIndexed { index, type ->
                                SegmentedButton(
                                    selected = scheduleType == type,
                                    onClick = { scheduleType = type },
                                    shape = SegmentedButtonDefaults.itemShape(index, types.size)
                                ) {
                                    Text(
                                        when (type) {
                                            ScheduleTiming.ScheduleType.DAILY -> stringResource(R.string.daily)
                                            ScheduleTiming.ScheduleType.WEEKLY -> stringResource(R.string.weekly)
                                            ScheduleTiming.ScheduleType.MANUAL -> stringResource(R.string.manual)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (scheduleType != ScheduleTiming.ScheduleType.MANUAL) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TimeChoiceCard(
                                    label = stringResource(R.string.start_time),
                                    time = selectedTime,
                                    modifier = Modifier.weight(1f),
                                    onClick = { showStartTimePicker = true }
                                )
                                TimeChoiceCard(
                                    label = stringResource(R.string.end_time),
                                    time = selectedEndTime,
                                    modifier = Modifier.weight(1f),
                                    onClick = { showEndTimePicker = true }
                                )
                            }
                        }
                        if (scheduleType == ScheduleTiming.ScheduleType.WEEKLY) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                stringResource(R.string.days),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                DayOfWeek.entries.forEach { day ->
                                    val isSelected = day in selectedDays
                                    val label = day.getDisplayName(TextStyle.FULL, locale)
                                    Box(
                                        modifier = Modifier.size(48.dp)
                                            .semantics { contentDescription = label }
                                            .toggleable(isSelected, role = Role.Checkbox) {
                                                selectedDays = if (it) selectedDays + day else selectedDays - day
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(38.dp),
                                            shape = CircleShape,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    day.getDisplayName(TextStyle.NARROW, locale),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    EditorSummaryRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.to_stop_early),
                        summary = stringResource(R.string.stop_early_summary, frictionWordCount, selectedAutoReenableLabel),
                        expanded = expandedSection == EditorSection.TO_STOP_EARLY,
                        onClick = {
                            expandedSection = if (expandedSection == EditorSection.TO_STOP_EARLY) null else EditorSection.TO_STOP_EARLY
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.friction_word_count),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                frictionWordCount.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = frictionWordCount.toFloat(),
                            onValueChange = { frictionWordCount = it.toInt() },
                            valueRange = WordCount.MIN.toFloat()..WordCount.MAX.toFloat(),
                            steps = WordCount.MAX - WordCount.MIN - 1,
                            modifier = Modifier.fillMaxWidth(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text(
                            stringResource(R.string.friction_word_count_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.auto_reenable), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(7.dp))
                        var durationMenuExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = durationMenuExpanded,
                            onExpandedChange = { durationMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedAutoReenableLabel,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = durationMenuExpanded)
                                },
                                modifier = Modifier.fillMaxWidth().menuAnchor(),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = durationMenuExpanded,
                                onDismissRequest = { durationMenuExpanded = false }
                            ) {
                                autoReenableOptions.forEach { (minutes, label) ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            autoReenableMinutes = minutes
                                            durationMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.auto_reenable_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (existingSchedule != null) {
                TextButton(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.Delete, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.delete_focus_space))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showStartTimePicker) {
        TimePickerDialog(
            initialTime = selectedTime,
            onConfirm = {
                selectedTime = it
                showStartTimePicker = false
            },
            onDismiss = { showStartTimePicker = false }
        )
    }
    if (showEndTimePicker) {
        TimePickerDialog(
            initialTime = selectedEndTime,
            onConfirm = {
                selectedEndTime = it
                showEndTimePicker = false
            },
            onDismiss = { showEndTimePicker = false }
        )
    }
    if (showDeleteDialog && existingSchedule != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_focus_space), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.delete_focus_space_confirm, existingSchedule.name)) },
            confirmButton = {
                TextButton(onClick = {
                    if (Schedules.isScheduleActive(existingSchedule.id)) {
                        showDeleteDialog = false
                        onFrictionGateRequired(existingSchedule.frictionWordCount) {
                            Schedules.delete(existingSchedule.id, context)
                            onSaveComplete()
                        }
                    } else {
                        Schedules.delete(existingSchedule.id, context)
                        showDeleteDialog = false
                        onSaveComplete()
                    }
                }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun EditorSummaryRow(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(icon, null) },
        headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(summary) },
        trailingContent = {
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                stringResource(if (expanded) R.string.collapse_section else R.string.expand_section)
            )
        }
    )
    if (expanded) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), content = content)
    }
}

@Composable
private fun TimeChoiceCard(
    label: String,
    time: LocalTime,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                time.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(initialHour = initialTime.hour, initialMinute = initialTime.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_time)) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

internal class WebsiteSelection(initial: List<String>) {
    companion object {
        val Saver = listSaver<WebsiteSelection, String>(
            save = { listOf(it.input, it.error.toString()) + it.domains },
            restore = { WebsiteSelection(it.drop(2)).apply { input = it[0]; error = it[1].toBoolean() } }
        )
    }

    var domains by mutableStateOf(initial)
    var input by mutableStateOf("")
    var error by mutableStateOf(false)

    fun commit(): Boolean {
        if (input.isBlank()) return true
        val domain = normaliseDomain(input)
        if (domain == null) {
            error = true
            return false
        }
        domains = (domains + domain).distinct()
        input = ""
        error = false
        return true
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WebsiteEditor(selection: WebsiteSelection) {
    if (selection.domains.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            selection.domains.forEach { domain ->
                InputChip(
                    selected = true,
                    onClick = { selection.domains = selection.domains - domain },
                    label = { Text(domain, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        Icon(Icons.Rounded.Close, stringResource(R.string.remove), Modifier.size(18.dp))
                    }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    } else {
        Text(
            stringResource(R.string.no_items_added),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
    }
    OutlinedTextField(
        value = selection.input,
        onValueChange = {
            selection.input = it
            selection.error = false
        },
        placeholder = { Text(stringResource(R.string.website_placeholder)) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        singleLine = true,
        isError = selection.error,
        supportingText = if (selection.error) {
            { Text(stringResource(R.string.invalid_website)) }
        } else null,
        trailingIcon = {
            IconButton(
                onClick = { selection.commit() },
                enabled = selection.input.isNotBlank()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_website))
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { selection.commit() }),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}
