@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package app.still.focus

import android.content.Intent
import android.content.ComponentName
import android.app.WallpaperManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Paper = Color(0xFFFFFFFF)
private val Ink = Color(0xFF000000)
private val Muted = Color(0xFF666666)
private val Accent = Color(0xFF000000)
private val Line = Color(0xFFD9D9D9)
private val Panel = Color(0xFFF2F2F2)
internal val StillColorScheme = lightColorScheme(
    primary = Ink, onPrimary = Paper, primaryContainer = Panel, onPrimaryContainer = Ink,
    inversePrimary = Paper,
    secondary = Ink, onSecondary = Paper, secondaryContainer = Panel, onSecondaryContainer = Ink,
    tertiary = Ink, onTertiary = Paper, tertiaryContainer = Panel, onTertiaryContainer = Ink,
    background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink, surfaceVariant = Panel, onSurfaceVariant = Muted,
    surfaceTint = Ink, inverseSurface = Ink, inverseOnSurface = Paper,
    error = Ink, onError = Paper, errorContainer = Panel, onErrorContainer = Ink,
    outline = Muted, outlineVariant = Line, scrim = Ink,
    surfaceBright = Paper, surfaceDim = Color(0xFFE6E6E6),
    surfaceContainerLowest = Paper, surfaceContainerLow = Color(0xFFF7F7F7),
    surfaceContainer = Panel, surfaceContainerHigh = Color(0xFFEBEBEB), surfaceContainerHighest = Color(0xFFE3E3E3),
)
private val Editorial = FontFamily(Font(R.font.instrument_serif))
private val BodyFont = FontFamily(Font(R.font.dm_sans))
private val StillTypography = Typography().let { t -> Typography(
    displayLarge=t.displayLarge.copy(fontFamily=BodyFont), displayMedium=t.displayMedium.copy(fontFamily=BodyFont), displaySmall=t.displaySmall.copy(fontFamily=BodyFont),
    headlineLarge=t.headlineLarge.copy(fontFamily=BodyFont), headlineMedium=t.headlineMedium.copy(fontFamily=BodyFont), headlineSmall=t.headlineSmall.copy(fontFamily=BodyFont),
    titleLarge=t.titleLarge.copy(fontFamily=BodyFont), titleMedium=t.titleMedium.copy(fontFamily=BodyFont), titleSmall=t.titleSmall.copy(fontFamily=BodyFont),
    bodyLarge=t.bodyLarge.copy(fontFamily=BodyFont), bodyMedium=t.bodyMedium.copy(fontFamily=BodyFont), bodySmall=t.bodySmall.copy(fontFamily=BodyFont),
    labelLarge=t.labelLarge.copy(fontFamily=BodyFont), labelMedium=t.labelMedium.copy(fontFamily=BodyFont), labelSmall=t.labelSmall.copy(fontFamily=BodyFont)) }
private val CardShape = RoundedCornerShape(24.dp)

