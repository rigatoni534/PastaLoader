@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.rigatoni534.pastaloader.modern

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.rigatoni534.pastaloader.core.AppState
import com.rigatoni534.pastaloader.core.R as CoreR
import kotlinx.coroutines.launch

/** What a card needs to draw, copied out of the (plain Java) model so Compose can tell when it changed. */
data class Row(
    val key: String,
    val title: String,
    val summary: String,
    val group: String,
    val channel: String?,
    val icon: Int,
    val kind: AppState.Kind,
    val phase: AppState.Phase,
    val progress: Float,
    val installed: String?,
    val latest: String?,
    val notes: String,
    val error: String?,
    val needs: String,
    val canOpen: Boolean,
    val pageUrl: String?,
    val custom: Boolean,
)

private fun iconFor(name: String): Int = when (name) {
    "ms_chat_bubble" -> CoreR.drawable.ms_chat_bubble
    "ms_keyboard" -> CoreR.drawable.ms_keyboard
    "ms_science_fill" -> CoreR.drawable.ms_science_fill
    else -> CoreR.drawable.ms_download
}

private fun snapshot(holder: ModelHolder): List<Row> = holder.model.states().map { s ->
    Row(
        key = s.def.key, title = s.def.title, summary = s.def.summary, group = s.def.group, channel = s.def.channel,
        icon = iconFor(s.def.icon), kind = s.kind(), phase = s.phase, progress = s.progress,
        installed = s.installedVersion, latest = s.latest?.version, notes = s.latest?.notes ?: "",
        error = s.error, needs = s.needsText(), canOpen = holder.model.openIntent(s) != null,
        pageUrl = s.latest?.pageUrl ?: s.def.pageUrl, custom = s.def.custom,
    )
}

@Composable
fun HomeScreen(holder: ModelHolder, prefs: Prefs) {
    val context = LocalContext.current
    val model = holder.model
    val rows = remember(holder.tick) { snapshot(holder) }
    val updates = rows.count { it.kind == AppState.Kind.UPDATE }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbar = remember { SnackbarHostState() }
    var showSettings by remember { mutableStateOf(false) }
    var notesFor by remember { mutableStateOf<Row?>(null) }

    LaunchedEffect(holder.message) {
        holder.message?.let { snackbar.showSnackbar(it); holder.message = null }
    }

    Box(Modifier.fillMaxSize()) {
    // Pastaboard's jelly: shapes bounce, squish and spin behind everything (and fade out lower down).
    JellyShapes(Modifier.fillMaxSize(), fadeFrom = 0.3f)
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("PastaLoader") },
                subtitle = { Text("Modern · Android 12+") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(painterResource(CoreR.drawable.ms_tune), "Look and feel")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = model.refreshing(),
            onRefresh = { model.refresh() },
            modifier = Modifier.padding(top = padding.calculateTopPadding()),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item("hero") {
                    Hero(
                        checking = model.refreshing(), updates = updates, onUpdateAll = { model.updateAll() },
                        onRefresh = { model.refresh() },
                    )
                }
                var lastGroup = ""
                rows.forEach { row ->
                    if (row.group != lastGroup) {
                        lastGroup = row.group
                        item("h-${row.group}") { GroupHeader(row.group) }
                    }
                    item(row.key) {
                        AppCard(
                            row,
                            onInstall = { rows.firstOrNull { it.key == row.key }?.let { r -> model.states().first { it.def.key == r.key }.let(model::install) } },
                            onOpen = { model.states().first { it.def.key == row.key }.let { s -> model.openIntent(s)?.let { context.start(it) } } },
                            onUninstall = { model.states().first { it.def.key == row.key }.let { s -> context.start(model.uninstallIntent(s)) } },
                            onNotes = { notesFor = row },
                            onPage = { row.pageUrl?.let { context.start(Intent(Intent.ACTION_VIEW, Uri.parse(it))) } },
                            onRemove = { model.states().first { it.def.key == row.key }.let(model::removeCustom) },
                        )
                    }
                }
                item("add") { AddRepoCard(adding = model.adding(), onAdd = { model.addRepo(it) }) }
            }
        }
    }
    }

    notesFor?.let { r ->
        AlertDialog(
            onDismissRequest = { notesFor = null },
            title = { Text("${r.title} ${r.latest ?: ""}", style = MaterialTheme.typography.headlineSmallEmphasized) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(plainNotes(r.notes), style = MaterialTheme.typography.bodyMedium) } },
            confirmButton = { TextButton(onClick = { notesFor = null }) { Text("Close") } },
        )
    }

    holder.permissionIntent?.let { settings ->
        AlertDialog(
            onDismissRequest = { holder.permissionIntent = null },
            icon = { Icon(painterResource(CoreR.drawable.ms_verified), null) },
            title = { Text("Allow installing apps") },
            text = { Text("Android needs you to allow PastaLoader to install apps. Turn on “Allow from this source”, then come back and tap again.") },
            confirmButton = { Button(onClick = { holder.permissionIntent = null; context.start(settings) }, shapes = ButtonDefaults.shapes()) { Text("Open settings") } },
            dismissButton = { TextButton(onClick = { holder.permissionIntent = null }) { Text("Not now") } },
        )
    }

    if (showSettings) SettingsSheet(prefs) { showSettings = false }
}

