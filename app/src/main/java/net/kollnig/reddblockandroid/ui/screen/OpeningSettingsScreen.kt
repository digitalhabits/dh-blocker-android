package net.kollnig.reddblockandroid.ui.screen

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.kollnig.reddblockandroid.R
import net.kollnig.reddblockandroid.service.OpeningPause

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OpeningSettingsScreen(onBack: () -> Unit) {
    val initial = remember { OpeningPause.selected }
    var selected by rememberSaveable { mutableStateOf(initial.filterNot(OpeningPause::isWebsite)) }
    val websites = rememberSaveable(saver = WebsiteSelection.Saver) {
        WebsiteSelection(initial.filter(OpeningPause::isWebsite).map(OpeningPause::domain))
    }
    var showWebsites by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            EditorTopBar(stringResource(R.string.opening_title), onBack, onSave = {
                if (websites.commit()) {
                    OpeningPause.selected = (selected + websites.domains.map(OpeningPause::websiteKey)).toSet()
                    onBack()
                } else {
                    showWebsites = true
                }
            })
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 16.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(R.string.opening_apps, R.string.opening_websites).forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = showWebsites == (index == 1),
                        onClick = { showWebsites = index == 1 },
                        shape = SegmentedButtonDefaults.itemShape(index, 2)
                    ) { Text(stringResource(label)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (showWebsites) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PauseHint()
                    WebsiteEditor(websites)
                }
            } else {
                AppList(selected, { selected = it }, query, { query = it }, forPause = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorTopBar(
    title: String,
    onBack: () -> Unit,
    saveEnabled: Boolean = true,
    saveLabel: String = stringResource(R.string.save),
    onSave: () -> Unit
) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
            }
        },
        actions = {
            TextButton(onClick = onSave, enabled = saveEnabled) { Text(saveLabel) }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
    )
}

@Composable
private fun PauseHint() {
    Text(stringResource(R.string.opening_hint), style = MaterialTheme.typography.bodyMedium)
    Text(
        stringResource(R.string.opening_stats, OpeningPause.shown, OpeningPause.declined, OpeningPause.completed),
        modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun AppPickerScreen(
    alreadySelected: Set<String>,
    onAppsSelected: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    BackHandler(onBack = onDismiss)
    Scaffold(
        topBar = {
            EditorTopBar(
                title = stringResource(R.string.select_apps),
                onBack = onDismiss,
                saveEnabled = selected.isNotEmpty(),
                saveLabel = stringResource(R.string.add_selected, selected.size),
                onSave = { onAppsSelected(selected) }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).imePadding().padding(horizontal = 16.dp)) {
            AppList(selected, { selected = it }, query, { query = it }, alreadySelected = alreadySelected)
        }
    }
}

@Composable
private fun AppList(
    selected: List<String>,
    onChange: (List<String>) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    alreadySelected: Set<String> = emptySet(),
    forPause: Boolean = false
) {
    val context = LocalContext.current
    var installedApps by remember { mutableStateOf<List<ApplicationInfo>?>(null) }
    var labelCache by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(alreadySelected, forPause) {
        val (apps, labels) = withContext(Dispatchers.IO) {
            val homeApps = if (!forPause) emptySet() else {
                val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                context.packageManager.queryIntentActivities(home, 0).map { it.activityInfo.packageName }.toSet()
            }
            val allApps = context.packageManager.getInstalledApplications(0)
                .filter { appInfo ->
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    val hasLauncher = context.packageManager.getLaunchIntentForPackage(appInfo.packageName) != null
                    val isNotSelf = appInfo.packageName != context.packageName
                    val eligible = if (forPause) hasLauncher && appInfo.packageName !in homeApps
                        else !isSystem || hasLauncher
                    eligible && isNotSelf && !alreadySelected.contains(appInfo.packageName)
                }
            val cache = allApps.associate {
                it.packageName to context.packageManager.getApplicationLabel(it).toString()
            }
            allApps.sortedBy { cache[it.packageName]?.lowercase() } to cache
        }
        installedApps = apps
        labelCache = labels
    }


    val filtered = remember(installedApps, query) {
        installedApps?.filter {
            query.isBlank() || labelCache[it.packageName].orEmpty().contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }
    LazyColumn(Modifier.fillMaxWidth()) {
        if (forPause) item { PauseHint() }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                placeholder = { Text(stringResource(R.string.search_apps)) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null) }
            )
        }
        if (filtered == null) {
            item {
                Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { app ->
                val pkg = app.packageName
                val checked = pkg in selected
                ListItem(
                    headlineContent = { Text(labelCache[pkg] ?: pkg) },
                    supportingContent = { Text(pkg, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { AppIcon(pkg, 40.dp) },
                    trailingContent = { Checkbox(checked, onCheckedChange = null) },
                    modifier = Modifier.toggleable(checked, role = Role.Checkbox) {
                        onChange(if (it) selected + pkg else selected - pkg)
                    }
                )
            }
        }
    }
}

@Composable
internal fun AppIcon(pkg: String, size: Dp) {
    val manager = LocalContext.current.packageManager
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, pkg, pixels) {
        value = withContext(Dispatchers.IO) {
            try {
                manager.getApplicationIcon(pkg).toBitmap(pixels, pixels).asImageBitmap()
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
    }
    Box(Modifier.size(size)) {
        icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}