@Composable
fun StillApp(model: StillModel = viewModel(), requestAction: String = "", onActionConsumed: () -> Unit = {}) {
    val repo = model.repository
    val data by model.data.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val loadError by model.loadError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedTaskList by rememberSaveable { mutableStateOf(TaskList.DAY) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var applyOpen by rememberSaveable { mutableStateOf(false) }
    var privacyOpen by rememberSaveable { mutableStateOf(false) }
    var restoreOpen by rememberSaveable { mutableStateOf(false) }
    var freshOpen by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val liveWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { repo.refresh() }
    val openWallpaper: () -> Unit = {
        if (data?.design?.wallpaperLayout == WallpaperLayout.SWIPE) {
            try {
                liveWallpaper.launch(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, StillWallpaperService::class.java)))
            } catch (_: android.content.ActivityNotFoundException) {
                uiScope.launch { snackbar.showSnackbar("Live wallpaper isn't available here. Choose Today + week in Studio.") }
            } catch (_: SecurityException) {
                uiScope.launch { snackbar.showSnackbar("Android blocked live wallpaper. Choose Today + week in Studio.") }
            }
        } else applyOpen = true
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { it?.let(repo::exportImage) }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(repo::backup) }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(repo::restore) }
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(repo::importPhoto) }
    val darkSurface = data?.onboarded == true && loadError == null && (tab == 0 || tab == 2)
    SideEffect {
        (context as? android.app.Activity)?.let { activity ->
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
                isAppearanceLightStatusBars = !darkSurface
                isAppearanceLightNavigationBars = !darkSurface || editorOpen || applyOpen
            }
        }
    }
    LaunchedEffect(requestAction, data?.onboarded) {
        if (data?.onboarded == true) {
            if (requestAction == "app.still.focus.ADD_TASK") { tab = 0; selectedTaskList = TaskList.DAY; editingId = null; editorOpen = true }
            if (requestAction == "app.still.focus.STUDIO") { tab = 1 }
            if (requestAction == "app.still.focus.CHECK_IN") { tab = 2 }
            if (requestAction.isNotEmpty()) onActionConsumed()
        }
    }
    LaunchedEffect(repo) { repo.feedback.receiveAsFlow().collectLatest { event ->
        if (event.share != null) {
            try {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"; putExtra(Intent.EXTRA_STREAM, event.share)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = android.content.ClipData.newRawUri("Still wallpaper", event.share)
                }, "Share your wallpaper"))
            } catch (_: android.content.ActivityNotFoundException) { snackbar.showSnackbar("No app is available to share this image.") }
        } else {
            val result = snackbar.showSnackbar(event.message, if (event.removed != null) "Undo" else null,
                withDismissAction = true, duration = if (event.removed != null) SnackbarDuration.Long else SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed && event.removed != null) repo.undo(event.removed, event.index)
        }
    } }
    MaterialTheme(colorScheme = StillColorScheme, typography = StillTypography) {
        Surface(color = if (darkSurface) FocusBlack else Paper, modifier = Modifier.fillMaxSize()) {
            if (loadError != null) {
                Column(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp), verticalArrangement = Arrangement.Center) {
                    Text("A little care for your list.", fontFamily = Editorial, fontSize = 34.sp)
                    Spacer(Modifier.height(16.dp)); Text(loadError.orEmpty(), color = Muted)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text("Restore a backup") }
                    TextButton(onClick = { freshOpen = true }) { Text("Start a fresh list") }
                }
            } else if (data == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Accent) }
            else if (data?.onboarded == false) Welcome(data!!, repo::start)
            else {
                val value = data!!
                BackHandler(tab != 0 && !editorOpen && !applyOpen) { tab = 0 }
                Scaffold(containerColor = if (darkSurface) FocusBlack else Paper, snackbarHost = {
                    SnackbarHost(snackbar) { message ->
                        Snackbar(message, containerColor = if (darkSurface) Paper else Ink,
                            contentColor = if (darkSurface) Ink else Paper,
                            actionColor = if (darkSurface) Ink else Paper,
                            dismissActionContentColor = if (darkSurface) Ink else Paper)
                    }
                },
                    bottomBar = { BottomTabs(tab, darkSurface) { tab = it } },
                    floatingActionButton = {
                        if (tab == 0) FloatingActionButton(onClick = { editingId = null; editorOpen = true },
                            containerColor = FocusAccent, contentColor = FocusBlack, shape = CircleShape,
                            modifier = Modifier.testTag("add-task").semantics { contentDescription = "Add a task" }) { Mark("plus", color = FocusBlack) }
                    }) { insets ->
                    Column(Modifier.fillMaxSize().padding(insets)) {
                        Header(busy, darkSurface)
                        AnimatedContent(targetState = tab, transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(100)) }, label = "screen") { screen ->
                            when (screen) {
                                0 -> AttentionToday(value, selectedList = selectedTaskList, onSelectList = { selectedTaskList = it }, onEdit = { editingId = it.id; editorOpen = true },
                                    onQuickAdd = { title, due, finished ->
                                        repo.saveTask(Task(title = title, due = due, list = selectedTaskList),
                                            onFailed = { finished(false) }, onSaved = { finished(true) })
                                    },
                                    onMovePlan = { task ->
                                        val destination = if (task.list == TaskList.DAY) TaskList.WEEK else TaskList.DAY
                                        repo.change { moveTaskToPlan(it, task.id, destination) }
                                    },
                                    onCheck = { t -> repo.change { s -> s.copy(tasks = s.tasks.map { if (it.id == t.id) it.copy(done = !it.done) else it }) } },
                                    onStudio = { tab = 1 }, onApply = openWallpaper, onCheckIn = { tab = 2 }, busy = busy)
                                1 -> Studio(value, onDesign = { transform -> repo.change { it.copy(design = transform(it.design)) } }, onApply = openWallpaper,
                                    onPhoto = { photo.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    onExport = { export.launch("Still-wallpaper-${LocalDate.now()}.png") }, onShare = repo::shareImage, busy = busy)
                                2 -> UnlockFocusScreen(value, onComplete = { id -> repo.change { s -> s.copy(tasks = s.tasks.map { if (it.id == id) it.copy(done = true) else it }) } },
                                    onBoldWallpaper = { repo.change { it.copy(design = it.design.copy(wallpaperStyle = WallpaperStyle.FOCUS)) }; tab = 1 })
                                else -> Settings(value, busy, onSync = { enabled -> repo.change { it.copy(autoSync = enabled) } }, onCheckIn = { tab = 2 },
                                    onBackup = { backup.launch("Still-backup-${LocalDate.now()}.json") }, onRestore = { restoreOpen = true }, onPrivacy = { privacyOpen = true })
                            }
                        }
                    }
                }
                if (editorOpen) TaskEditor(value.tasks.find { it.id == editingId }, value.tasks, defaultList = selectedTaskList, onDismiss = { editorOpen = false }, onSave = {
                    val savedList = it.list
                    repo.saveTask(it) { selectedTaskList = savedList; editorOpen = false }
                }, onDelete = { repo.deleteTask(it); editorOpen = false }, onMove = { t, direction -> repo.move(t, direction) })
                if (applyOpen) ApplySheet(value, busy, onDismiss = { applyOpen = false }, onApply = {
                    repo.apply(it); applyOpen = false
                }, onSync = { enabled -> repo.change { it.copy(autoSync = enabled) } })
            }
            if (privacyOpen) AlertDialog(onDismissRequest = { privacyOpen = false }, title = { Text("Your space stays yours.", fontFamily = Editorial) },
                text = { Text("Still works entirely on this device. No account, ads, analytics, or internet permission. Tasks, notes, and a photo you choose are saved privately in the app.\n\nWallpaper images are visible to anyone who can see your screen. Task notes never appear on the wallpaper. Exported images and backups are saved where you choose; shared images go to the app you select.\n\nAndroid backup is disabled. Uninstalling removes your list. Save a backup first. Backups include tasks and design settings, but no custom photo. Restore replaces the current list.\n\nUnlock check-ins are optional. After you grant Display over other apps and enable them, Still listens for unlocks and shows your top tasks. A notification and the Check-in screen offer Stop and Snooze. Notes and task titles are never placed in that notification. Device-local check-in permissions and settings are not included in portable backups.\n\nWallpaper sync runs after edits and when Still opens. The date refreshes when you open Still; no background daily timer runs.", modifier = Modifier.verticalScroll(rememberScrollState())) },
                confirmButton = { TextButton(onClick = { privacyOpen = false }) { Text("Got it") } })
            if (restoreOpen) AlertDialog(onDismissRequest = { restoreOpen = false }, title = { Text("Replace your list?", fontFamily = Editorial) },
                text = { Text("Restore replaces your tasks and design settings with the backup. Save a backup of your current list first if you want to keep it. Your wallpaper will stay as it is until you set it again.") },
                confirmButton = { TextButton(onClick = { restoreOpen = false; restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text("Choose backup") } },
                dismissButton = { TextButton(onClick = { restoreOpen = false }) { Text("Cancel") } })
            if (freshOpen) AlertDialog(onDismissRequest = { freshOpen = false }, title = { Text("Start fresh?") },
                text = { Text("Still will keep a private recovery copy of the unreadable file and create an empty list.") },
                confirmButton = { TextButton(onClick = { repo.freshStart(); freshOpen = false }) { Text("Start fresh") } },
                dismissButton = { TextButton(onClick = { freshOpen = false }) { Text("Cancel") } })
        }
    }
}

@Composable private fun Header(busy: Boolean, dark: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("still", fontFamily = if (dark) BodyFont else Editorial, fontWeight = if (dark) FontWeight.ExtraBold else FontWeight.Normal,
                fontSize = 30.sp, letterSpacing = (-1.4).sp, color = if (dark) FocusWhite else Ink)
            Spacer(Modifier.width(7.dp)); Box(Modifier.size(6.dp).background(if (dark) FocusAccent else Accent, CircleShape))
        }
        Spacer(Modifier.weight(1f))
        if (busy) CircularProgressIndicator(Modifier.size(18.dp).semantics { contentDescription = "Working" }, strokeWidth = 2.dp, color = if (dark) FocusAccent else Accent)
        else Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())), fontSize = 12.sp, color = if (dark) Color(0xFFB8B8B8) else Muted)
    }
}

