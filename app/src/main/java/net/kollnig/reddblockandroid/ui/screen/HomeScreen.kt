package net.kollnig.reddblockandroid.ui.screen

import android.icu.text.BreakIterator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.launch
import net.kollnig.reddblockandroid.R
import net.kollnig.reddblockandroid.BuildConfig
import net.kollnig.reddblockandroid.data.Schedule
import net.kollnig.reddblockandroid.service.OpeningPause
import net.kollnig.reddblockandroid.schedule.Schedules
import net.kollnig.reddblockandroid.ui.theme.SoftRed
import net.kollnig.reddblockandroid.util.TamperProtection
import net.kollnig.reddblockandroid.util.isAccessibilityServiceEnabled
import net.kollnig.reddblockandroid.util.prefs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCreateSchedule: () -> Unit,
    onEditSchedule: (Schedule) -> Unit,
    onFrictionGateRequired: (wordCount: Int, onPassed: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val footerUrl = stringResource(R.string.footer_url)
    var isAccessibilityEnabled by remember { mutableStateOf(context.isAccessibilityServiceEnabled()) }
    var schedules by remember { mutableStateOf(Schedules.getAll()) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isMenuExpanded by remember { mutableStateOf(false) }
    var chineseModeEnabled by remember { mutableStateOf(prefs.getBoolean("debug_chinese_mode_enabled", true)) }
    var showAccessibilityDialog by remember { mutableStateOf(false) }
    var showTamperProtectionDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val exportSuccessMsg = stringResource(R.string.export_success)
    val exportErrorMsg = stringResource(R.string.export_error)
    val importSuccessMsg = stringResource(R.string.import_success)
    val importErrorMsg = stringResource(R.string.import_error)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            try {
                val json = Schedules.exportSchedules()
                context.contentResolver.openOutputStream(it)?.use { out -> out.write(json.toByteArray()) }
                coroutineScope.launch { snackbarHostState.showSnackbar(exportSuccessMsg) }
            } catch (_: Exception) {
                coroutineScope.launch { snackbarHostState.showSnackbar(exportErrorMsg) }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                val json = context.contentResolver.openInputStream(it)?.use { input ->
                    input.bufferedReader().readText()
                }
                if (json != null) {
                    val importedCount = Schedules.importSchedules(json, context)
                    if (importedCount > 0) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(String.format(importSuccessMsg, importedCount))
                        }
                    } else {
                        coroutineScope.launch { snackbarHostState.showSnackbar(importErrorMsg) }
                    }
                } else {
                    coroutineScope.launch { snackbarHostState.showSnackbar(importErrorMsg) }
                }
            } catch (_: Exception) {
                coroutineScope.launch { snackbarHostState.showSnackbar(importErrorMsg) }
            }
        }
    }

    fun refreshSchedules() {
        val now = System.currentTimeMillis()
        Schedules.getAll().forEach { schedule ->
            val until = schedule.disabledUntil
            if (!schedule.isEnabled && until != null && until <= now) {
                Schedules.reEnableSchedule(context, schedule.id)
            }
        }
        schedules = Schedules.getAll()
        refreshTick++
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = context.isAccessibilityServiceEnabled()
                refreshSchedules()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    Box {
                        IconButton(onClick = { isMenuExpanded = true }) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings)
                            )
                        }
                        DropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = { isMenuExpanded = false }
                        ) {
                            if (BuildConfig.DEBUG) {
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(
                                            if (chineseModeEnabled) R.string.disable_chinese_mode
                                            else R.string.enable_chinese_mode
                                        ))
                                    },
                                    onClick = {
                                        chineseModeEnabled = !chineseModeEnabled
                                        prefs.edit().putBoolean("debug_chinese_mode_enabled", chineseModeEnabled).apply()
                                        isMenuExpanded = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.tamper_protection)) },
                                onClick = {
                                    isMenuExpanded = false
                                    showTamperProtectionDialog = true
                                },
                                leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_rules)) },
                                onClick = {
                                    isMenuExpanded = false
                                    exportLauncher.launch("reddblock_rules.json")
                                },
                                leadingIcon = { Icon(Icons.Rounded.Upload, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.import_rules)) },
                                onClick = {
                                    isMenuExpanded = false
                                    importLauncher.launch(arrayOf("*/*"))
                                },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            if (!isAccessibilityEnabled) {
                Card(
                    onClick = { showAccessibilityDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = SoftRed
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.setup_required),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(R.string.setup_required_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OpeningPauseCard()

            if (schedules.isEmpty()) {
                Card(
                    onClick = onCreateSchedule,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.EventBusy,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            stringResource(R.string.focus_space_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            stringResource(R.string.focus_space_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column {
                        schedules.forEachIndexed { index, schedule ->
                            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                            @Suppress("UNUSED_EXPRESSION") refreshTick
                            val isActive = Schedules.isScheduleActive(schedule.id)
                            ScheduleItem(
                                schedule = schedule,
                                accent = spaceColours[index % spaceColours.size],
                                isActive = isActive,
                                onClick = { onEditSchedule(schedule) },
                                onToggle = {
                                    if (isActive) {
                                        onFrictionGateRequired(schedule.frictionWordCount) {
                                            Schedules.toggle(schedule.id, context)
                                            refreshSchedules()
                                        }
                                    } else {
                                        Schedules.toggle(schedule.id, context)
                                        refreshSchedules()
                                    }
                                }
                            )
                        }
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        Row(
                            Modifier.fillMaxWidth().clickable(onClick = onCreateSchedule).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(20.dp))
                            Text(stringResource(R.string.new_focus_space), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.footer_text),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { uriHandler.openUri(footerUrl) }
                    .padding(top = 18.dp, bottom = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        if (showTamperProtectionDialog) {
            TamperProtectionDialog(
                initialEnabled = TamperProtection.isEnabled,
                initialWordCount = TamperProtection.wordCount,
                onDismiss = { showTamperProtectionDialog = false },
                onSave = { enabled, wordCount ->
                    showTamperProtectionDialog = false
                    val save = {
                        TamperProtection.isEnabled = enabled
                        TamperProtection.wordCount = wordCount
                    }
                    // Weakening protection mid-block must cost as much as the
                    // gate it would let the user skip.
                    if (Schedules.findActiveSchedule() != null &&
                        TamperProtection.wouldWeaken(enabled, wordCount)
                    ) {
                        fun requestProtectionGate() {
                            val requiredWordCount = TamperProtection.requiredWordCount()
                            onFrictionGateRequired(requiredWordCount) {
                                if (TamperProtection.requiredWordCount() > requiredWordCount) {
                                    requestProtectionGate()
                                } else {
                                    save()
                                }
                            }
                        }
                        requestProtectionGate()
                    } else {
                        save()
                    }
                }
            )
        }

        if (showAccessibilityDialog) {
            AccessibilityConsentDialog(
                onDismiss = { showAccessibilityDialog = false },
                onAgree = {
                    showAccessibilityDialog = false
                    val intent = android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    context.startActivity(intent)
                }
            )
        }
    }
}

private val spaceColours = listOf(
    Color(0xFFD05A46), Color(0xFF188877), Color(0xFF7956C0),
    Color(0xFF3875BD), Color(0xFFD58819), Color(0xFFC64F86)
)

@Composable
private fun ScheduleItem(
    schedule: Schedule,
    accent: Color,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit
) {
    val status = when {
        isActive -> stringResource(R.string.focus_space_blocking_now)
        !schedule.isEnabled && (schedule.disabledUntil ?: 0L) > System.currentTimeMillis() ->
            stringResource(R.string.focus_space_paused)
        !schedule.isEnabled -> null
        else -> stringResource(R.string.focus_space_scheduled)
    }
    val toggleDescription = stringResource(R.string.focus_space_toggle, schedule.name)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp)
                .background(accent.copy(alpha = 0.19f), CircleShape)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center
        ) {
            val initial = remember(schedule.name) {
                val name = schedule.name.trim()
                val boundary = BreakIterator.getCharacterInstance().apply { setText(name) }.next()
                name.take(boundary.coerceAtLeast(0)).uppercase()
            }
            Text(
                initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = lerp(accent, MaterialTheme.colorScheme.onSurface,
                    if (isSystemInDarkTheme()) 0.62f else 0.45f)
            )
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            Text(
                schedule.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (status != null) {
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = schedule.isEnabled,
            onCheckedChange = { onToggle() },
            modifier = Modifier.semantics { contentDescription = toggleDescription },
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.tertiary,
                checkedThumbColor = MaterialTheme.colorScheme.onTertiary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun OpeningPauseCard() {
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(OpeningPause.selected) }
    val dark = isSystemInDarkTheme()
    Surface(
        onClick = { editing = true },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (dark) Color(0xFF533326) else Color(0xFFFFDBB9),
        contentColor = if (dark) Color(0xFFFFDEC6) else Color(0xFF622C18)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Spa, null, Modifier.size(28.dp),
                tint = if (dark) Color(0xFFFFAB79) else Color(0xFFAF4820))
            Text(stringResource(R.string.opening_pause), Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium)
            if (selected.isNotEmpty()) {
                Text(
                    pluralStringResource(R.plurals.opening_selected, selected.size, selected.size),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
        }
    }
    if (editing) {
        AppPickerDialog(
            openingSelection = selected,
            alreadySelected = emptySet(),
            onAppsSelected = {
                selected = it.toSet()
                OpeningPause.selected = selected
                editing = false
            },
            onDismiss = { editing = false }
        )
    }
}