private fun Context.start(i: Intent) {
    runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun plainNotes(markdown: String): String =
    markdown.lines().map { it.trim().trimStart('#').trim().removePrefix("- ").removePrefix("* ").replace("**", "") }
        .filter { it.isNotBlank() }.joinToString("\n").ifBlank { "No release notes." }

@Composable
private fun GroupHeader(name: String) {
    Row(Modifier.padding(start = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(MaterialShapes.Cookie4Sided.toShape()).background(MaterialTheme.colorScheme.primary))
        Spacer(Modifier.width(10.dp))
        Text(name, style = MaterialTheme.typography.titleMediumEmphasized, color = MaterialTheme.colorScheme.primary)
    }
}

/** The big card at the top: how things stand, and "Update all". Tap the shape and it turns into another one. */
@Composable
private fun Hero(checking: Boolean, updates: Int, onUpdateAll: () -> Unit, onRefresh: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val hasUpdates = updates > 0
    val container = if (hasUpdates) colors.accentCard else colors.primaryContainer
    val onContainer = if (hasUpdates) colors.onAccentCard else colors.onPrimaryContainer
    val shapes = remember { listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.SoftBurst, MaterialShapes.Flower, MaterialShapes.Sunny) }
    var index by remember { mutableIntStateOf(0) }
    var from by remember { mutableIntStateOf(0) }
    val morph = remember(from, index) { Morph(shapes[from], shapes[index]) }
    val progress = remember { Animatable(1f) }
    val spin = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    Surface(shape = RoundedCornerShape(32.dp), color = container, contentColor = onContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(72.dp).clip(MorphShape(morph, progress.value, spin.value)).background(colors.primary)
                        .clickable(interactionSource = null, indication = null) {
                            from = index; index = (index + 1) % shapes.size
                            scope.launch { progress.snapTo(0f); progress.animateTo(1f, spec) }
                            scope.launch { spin.animateTo(spin.value + 120f, spec) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (checking) LoadingIndicator(Modifier.size(44.dp), color = colors.onPrimary)
                    else Icon(painterResource(if (hasUpdates) CoreR.drawable.ms_download_fill else CoreR.drawable.ms_check_fill), null, tint = colors.onPrimary, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when { checking -> "Checking…"; hasUpdates -> if (updates == 1) "1 update ready" else "$updates updates ready"; else -> "All up to date" },
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                    Text(
                        if (hasUpdates) "Update everything in one go." else "Pull down to look again.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasUpdates) Button(onClick = onUpdateAll, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(CoreR.drawable.ms_download), null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Update all")
                }
                FilledTonalButton(onClick = onRefresh, shapes = ButtonDefaults.shapes(), enabled = !checking) {
                    Icon(painterResource(CoreR.drawable.ms_restart_alt), null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Check now")
                }
            }
        }
    }
}

@Composable
private fun AppCard(
    row: Row,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onUninstall: () -> Unit,
    onNotes: () -> Unit,
    onPage: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val unsupported = row.kind == AppState.Kind.UNSUPPORTED
    val hasUpdate = row.kind == AppState.Kind.UPDATE
    val busy = row.phase == AppState.Phase.DOWNLOADING || row.phase == AppState.Phase.INSTALLING
    val container = if (hasUpdate) colors.accentCard else colors.surfaceContainer
    val onContainer = if (hasUpdate) colors.onAccentCard else colors.onSurface

    // The icon is a circle that turns into a cookie when there's something to update, and spins while busy.
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val target = if (hasUpdate || busy) 1f else 0f
    val progress = remember { Animatable(target) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(target) { progress.animateTo(target, spec) }
    val spin by rememberInfiniteTransition(label = "spin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "spin",
    )

    Surface(
        shape = RoundedCornerShape(28.dp), color = container, contentColor = onContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp).alpha(if (unsupported) 0.6f else 1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(MorphShape(morph, progress.value.coerceIn(0f, 1f), if (busy) spin else 0f))
                        .background(if (hasUpdate || busy) colors.primary else colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(row.icon), null, modifier = Modifier.size(26.dp),
                        tint = if (hasUpdate || busy) colors.onPrimary else colors.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(row.title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        row.channel?.let { Chip(it) }
                    }
                    Text(statusLine(row), style = MaterialTheme.typography.bodyMedium, color = if (hasUpdate) onContainer else colors.onSurfaceVariant)
                }
            }
            Text(row.summary, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
            if (row.error != null && !busy && row.kind != AppState.Kind.UNSUPPORTED) {
                Text(row.error, style = MaterialTheme.typography.bodySmall, color = colors.error, modifier = Modifier.padding(top = 6.dp))
            }
            if (busy) {
                Spacer(Modifier.height(14.dp))
                if (row.phase == AppState.Phase.DOWNLOADING && row.progress >= 0f) LinearWavyProgressIndicator(progress = { row.progress }, modifier = Modifier.fillMaxWidth())
                else LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (!unsupported) Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    busy -> Unit
                    hasUpdate || row.kind == AppState.Kind.NOT_INSTALLED -> Button(
                        onClick = onInstall, enabled = row.latest != null, shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(painterResource(CoreR.drawable.ms_download), null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(if (hasUpdate) "Update" else "Install")
                    }
                    row.kind == AppState.Kind.UNKNOWN -> FilledTonalButton(onClick = onPage, shapes = ButtonDefaults.shapes()) { Text("Open page") }
                    row.canOpen -> FilledTonalButton(onClick = onOpen, shapes = ButtonDefaults.shapes()) { Text("Open") }
                    else -> Text("Installed", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                if (row.notes.isNotBlank() && !busy) TextButton(onClick = onNotes) { Text("What's new") }
                if (row.custom && !busy) IconButton(onClick = onRemove) { Icon(painterResource(CoreR.drawable.ms_close), "Remove ${row.title} from the list") }
                if (row.installed != null && !busy) IconButton(onClick = onUninstall) { Icon(painterResource(CoreR.drawable.ms_delete), "Uninstall ${row.title}") }
                IconButton(onClick = onPage) { Icon(painterResource(CoreR.drawable.ms_open_in_new), "Open page") }
            }
        }
    }
}

private fun statusLine(r: Row): String = when {
    r.phase == AppState.Phase.CHECKING && r.installed == null && r.latest == null -> "Checking…"
    r.phase == AppState.Phase.DOWNLOADING -> if (r.progress >= 0f) "Downloading ${(r.progress * 100).toInt()}%" else "Downloading…"
    r.phase == AppState.Phase.INSTALLING -> "Installing…"
    r.kind == AppState.Kind.UNSUPPORTED -> r.needs
    r.kind == AppState.Kind.NOT_INSTALLED -> r.latest?.let { "Version $it" } ?: if (r.error != null) "Couldn't check" else "Checking…"
    r.kind == AppState.Kind.UPDATE -> "${r.installed} → ${r.latest}"
    r.kind == AppState.Kind.UP_TO_DATE -> "Up to date · ${r.installed}"
    else -> "Installed · ${r.installed} · couldn't check"
}

@Composable
private fun Chip(text: String) {
    Text(
        text, style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.padding(start = 8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun SettingsSheet(prefs: Prefs, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Look and feel", style = MaterialTheme.typography.headlineSmallEmphasized)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { i, m ->
                    SegmentedButton(
                        selected = prefs.mode == m, onClick = { prefs.changeMode(m) },
                        shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        icon = {},
                    ) { Text(m.name) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Material You colors", style = MaterialTheme.typography.titleMedium)
                    Text("Use your wallpaper's colors.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Switch(checked = prefs.dynamic, onCheckedChange = { prefs.changeDynamic(it) })
            }
            if (!prefs.dynamic) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    SeedColors.forEachIndexed { i, c ->
                        val selected = prefs.seed == i
                        val shape = if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape
                        Box(
                            Modifier.size(44.dp).clip(shape).background(androidx.compose.ui.graphics.Color(c))
                                .border(1.dp, colors.outlineVariant, shape).clickable { prefs.changeSeed(i) },
                            contentAlignment = Alignment.Center,
                        ) { if (selected) Icon(painterResource(CoreR.drawable.ms_check), null, tint = androidx.compose.ui.graphics.Color.White) }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pure black in dark mode", style = MaterialTheme.typography.titleMedium)
                    Text("Saves battery on OLED screens.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Switch(checked = prefs.amoled, onCheckedChange = { prefs.changeAmoled(it) })
            }
            Text("PastaLoader ${BuildConfig.VERSION_NAME} · Modern", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}

/** The Repo Adder: paste a github.com address and PastaLoader works out how to get that app's APKs. */
@Composable
private fun AddRepoCard(adding: String?, onAdd: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(MaterialShapes.Cookie6Sided.toShape()).background(colors.tertiaryContainer), contentAlignment = Alignment.Center) {
                    Icon(painterResource(CoreR.drawable.ms_add), null, tint = colors.onTertiaryContainer, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Add an app", style = MaterialTheme.typography.titleMediumEmphasized)
                    Text("Paste a github.com address. It finds releases or a download page by itself.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true, enabled = adding == null,
                label = { Text("github.com/owner/name") }, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (text.isNotBlank()) onAdd(text) }),
            )
            if (adding != null) {
                Text(adding, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                LinearWavyProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Button(onClick = { onAdd(text) }, enabled = text.isNotBlank(), shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(CoreR.drawable.ms_add), null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Add")
                }
            }
            Text("Only add apps you trust: PastaLoader installs whatever that project publishes.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}