@Composable private fun BottomTabs(selected: Int, dark: Boolean, onSelect: (Int) -> Unit) {
    Column(Modifier.background(if (dark) FocusBlack else Paper)) {
        HorizontalDivider(color = if (dark) Color(0xFF333333) else Line)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceAround) {
            listOf("Your day" to "list", "Studio" to "frame", "Check-in" to "lock", "Settings" to "tune").forEachIndexed { index, (label, icon) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).selectableTab(index == selected) { onSelect(index) }
                    .padding(vertical = 9.dp).testTag("tab-$index"), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(52.dp).height(30.dp).background(
                        if (selected == index) { if (dark) Color(0xFF262626) else Panel } else Color.Transparent,
                        CircleShape), contentAlignment = Alignment.Center) {
                        Mark(icon, color = if (dark) { if (selected == index) FocusAccent else Color(0xFFB8B8B8) } else if (selected == index) Accent else Muted, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(5.dp)); Text(label, fontSize = 11.sp, color = if (dark) { if (selected == index) FocusWhite else Color(0xFFB8B8B8) } else if (selected == index) Ink else Muted,
                        fontWeight = if (selected == index) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

private fun Modifier.selectableTab(selected: Boolean, onClick: () -> Unit): Modifier =
    this.selectable(selected = selected, role = Role.Tab, onClick = onClick)

@Composable private fun Welcome(value: AppData, onStart: (Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val compact = maxHeight < 850.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("still", fontFamily = Editorial, fontSize = 38.sp, color = Ink)
                Spacer(Modifier.width(6.dp)); Box(Modifier.size(6.dp).background(Accent, CircleShape))
            }
            Spacer(Modifier.height(if (compact) 18.dp else 32.dp))
            PhonePreview(value.copy(tasks = sampleTasks()), Modifier.width(if (compact) 142.dp else 180.dp), clock = true)
            Spacer(Modifier.height(24.dp))
            Text("A little less.\nA little clearer.", fontFamily = Editorial, fontSize = 36.sp, lineHeight = 39.sp, color = Ink,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text("Your priorities in black and white.\nRight where you will see them.", fontSize = 14.sp, lineHeight = 21.sp,
                color = Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(26.dp))
            Button(onClick = { onStart(false) }, Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("start-fresh"), shape = RoundedCornerShape(18.dp)) {
                Text("Make it mine"); Spacer(Modifier.width(14.dp)); Mark("arrow", color = Paper, modifier = Modifier.size(18.dp))
            }
            TextButton(onClick = { onStart(true) }, modifier = Modifier.testTag("start-sample")) { Text("Explore with a sample list", color = Accent) }
            Text("NO ACCOUNTS. JUST YOUR OWN LITTLE SPACE.", fontSize = 9.sp, letterSpacing = 1.sp, color = Muted)
        }
    }
}

@Composable private fun Today(value: AppData, onEdit: (Task) -> Unit, onCheck: (Task) -> Unit, onStudio: () -> Unit, onApply: () -> Unit, busy: Boolean) {
    var filter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    val tasks = visibleTasks(value.tasks, filter)
    val completed = value.tasks.count { it.done }
    val haptic = LocalHapticFeedback.current
    LazyColumn(Modifier.fillMaxSize().testTag("task-list"), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Eyebrow("A PLACE FOR WHAT MATTERS")
            Spacer(Modifier.height(10.dp))
            Text("Your day, with intention.", fontFamily = Editorial, fontSize = 32.sp, lineHeight = 37.sp, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text(if (value.tasks.isEmpty()) "Start small. Leave a little breathing room." else "${value.tasks.count { !it.done }} to do · $completed little victories", fontSize = 13.sp, color = Muted)
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF2F2F2)).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(if (value.lastApplied > 0 && value.autoSync) Color(0xFF000000) else Accent, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(if (value.lastApplied == 0L) "Ready for your screen" else if (value.autoSync) "Auto-sync is on" else "Manual updates", fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f))
                TextButton(onClick = onApply, enabled = !busy, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("Set wallpaper", fontSize = 11.sp, color = Accent) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("The little things", fontFamily = Editorial, fontSize = 23.sp, color = Ink)
                Text("${value.tasks.size.toString().padStart(2,'0')}", fontSize = 12.sp, color = Muted)
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TaskFilter.entries) { f -> FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label, fontSize = 12.sp) },
                    shape = RoundedCornerShape(14.dp), colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Ink, selectedLabelColor = Paper),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = filter == f, borderColor = Line)) }
            }
        }
        if (tasks.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(52.dp).background(Panel, CircleShape), contentAlignment = Alignment.Center) { Mark("leaf", color = Color(0xFF555555)) }
                Spacer(Modifier.height(14.dp))
                Text(when (filter) { TaskFilter.ALL -> "A fresh little beginning."; TaskFilter.TODAY -> "A little breathing room."; TaskFilter.FOCUS -> "What deserves your focus?" }, fontFamily = Editorial, fontSize = 22.sp)
                Spacer(Modifier.height(7.dp))
                Text(when (filter) { TaskFilter.ALL -> "Add your first task below."; TaskFilter.TODAY -> "Tasks due today or earlier appear here."; TaskFilter.FOCUS -> "Mark a task with a star to keep it close." }, fontSize = 12.sp, color = Muted)
            }
        }
        items(tasks, key = { it.id }) { task ->
            TaskRow(task, modifier = Modifier.animateItem(), onCheck = {
                haptic.performHapticFeedback(if (task.done) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn); onCheck(task)
            }, onEdit = { onEdit(task) })
        }
        if (value.tasks.isNotEmpty() && completed == value.tasks.size) item {
            Text("You did enough. Enjoy the space.", fontFamily = Editorial, fontSize = 18.sp, color = Accent, modifier = Modifier.padding(top = 8.dp))
        }
        item {
            Row(Modifier.fillMaxWidth().clip(CardShape).background(Panel).clickable(onClick = onStudio).padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Eyebrow("YOUR WALLPAPER", color = Color(0xFF555555))
                    Spacer(Modifier.height(12.dp))
                    Text("A calmer\nkind of canvas.", fontFamily = Editorial, fontSize = 25.sp, lineHeight = 29.sp, color = Ink)
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Make it yours", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Spacer(Modifier.width(6.dp)); Mark("arrow", Modifier.size(16.dp))
                    }
                }
                PhonePreview(value, Modifier.width(74.dp), clock = true)
            }
        }
    }
}

@Composable private fun TaskRow(task: Task, modifier: Modifier = Modifier, onCheck: () -> Unit, onEdit: () -> Unit) {
    val fill by animateColorAsState(if (task.done) Ink else Color.Transparent, animationSpec = tween(180), label = "task-check")
    Column(modifier.fillMaxWidth().animateContentSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).toggleableTask(task.done, task.title, onCheck), contentAlignment = Alignment.Center) {
                Box(Modifier.size(22.dp).border(1.dp, if (task.done) Ink else Color(0xFFB8B8B8), CircleShape)
                    .background(fill, CircleShape), contentAlignment = Alignment.Center) {
                    if (task.done) Mark("check", Modifier.size(13.dp), Paper)
                }
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Edit task", onClick = onEdit).padding(vertical = 10.dp, horizontal = 4.dp)) {
                Text(task.title, color = if (task.done) Muted else Ink, fontSize = 15.sp, lineHeight = 21.sp,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (task.due.isNotEmpty() || task.note.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(if (task.due.isNotEmpty()) dateLabel(task.due) else "Has a note", fontSize = 11.sp,
                        color = if (!task.done && task.due.isNotEmpty() && task.due < LocalDate.now().toString()) Accent else Muted)
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.semantics { contentDescription = "Edit ${task.title}" }) {
                Mark(if (task.focus) "star" else "dots", color = if (task.focus) Accent else Muted, modifier = Modifier.size(19.dp))
            }
        }
        HorizontalDivider(color = Line, modifier = Modifier.padding(start = 52.dp))
    }
}

private fun Modifier.toggleableTask(done: Boolean, title: String, onClick: () -> Unit): Modifier = this
    .semantics { stateDescription = if (done) "Completed" else "Not completed"; contentDescription = if (done) "Reopen $title" else "Complete $title" }
    .toggleable(value = done, role = Role.Checkbox, onValueChange = { onClick() })

private fun dateLabel(due: String): String = runCatching {
    val date = LocalDate.parse(due); val today = LocalDate.now()
    when (date) { today -> "Today"; today.plusDays(1) -> "Tomorrow"; else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())) }
}.getOrDefault(due)

@Composable private fun Eyebrow(text: String, color: Color = Accent) = Text(text, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold, color = color)

@Composable private fun PhonePreview(value: AppData, modifier: Modifier = Modifier, clock: Boolean = false, ratio: Float = 9f/19.5f, livePage: TaskList? = null) {
    val context = LocalContext.current
    val focusStyle = value.design.wallpaperStyle == WallpaperStyle.FOCUS
    val guideColor = if (focusStyle) FocusWhite else Color(value.design.palette.ink)
    val snapshot = value
    val preview by produceState<Bitmap?>(null, snapshot.tasks, snapshot.design, ratio, livePage, LocalDate.now()) {
        this.value = withContext(Dispatchers.Default) {
            if (livePage == null) WallpaperPainter.render(snapshot, 360, (360/ratio).toInt(), context.filesDir)
            else WallpaperPainter.renderPage(snapshot, 360, (360/ratio).toInt(), context.filesDir, livePage)
        }
    }
    Box(modifier.aspectRatio(ratio).clip(RoundedCornerShape(22.dp)).background(if (focusStyle) FocusBlack else Color(value.design.palette.background))
        .border(3.dp, Color(0xFFFFFFFF), RoundedCornerShape(22.dp)).semantics { contentDescription = "Wallpaper preview" }) {
        preview?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
        Box(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).width(24.dp).height(5.dp).background(Color(0xFF333333), CircleShape))
        if (clock) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 24.dp)) {
                Text("9:41", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, color = guideColor.copy(alpha = .7f),
                    fontSize = (maxWidth.value*.24f).sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).width(30.dp).height(3.dp).background(guideColor.copy(alpha=.4f), CircleShape))
    }
}

@Composable internal fun TaskListChoices(selected: TaskList, onSelect: (TaskList) -> Unit, dark: Boolean = false, tagPrefix: String) {
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TaskList.entries.forEach { list ->
            FilterChip(selected = selected == list, onClick = { onSelect(list) }, label = { Text(list.label) },
                modifier = Modifier.testTag("$tagPrefix-${list.name.lowercase()}"),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = if (dark) FocusBlack else Paper,
                    labelColor = if (dark) Color(0xFFB8B8B8) else Muted,
                    selectedContainerColor = if (dark) FocusWhite else Ink,
                    selectedLabelColor = if (dark) FocusBlack else Paper),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected == list,
                    borderColor = if (dark) Color(0xFF555555) else Line))
        }
    }
}

@Composable private fun Studio(value: AppData, onDesign: ((Design) -> Design) -> Unit, onApply: () -> Unit, onPhoto: () -> Unit,
    onExport: () -> Unit, onShare: () -> Unit, busy: Boolean) {
    val d = value.design
    var headingOpen by rememberSaveable { mutableStateOf(false) }
    var heading by rememberSaveable(d.heading) { mutableStateOf(d.heading) }
    var localPlacement by remember(d.placement) { mutableFloatStateOf(d.placement) }
    var localScale by remember(d.textScale) { mutableFloatStateOf(d.textScale) }
    val pages = rememberPagerState(pageCount = { 2 })
    LazyColumn(Modifier.fillMaxSize().testTag("studio-list"), contentPadding = PaddingValues(24.dp, 10.dp, 24.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        item {
            Eyebrow("PUT YOUR PRIORITIES IN SIGHT")
            Spacer(Modifier.height(9.dp)); Text("Make it hard to miss.", fontFamily = BodyFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = Ink)
            Spacer(Modifier.height(7.dp)); Text("Two lists. Only black and white.", fontSize = 13.sp, color = Muted)
        }
        item {
            Text("ON YOUR WALLPAPER", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WallpaperLayout.entries.forEach { layout ->
                    FilterChip(selected = d.wallpaperLayout == layout, onClick = { onDesign { it.copy(wallpaperLayout = layout) } },
                        label = { Text(layout.label) }, modifier = Modifier.testTag("layout-${layout.name.lowercase()}"))
                }
            }
            if (d.wallpaperLayout == WallpaperLayout.SINGLE) {
                TaskListChoices(d.wallpaperList, { selected -> onDesign { it.copy(wallpaperList = selected) } }, tagPrefix = "wallpaper-list")
            }
            Text(when (d.wallpaperLayout) {
                WallpaperLayout.SINGLE -> "One list, with room to focus."
                WallpaperLayout.DAY_WEEK -> "Today at the top. This week at the bottom. Works on Home or Lock."
                WallpaperLayout.SWIPE -> "Today and This week on adjacent Home screens. Requires launcher wallpaper scrolling. If pages don't change, choose Today + week. Android will ask you to confirm."
            }, fontSize = 12.sp, lineHeight = 18.sp, color = Muted)
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(d.wallpaperStyle == WallpaperStyle.FOCUS, onClick = { onDesign { it.copy(wallpaperStyle = WallpaperStyle.FOCUS) } },
                    label = { Text("Bold Focus", fontWeight = FontWeight.Bold) }, modifier = Modifier.testTag("style-focus"),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FocusBlack, selectedLabelColor = FocusAccent))
                FilterChip(d.wallpaperStyle == WallpaperStyle.EDITORIAL, onClick = { onDesign { it.copy(wallpaperStyle = WallpaperStyle.EDITORIAL) } },
                    label = { Text("Editorial") }, modifier = Modifier.testTag("style-editorial"))
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(CardShape).background(Color(0xFFF2F2F2)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (d.wallpaperLayout == WallpaperLayout.SWIPE) {
                    HorizontalPager(state = pages, modifier = Modifier.fillMaxWidth().testTag("wallpaper-pages")) { page ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            PhonePreview(value.copy(design = d.copy(wallpaperLayout = WallpaperLayout.SINGLE,
                                wallpaperList = TaskList.entries[page], placement = localPlacement, textScale = localScale)),
                                Modifier.width(204.dp), clock = true, livePage = TaskList.entries[page])
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("${TaskList.entries[pages.currentPage].label} · Swipe the preview", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                } else PhonePreview(value.copy(design = d.copy(placement = localPlacement, textScale = localScale)), Modifier.width(204.dp), clock = true)
                Spacer(Modifier.height(12.dp))
                Text("Clock shown as a guide · never part of the image", fontSize = 10.sp, color = Muted)
            }
        }
        item {
            Button(onClick = onApply, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("set-wallpaper"), shape = RoundedCornerShape(18.dp)) {
                Mark("frame", Modifier.size(18.dp), Paper); Spacer(Modifier.width(10.dp)); Text(if (d.wallpaperLayout == WallpaperLayout.SWIPE) "Set swipe wallpaper" else "Set wallpaper")
            }
        }
        if (d.wallpaperStyle == WallpaperStyle.EDITORIAL) item {
            SectionTitle("01", "Black or white")
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Palette.OAT, Palette.INK).forEach { palette ->
                    val selectedPalette = if (d.palette == Palette.INK || d.palette == Palette.DUSK) Palette.INK else Palette.OAT
                    val isSelected = selectedPalette == palette
                    val label = if (palette == Palette.INK) "Black" else "White"
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).selectable(selected = isSelected, role = Role.RadioButton) {
                        onDesign { it.copy(palette = palette) }
                    }.padding(vertical = 5.dp).semantics { contentDescription = "$label theme" }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(40.dp).border(if (isSelected) 2.dp else 1.dp, if (isSelected) Accent else Line, CircleShape).padding(4.dp).background(Color(palette.background), CircleShape), contentAlignment = Alignment.Center) {
                            if (isSelected) Mark("check", Modifier.size(16.dp), Color(palette.ink))
                        }
                        Spacer(Modifier.height(6.dp)); Text(label, fontSize = 10.sp, color = if (isSelected) Accent else Muted,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
        if (d.wallpaperStyle == WallpaperStyle.EDITORIAL) item {
            SectionTitle("02", "A little atmosphere")
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Artwork.entries.forEach { art ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).border(1.dp, if (art == d.artwork && d.photo.isEmpty()) Accent else Line, RoundedCornerShape(16.dp))
                        .clickable { onDesign { it.copy(artwork = art, photo = "") } }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        ArtSwatch(art, Color(d.palette.shape), Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(9.dp)).background(Color(d.palette.background)))
                        Text(art.label, Modifier.padding(top = 8.dp, bottom = 2.dp), fontSize = 11.sp, color = Ink)
                    }
                }
            }
            TextButton(onClick = onPhoto, enabled = !busy) { Mark("plus", Modifier.size(16.dp), Accent); Spacer(Modifier.width(6.dp)); Text(if (d.photo.isBlank()) "Use your own photo" else "Change your photo", color = Accent, fontSize = 12.sp) }
            Text("Photos are rendered in black and white.", fontSize = 11.sp, color = Muted)
            if (d.photo.isNotEmpty()) TextButton(onClick = { onDesign { it.copy(photo = "") } }) { Text("Remove photo", color = Accent) }
        }
        item {
            SectionTitle(if (d.wallpaperStyle == WallpaperStyle.FOCUS) "01" else "03", if (d.wallpaperStyle == WallpaperStyle.FOCUS) "Position & size" else "Make room for your words")
            Spacer(Modifier.height(12.dp))
            if (d.wallpaperStyle == WallpaperStyle.EDITORIAL) {
            if (d.wallpaperLayout != WallpaperLayout.DAY_WEEK) {
            Surface(onClick = { heading = d.heading; headingOpen = true }, shape = RoundedCornerShape(16.dp), color = Color(0xFFF2F2F2)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("WALLPAPER HEADING", fontSize = 9.sp, letterSpacing = 1.sp, color = Muted)
                        Spacer(Modifier.height(7.dp)); Text(d.heading, fontFamily = if (d.serif) Editorial else FontFamily.SansSerif, fontSize = 21.sp) }
                    Mark("edit", Modifier.size(18.dp), Accent)
                }
            }
            Spacer(Modifier.height(12.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(d.serif, onClick = { onDesign { it.copy(serif = true) } }, label = { Text("Editorial serif", fontFamily = Editorial) })
                FilterChip(!d.serif, onClick = { onDesign { it.copy(serif = false) } }, label = { Text("Modern sans") })
            }
            Spacer(Modifier.height(12.dp))
            }
            if (d.wallpaperLayout != WallpaperLayout.DAY_WEEK) {
                SliderLabel("List position", "Higher", "Lower")
                Slider(value = localPlacement, onValueChange = { localPlacement = it }, valueRange = .22f.. .60f,
                    onValueChangeFinished = { onDesign { it.copy(placement = localPlacement) } }, modifier = Modifier.semantics { contentDescription = "List position" })
            }
            SliderLabel("Text size", "Smaller", "Larger")
            Slider(value = localScale, onValueChange = { localScale = it }, valueRange = .8f..1.3f,
                onValueChangeFinished = { onDesign { it.copy(textScale = localScale) } }, modifier = Modifier.semantics { contentDescription = "Wallpaper text size" })
        }
        item {
            SectionTitle(if (d.wallpaperStyle == WallpaperStyle.FOCUS) "02" else "04", "The finishing touches")
            Spacer(Modifier.height(10.dp))
            ToggleRow("Show the date", "Refreshes when you open Still", d.showDate) { enabled -> onDesign { it.copy(showDate = enabled) } }
            ToggleRow("A little progress", "A quiet count at the bottom", d.showProgress) { enabled -> onDesign { it.copy(showProgress = enabled) } }
            if (d.wallpaperStyle == WallpaperStyle.EDITORIAL) ToggleRow("Keep completed tasks", "Let your little victories stay visible", d.showCompleted) { enabled -> onDesign { it.copy(showCompleted = enabled) } }
            ToggleRow("Focus tasks only", "Only starred tasks on your wallpaper", d.focusOnly) { enabled -> onDesign { it.copy(focusOnly = enabled) } }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = 50.dp), border = BorderStroke(1.dp, Line)) { Mark("download", Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Save PNG") }
                OutlinedButton(onClick = onShare, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = 50.dp), border = BorderStroke(1.dp, Line)) { Mark("share", Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Share") }
            }
            Spacer(Modifier.height(14.dp)); Text(if (d.wallpaperLayout == WallpaperLayout.SWIPE)
                "Live wallpaper follows saved changes while visible. PNG exports show Today above This week. Lock screens do not swipe between pages."
                else if (d.wallpaperLayout == WallpaperLayout.DAY_WEEK)
                "Each list has its own space and progress. Extra tasks stay in Still; overflow is shown when the wallpaper is full."
                else if (d.wallpaperStyle == WallpaperStyle.FOCUS)
                "Focus highlights up to 3 pending priorities. Starred tasks come first, then overdue and due-today tasks. Extra tasks stay in Still. Adjust the position for your clock and icons."
                else "A wallpaper can show up to 8 tasks, depending on your layout. Extra tasks stay in your list. Your launcher may crop the image; adjust the list position to make room for icons.", fontSize = 11.sp, lineHeight = 17.sp, color = Muted)
        }
    }
    if (headingOpen) AlertDialog(onDismissRequest = { headingOpen = false }, title = { Text("Your own words.", fontFamily = Editorial) },
        text = { OutlinedTextField(heading, onValueChange = { if (it.length <= 60) heading = it.replace('\n',' ') }, label = { Text("Wallpaper heading") }, supportingText = { Text("${heading.length}/60") }, maxLines = 2) },
        confirmButton = { TextButton(onClick = { onDesign { it.copy(heading = heading.trim()) }; headingOpen = false }, enabled = heading.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = { headingOpen = false }) { Text("Cancel") } })
}

@Composable private fun SectionTitle(number: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(number, fontSize = 10.sp, color = Accent, modifier = Modifier.padding(end = 12.dp))
        Text(text, fontFamily = Editorial, fontSize = 23.sp, color = Ink)
    }
}
@Composable private fun SliderLabel(title: String, start: String, end: String) {
    Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(5.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(start, fontSize = 10.sp, color = Muted); Text(end, fontSize = 10.sp, color = Muted)
    }
}
@Composable private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheck: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(12.dp))
        .toggleable(value = checked, role = Role.Switch, onValueChange = onCheck), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(title, fontSize = 14.sp, color = Ink)
            Spacer(Modifier.height(4.dp)); Text(subtitle, fontSize = 11.sp, lineHeight = 16.sp, color = Muted) }
        Switch(checked, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Ink))
    }
}

@Composable private fun Settings(value: AppData, busy: Boolean, onSync: (Boolean) -> Unit, onCheckIn: () -> Unit, onBackup: () -> Unit, onRestore: () -> Unit, onPrivacy: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp, 10.dp, 24.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            Eyebrow("THE WAY YOU LIKE IT")
            Spacer(Modifier.height(9.dp)); Text("Your own little space.", fontFamily = Editorial, fontSize = 32.sp, lineHeight = 37.sp, color = Ink)
        }
        item {
            Column(Modifier.clip(CardShape).background(Panel).padding(20.dp)) {
                Mark("leaf", color = Color(0xFF555555)); Spacer(Modifier.height(12.dp))
                Text("Less noise. More you.", fontFamily = Editorial, fontSize = 25.sp)
                Spacer(Modifier.height(8.dp)); Text("No accounts, no ads, no busywork. Just a beautiful place for the things you want to do.", fontSize = 13.sp, lineHeight = 20.sp, color = Muted)
            }
        }
        item {
            SectionTitle("01", "Your attention, your controls")
            SettingsAction("lock", "Unlock check-in", "Every unlock, cooldown, snooze, and Stop", true, onCheckIn)
            ToggleRow("Keep wallpaper in sync", "Static images · update after task or design edits", value.autoSync, onSync)
            Text("Swipe wallpaper follows saved list changes live. This switch controls static images.", fontSize = 11.sp, lineHeight = 17.sp, color = Muted)
            Text(if (value.lastApplied == 0L) "Starts after you set your first Still wallpaper." else "Connected to ${value.destination.label.lowercase()}. If you change wallpaper elsewhere, sync pauses automatically.", fontSize = 12.sp, lineHeight = 18.sp, color = Muted)
            Spacer(Modifier.height(10.dp)); Text("The date updates when Still opens. Wallpaper sync needs no timer or notifications. Optional unlock check-ins use an ongoing notification while enabled.", fontSize = 11.sp, lineHeight = 17.sp, color = Muted)
            Spacer(Modifier.height(10.dp)); Text("For a quicker start, long-press the Still app icon to add a task or jump straight to Studio.", fontSize = 11.sp, lineHeight = 17.sp, color = Muted)
        }
        item {
            SectionTitle("02", "Keep what matters")
            Spacer(Modifier.height(12.dp))
            SettingsAction("download", "Save a backup", "Your tasks and design, as a JSON file", !busy, onBackup)
            HorizontalDivider(color = Line)
            SettingsAction("restore", "Restore a backup", "Replace this list with a saved one", !busy, onRestore)
            HorizontalDivider(color = Line)
            SettingsAction("lock", "Privacy & your data", "Made to stay on your device", true, onPrivacy)
        }
        item {
            Text("A NOTE ON WALLPAPERS", fontSize = 9.sp, letterSpacing = 1.5.sp, color = Accent)
            Spacer(Modifier.height(8.dp)); Text("Your wallpaper is visible to anyone who can see your phone. Keep sensitive information in task notes; notes never appear on the image.\n\nTask checkboxes on a wallpaper are part of the image. Open Still to check things off.", fontSize = 12.sp, lineHeight = 19.sp, color = Muted)
        }
        item {
            HorizontalDivider(color = Line); Spacer(Modifier.height(22.dp))
            Text("still", fontFamily = Editorial, fontSize = 28.sp)
            Text("A little less. A little clearer.", fontFamily = Editorial, fontSize = 14.sp, color = Muted)
            Spacer(Modifier.height(12.dp)); Text("Version ${BuildConfig.VERSION_NAME} · Development preview", fontSize = 10.sp, color = Muted)
            Text("Built with Android Jetpack · Apache 2.0", fontSize = 10.sp, color = Muted, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable private fun SettingsAction(icon: String, title: String, subtitle: String, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Mark(icon, Modifier.size(21.dp), Accent); Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) { Text(title, fontSize = 14.sp); Spacer(Modifier.height(4.dp)); Text(subtitle, fontSize = 11.sp, color = Muted) }
        Mark("arrow", Modifier.size(16.dp), Muted)
    }
}

@Composable private fun TaskEditor(task: Task?, allTasks: List<Task>, defaultList: TaskList, onDismiss: () -> Unit, onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit, onMove: (Task, Int) -> Unit) {
    val draftId = rememberSaveable(task?.id) { task?.id ?: java.util.UUID.randomUUID().toString() }
    var title by rememberSaveable(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var note by rememberSaveable(task?.id) { mutableStateOf(task?.note.orEmpty()) }
    var focus by rememberSaveable(task?.id) { mutableStateOf(task?.focus ?: false) }
    var due by rememberSaveable(task?.id) { mutableStateOf(task?.due.orEmpty()) }
    var taskList by rememberSaveable(task?.id) { mutableStateOf(task?.list ?: defaultList) }
    var dateOpen by rememberSaveable { mutableStateOf(false) }
    var deleteOpen by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Paper, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (task == null) "New task" else "Edit task", modifier = Modifier.weight(1f), fontFamily = Editorial, fontSize = 30.sp, color = Ink)
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
            OutlinedTextField(title, onValueChange = { if (it.length <= 160) title = it.replace('\n',' ') },
                modifier = Modifier.fillMaxWidth().testTag("task-title"), label = { Text("What would you like to do?") }, shape = RoundedCornerShape(16.dp),
                supportingText = { Text("${title.length}/160", fontSize = 10.sp) }, maxLines = 3, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
            Text("LIST", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Muted)
            TaskListChoices(taskList, { taskList = it }, tagPrefix = "task-list-choice")
            OutlinedTextField(note, onValueChange = { if (it.length <= 1000) note = it }, modifier = Modifier.fillMaxWidth().testTag("task-note"),
                label = { Text("A note, just for you") }, supportingText = { Text("Notes stay off your wallpaper", fontSize = 10.sp) }, shape = RoundedCornerShape(16.dp), minLines = 2, maxLines = 4)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = focus, onClick = { focus = !focus }, label = { Text("Keep in focus") }, leadingIcon = { Mark("star", Modifier.size(16.dp), if (focus) Accent else Muted) })
                FilterChip(selected = due.isNotBlank(), onClick = { dateOpen = true }, label = { Text(if (due.isBlank()) "Add date" else dateLabel(due)) }, leadingIcon = { Mark("calendar", Modifier.size(16.dp)) })
            }
            if (due.isNotBlank()) TextButton(onClick = { due = "" }) { Text("Remove date", color = Accent) }
            if (task != null) {
                val peers = allTasks.filter { it.list == task.list }
                val index = peers.indexOfFirst { it.id == task.id }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("List order", color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onMove(task, -1) }, enabled = index > 0, modifier = Modifier.semantics { contentDescription = "Move task up" }) { Mark("up", color = if (index > 0) Ink else Line) }
                    IconButton(onClick = { onMove(task, 1) }, enabled = index >= 0 && index < peers.lastIndex, modifier = Modifier.semantics { contentDescription = "Move task down" }) { Mark("down", color = if (index >= 0 && index < peers.lastIndex) Ink else Line) }
                    IconButton(onClick = { deleteOpen = true }, modifier = Modifier.semantics { contentDescription = "Delete task" }) { Mark("trash", color = Accent) }
                }
            }
            Button(onClick = { onSave((task ?: Task(id = draftId, title = title)).copy(title = title.trim(), note = note.trim(), focus = focus, due = due, list = taskList)) }, enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("save-task"), shape = RoundedCornerShape(18.dp)) { Text(if (task != null) "Save changes" else if (taskList == TaskList.DAY) "Add to my day" else "Add to this week") }
        }
    }
    if (deleteOpen && task != null) AlertDialog(onDismissRequest = { deleteOpen = false }, title = { Text("Let this one go?", fontFamily = Editorial) },
        text = { Text("Remove “${task.title}” from your list? You can undo this right afterward.") },
        confirmButton = { TextButton(onClick = { onDelete(task) }) { Text("Remove task", color = Accent) } },
        dismissButton = { TextButton(onClick = { deleteOpen = false }) { Text("Keep it") } })
    if (dateOpen) {
        val state = rememberDatePickerState(initialSelectedDateMillis = due.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() })
        DatePickerDialog(onDismissRequest = { dateOpen = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { due = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }; dateOpen = false }, enabled = state.selectedDateMillis != null) { Text("Set date") } },
            dismissButton = { TextButton(onClick = { dateOpen = false }) { Text("Cancel") } }) { DatePicker(state) }
    }
}

@Composable private fun ApplySheet(value: AppData, busy: Boolean, onDismiss: () -> Unit, onApply: (Destination) -> Unit, onSync: (Boolean) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(value.destination) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Paper, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Set your wallpaper", modifier = Modifier.weight(1f), fontFamily = Editorial, fontSize = 29.sp, color = Ink)
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
            Spacer(Modifier.height(10.dp)); Text("Choose where your priorities will live.", fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(18.dp))
            Column(Modifier.selectableGroup()) {
                Destination.entries.forEach { destination ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                        .selectable(selected = selected == destination, role = Role.RadioButton, onClick = { selected = destination })
                        .padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == destination, onClick = null, modifier = Modifier.padding(12.dp)); Text(destination.label, fontSize = 15.sp)
                    }
                }
            }
            ToggleRow("Keep it in sync", "Update automatically after edits", value.autoSync, onSync)
            Text("This replaces the wallpaper on your selected screen. Tasks will be visible to anyone looking at your phone.", fontSize = 11.sp, lineHeight = 17.sp, color = Muted)
            Spacer(Modifier.height(20.dp))
            Button(onClick = { onApply(selected) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("confirm-wallpaper"), shape = RoundedCornerShape(18.dp)) { Text("Set on ${selected.label.lowercase()}") }
        }
    }
}

@Composable private fun ArtSwatch(art: Artwork, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        when (art) {
            Artwork.HORIZON -> { drawCircle(color, size.width*.7f, Offset(size.width*.9f, size.height*1.3f)); drawCircle(color.copy(alpha=.6f), size.width*.6f, Offset(0f,size.height*1.5f)) }
            Artwork.ORBIT -> for (i in 0..2) drawCircle(color, size.width*(.25f+i*.1f), Offset(size.width*.8f, size.height*.9f), style = Stroke(1.dp.toPx()))
            Artwork.PAPER -> for (i in 1..4) drawLine(color, Offset(size.width*.1f,size.height*i/5),Offset(size.width*.9f,size.height*i/5), 1.dp.toPx())
        }
    }
}

@Composable internal fun Mark(kind: String, modifier: Modifier = Modifier.size(24.dp), color: Color = Ink) {
    Canvas(modifier) {
        val s = size.minDimension/24f
        fun line(x: Float,y: Float,a: Float,b: Float) = drawLine(color, Offset(x*s,y*s), Offset(a*s,b*s), 1.6f*s, StrokeCap.Round)
        fun circle(x: Float, y: Float, radius: Float, fill: Boolean = false) = drawCircle(color,radius*s,Offset(x*s,y*s),style = if (fill) androidx.compose.ui.graphics.drawscope.Fill else Stroke(1.5f*s))
        when (kind) {
            "plus" -> { line(12f,5f,12f,19f); line(5f,12f,19f,12f) }
            "check" -> { line(5f,12f,10f,17f); line(10f,17f,20f,6f) }
            "arrow" -> { line(5f,17f,19f,5f); line(10f,5f,19f,5f); line(19f,5f,19f,14f) }
            "list" -> for (i in 0..2) { circle(4f,6f+i*6,1f); line(9f,6f+i*6,20f,6f+i*6) }
            "frame" -> { drawRoundRect(color, Offset(4*s,3*s), androidx.compose.ui.geometry.Size(16*s,18*s), androidx.compose.ui.geometry.CornerRadius(3*s), style=Stroke(1.6f*s)); line(8f,16f,11f,12f); line(11f,12f,14f,15f); line(14f,15f,17f,10f); circle(9f,8f,1f,true) }
            "tune" -> { line(3f,7f,21f,7f); line(3f,17f,21f,17f); circle(8f,7f,2.5f,true); circle(16f,17f,2.5f,true) }
            "dots" -> { circle(5f,12f,1.3f,true); circle(12f,12f,1.3f,true); circle(19f,12f,1.3f,true) }
            "star" -> { val path = androidx.compose.ui.graphics.Path(); for (i in 0..9) { val angle = Math.PI*i/5-Math.PI/2; val radius = if (i%2==0) 9 else 4; val x = (12+Math.cos(angle)*radius).toFloat()*s; val y = (12+Math.sin(angle)*radius).toFloat()*s; if (i==0) path.moveTo(x,y) else path.lineTo(x,y) }; path.close(); drawPath(path,color,style=Stroke(1.5f*s, join=androidx.compose.ui.graphics.StrokeJoin.Round)) }
            "leaf" -> { drawOval(color, Offset(5*s,3*s), androidx.compose.ui.geometry.Size(14*s,17*s), style=Stroke(1.5f*s)); line(7f,20f,16f,7f); line(11f,14f,10f,9f) }
            "edit" -> { line(5f,19f,8f,13f); line(8f,13f,17f,4f); line(17f,4f,21f,8f); line(21f,8f,12f,17f); line(12f,17f,5f,19f); line(15f,6f,19f,10f) }
            "calendar" -> { drawRoundRect(color,Offset(4*s,5*s), androidx.compose.ui.geometry.Size(16*s,16*s), androidx.compose.ui.geometry.CornerRadius(2*s),style=Stroke(1.5f*s)); line(4f,10f,20f,10f); line(8f,3f,8f,7f); line(16f,3f,16f,7f) }
            "up" -> { line(12f,19f,12f,5f); line(6f,11f,12f,5f); line(12f,5f,18f,11f) }
            "down" -> { line(12f,5f,12f,19f); line(6f,13f,12f,19f); line(12f,19f,18f,13f) }
            "trash" -> { line(4f,6f,20f,6f); line(9f,3f,15f,3f); line(6f,6f,7f,21f); line(7f,21f,17f,21f); line(17f,21f,18f,6f); line(10f,10f,10f,17f); line(14f,10f,14f,17f) }
            "download" -> { line(12f,3f,12f,15f); line(7f,10f,12f,15f); line(12f,15f,17f,10f); line(4f,16f,4f,21f); line(4f,21f,20f,21f); line(20f,21f,20f,16f) }
            "share" -> { circle(18f,5f,3f); circle(5f,12f,3f); circle(18f,19f,3f); line(8f,10f,15f,6f); line(8f,14f,15f,18f) }
            "restore" -> { circle(12f,12f,8f); line(2f,4f,2f,11f); line(2f,11f,8f,11f); line(12f,7f,12f,12f); line(12f,12f,16f,14f) }
            "lock" -> { drawRoundRect(color,Offset(5*s,10*s), androidx.compose.ui.geometry.Size(14*s,11*s), androidx.compose.ui.geometry.CornerRadius(2*s),style=Stroke(1.5f*s)); drawArc(color,180f,180f,false,Offset(8*s,2*s), androidx.compose.ui.geometry.Size(8*s,14*s),style=Stroke(1.5f*s)); circle(12f,15f,1f,true) }
        }
    }
}
